package org.lenny.project.support

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.*
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.jobs.domain.model.*
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.support.data.SupportRepositoryImpl
import org.lenny.project.support.domain.*
import kotlin.test.*

class SupportApiTest {
    @Test fun submitsJsonWithBackendTypesAndOptionalBookingAndMapsCreatedCase() = runTest {
        var expectedType = SupportRequestType.SUPPORT
        var expectedBooking: String? = null
        val session = TestSession()
        val client = client { request ->
            assertEquals("lenny.tera.et", request.url.host)
            assertEquals("/api/v1/me/support-cases", request.url.encodedPath)
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("Bearer support-test-token", request.headers[HttpHeaders.Authorization])
            assertTrue(request.body.contentType?.match(ContentType.Application.Json) == true)
            val json = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            assertEquals(expectedType.name, json["type"]!!.jsonPrimitive.content)
            assertEquals("Please review this issue", json["description"]!!.jsonPrimitive.content)
            assertEquals(expectedBooking, json["bookingId"]?.jsonPrimitive?.contentOrNull)
            assertTrue(json.keys.all { it in setOf("type", "description", "bookingId") })
            respond(caseJson(type = expectedType.name, bookingId = expectedBooking), HttpStatusCode.Created, jsonHeaders)
        }
        try {
            val repository = SupportRepositoryImpl(Service(client, session), session, EmptyJobs())
            for (type in SupportRequestType.entries) {
                expectedType = type
                val unlinked = assertIs<SupportResult.Success<SupportRequestDetail>>(
                    repository.createRequest(type, "  Please review this issue  ", null)
                ).value
                assertEquals(type, unlinked.type)
                assertNull(unlinked.bookingId)
            }
            expectedBooking = "20000000-0000-0000-0000-000000000002"
            val linked = assertIs<SupportResult.Success<SupportRequestDetail>>(
                repository.createRequest(expectedType, "Please review this issue", expectedBooking)
            ).value
            assertEquals(expectedBooking, linked.bookingId)
            assertEquals("case-1", linked.id)
        } finally { client.close() }
    }

    @Test fun paginatesCasesAndLoadsDetailWithoutLegacySubjectOrCategoryFields() = runTest {
        val session = TestSession()
        val paths = mutableListOf<String>()
        val client = client { request ->
            assertEquals(HttpMethod.Get, request.method)
            paths += request.url.encodedPath
            when (request.url.encodedPath) {
                "/api/v1/me/support-cases" -> {
                    assertEquals("50", request.url.parameters["size"])
                    val page = request.url.parameters["page"]!!.toInt()
                    val item = caseJson(id = "case-${page + 1}", status = if (page == 0) "OPEN" else "CLOSED")
                    respond("""{"items":[$item],"page":$page,"hasNext":${page == 0},"size":50,"totalItems":2,"totalPages":2}""", headers = jsonHeaders)
                }
                "/api/v1/me/support-cases/case-2" -> respond(
                    caseJson(id = "case-2", status = "RESOLVED", resolution = "Refund processed"), headers = jsonHeaders
                )
                else -> error("Unexpected endpoint")
            }
        }
        try {
            val repository = SupportRepositoryImpl(Service(client, session), session, EmptyJobs())
            val cases = assertIs<SupportResult.Success<List<SupportRequestSummary>>>(repository.listRequests()).value
            assertEquals(listOf("case-1", "case-2"), cases.map { it.id })
            assertEquals(SupportRequestStatus.CLOSED, cases[1].status)
            val detail = assertIs<SupportResult.Success<SupportRequestDetail>>(repository.getRequestDetail("case-2")).value
            assertEquals(SupportRequestStatus.RESOLVED, detail.status)
            assertEquals("Refund processed", detail.resolutionOutcome)
            assertNotNull(detail.resolvedAt)
            assertEquals(3, paths.size)
        } finally { client.close() }
    }

    @Test fun rejectsInvalidResponsesAndMapsServerErrorsWithoutInventingSuccess() = runTest {
        val session = TestSession()
        var response = caseJson(status = "NEEDS_INFO")
        var status = HttpStatusCode.OK
        val client = client { respond(response, status, jsonHeaders) }
        try {
            val repository = SupportRepositoryImpl(Service(client, session), session, EmptyJobs())
            assertEquals(SupportResult.Failure(SupportFailure.INVALID_RESPONSE), repository.getRequestDetail("case-1"))
            response = "{}"
            assertEquals(SupportResult.Failure(SupportFailure.INVALID_RESPONSE), repository.getRequestDetail("case-1"))
            response = """{"items":[],"page":0,"hasNext":true}"""
            assertEquals(SupportResult.Failure(SupportFailure.INVALID_RESPONSE), repository.listRequests())
            for ((code, expected) in listOf(
                HttpStatusCode.BadRequest to SupportFailure.VALIDATION,
                HttpStatusCode.Forbidden to SupportFailure.FORBIDDEN,
                HttpStatusCode.NotFound to SupportFailure.NOT_FOUND,
                HttpStatusCode.ServiceUnavailable to SupportFailure.SERVER
            )) {
                status = code
                assertEquals(SupportResult.Failure(expected), repository.createRequest(SupportRequestType.SUPPORT, "Help", null))
            }
        } finally { client.close() }
    }

    @Test fun validatesDescriptionsBeforeCallingBackendAndRejectsSignedOutAccess() = runTest {
        val session = TestSession()
        val client = client { error("No network call expected") }
        try {
            val repository = SupportRepositoryImpl(Service(client, session), session, EmptyJobs())
            for (description in listOf("   ", "x".repeat(4001))) {
                assertEquals(SupportResult.Failure(SupportFailure.VALIDATION), repository.createRequest(SupportRequestType.SUPPORT, description, null))
            }
            session.currentUser.value = null
            assertEquals(SupportResult.Failure(SupportFailure.UNAUTHENTICATED), repository.listRequests())
        } finally { client.close() }
    }

    @Test fun mapsOfflineFailureAndPropagatesCancellation() = runTest {
        val session = TestSession()
        var cancelled = false
        val client = client {
            if (cancelled) throw CancellationException("Cancelled")
            throw IOException("Offline")
        }
        try {
            val repository = SupportRepositoryImpl(Service(client, session), session, EmptyJobs())
            assertEquals(SupportResult.Failure(SupportFailure.NETWORK), repository.listRequests())
            cancelled = true
            assertFailsWith<CancellationException> { repository.listRequests() }
        } finally { client.close() }
    }

    @Test fun usesActualBookingIdsAndKeepsBookingLoadErrorsDistinctFromEmptyResults() = runTest {
        val session = TestSession()
        session.currentUser.value = session.currentUser.value!!.copy(roles = setOf(AccountRole.SERVICE_PROVIDER))
        var fail = false
        var includeConfirmed = true
        val jobs = object : EmptyJobs() {
            override suspend fun getProviderBookings(): List<JobRequest> {
                if (fail) throw IOException("Offline")
                return listOf(
                    JobRequest(id = "request-only", kind = JobsTab.POSTED, customerId = "customer", customerName = "Customer", title = "Pending", category = "Cleaning"),
                    JobRequest(id = "request-1", bookingId = "actual-booking", kind = JobsTab.POSTED, customerId = "customer", customerName = "Customer", title = "Confirmed", category = "Cleaning")
                ).take(if (includeConfirmed) 2 else 1)
            }
            override suspend fun getCustomerBookings(status: String?): List<CustomerBooking> =
                error("Provider-only accounts must not load customer bookings")
        }
        val client = client { error("No support network call expected") }
        try {
            val repository = SupportRepositoryImpl(Service(client, session), session, jobs)
            val bookings = assertIs<SupportResult.Success<List<SupportBookingSummary>>>(repository.loadUserBookings()).value
            assertEquals(listOf("actual-booking"), bookings.map { it.bookingId })
            includeConfirmed = false
            assertEquals(emptyList(), assertIs<SupportResult.Success<List<SupportBookingSummary>>>(repository.loadUserBookings()).value)
            fail = true
            assertEquals(SupportResult.Failure(SupportFailure.NETWORK), repository.loadUserBookings())
        } finally { client.close() }
    }

    private fun client(handler: MockRequestHandler) = HttpClient(MockEngine(handler)) {
        defaultRequest { url("https://lenny.tera.et/") }
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }
}

internal open class EmptyJobs : JobsRepository {
    override fun observeJobs(role: JobsRole, accountId: String): Flow<List<JobRequest>> = flowOf(emptyList())
}

internal class TestSession : SessionManager {
    override val currentUser = MutableStateFlow<User?>(User("account", "test@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER)))
    override suspend fun getAccessToken() = "support-test-token"
    override suspend fun restoreSession(): AuthSession? = if (currentUser.value == null) null else AuthSession("Bearer", "support-test-token", "2099-01-01T00:00:00Z", "refresh", "2099-01-01T00:00:00Z")
    override suspend fun restoreUser() = currentUser.value
    override suspend fun saveSession(user: User, session: AuthSession) { currentUser.value = user }
    override suspend fun clearSession() { currentUser.value = null }
}

private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
private fun caseJson(
    id: String = "case-1",
    type: String = "SUPPORT",
    status: String = "OPEN",
    bookingId: String? = null,
    resolution: String? = null
): String = buildJsonObject {
    put("id", id)
    put("type", type)
    put("status", status)
    put("description", "Please review this issue")
    put("creatorAccountId", "account")
    bookingId?.let { put("bookingId", it) }
    resolution?.let { put("resolutionOutcome", it); put("resolvedAt", "2026-12-09T09:00:00Z") }
    put("createdAt", "2026-12-09T08:00:00Z")
    put("updatedAt", "2026-12-09T09:00:00Z")
}.toString()
