package org.lenny.project.support

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.jobs.data.repository.JobsRepositoryImpl
import org.lenny.project.support.data.SupportRepositoryImpl
import org.lenny.project.support.domain.*
import org.lenny.project.support.presentation.*
import kotlin.test.*
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SupportBookingStatusTest {
    @Test fun supportBookingsRespectBlockCancellationFactsForBothRolesAndPreserveRealCompletion() = runTest {
        val session = TestSession()
        var facts = ""
        val client = HttpClient(MockEngine { request ->
            val items = if (request.url.encodedPath.endsWith("/bookings")) {
                """{"id":"booking-1","requestId":"request-1","proposalId":"proposal-1",
                "providerId":"provider-1","customerId":"customer-1","customerName":"Customer",
                "title":"Completed job","status":"COMPLETED","description":"Service",
                "generalArea":"Bole","scheduledStart":"2026-12-09T08:00:00Z",
                "scheduledEnd":"2026-12-09T09:00:00Z","agreedPrice":100$facts}"""
            } else ""
            respond("""{"items":[$items],"page":0,"hasNext":false}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            defaultRequest { url("https://lenny.tera.et/") }
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val service = Service(client, session)
            val repository = SupportRepositoryImpl(service, session, JobsRepositoryImpl(service, EmptyCategories))
            for (role in listOf(AccountRole.CUSTOMER, AccountRole.SERVICE_PROVIDER)) {
                session.currentUser.value = session.currentUser.value!!.copy(roles = setOf(role))
                for (cancellation in listOf(
                    buildJsonObject { put("cancelledAt", "2026-12-09T10:00:00Z") },
                    buildJsonObject { put("cancellationReason", "Cancelled because an account was blocked") },
                    Json.parseToJsonElement("""{"statusHistory":[{"toStatus":"CANCELLED","actorContext":"SYSTEM","occurredAt":"2026-12-09T10:00:00Z","reason":"ACCOUNT_BLOCKED"}]}""").jsonObject
                )) {
                    facts = "," + cancellation.toString().removePrefix("{").removeSuffix("}")
                    val bookings = assertIs<SupportResult.Success<List<SupportBookingSummary>>>(repository.loadUserBookings()).value
                    assertEquals("CANCELLED", bookings.single().status)
                }
                facts = ""
                val completed = assertIs<SupportResult.Success<List<SupportBookingSummary>>>(repository.loadUserBookings()).value
                assertEquals("COMPLETED", completed.single().status)
            }
        } finally { client.close() }
    }

    @Test fun detailsResolveBookingByBookingIdAndRefreshItsStatusWithoutLosingSupportResponse() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = LinkedBookingRepository()
        val model = SupportRequestDetailViewModel("support-1", repository)
        try {
            advanceUntilIdle()
            assertEquals("Kitchen cleaning", model.uiState.value.booking?.title)
            assertEquals("CANCELLED", model.uiState.value.booking?.status)
            assertEquals("Your refund has been processed", model.uiState.value.detail?.resolutionOutcome)
            assertFalse(model.uiState.value.isLoadingBooking)
            repository.bookings = SupportResult.Failure(SupportFailure.NETWORK)
            model.onEvent(SupportRequestDetailUiEvent.OnRefresh)
            advanceUntilIdle()
            assertEquals("Kitchen cleaning", model.uiState.value.booking?.title)
            assertNotNull(model.uiState.value.detail)
            assertFalse(model.uiState.value.isLoadingBooking)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun unavailableBookingDoesNotHideTheSupportRequestOrInventBookingDetails() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = LinkedBookingRepository().apply { bookings = SupportResult.Success(emptyList()) }
        val model = SupportRequestDetailViewModel("support-1", repository)
        try {
            advanceUntilIdle()
            assertNotNull(model.uiState.value.detail)
            assertNull(model.uiState.value.booking)
            assertFalse(model.uiState.value.isLoadingBooking)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}

private object EmptyCategories : CategoryDao {
    override fun observeAll() = flowOf(emptyList<CategoryEntity>())
    override suspend fun getAll() = emptyList<CategoryEntity>()
    override suspend fun upsertAll(categories: List<CategoryEntity>) = Unit
    override suspend fun deleteAll() = Unit
}

private class LinkedBookingRepository : SupportRepository {
    var bookings: SupportResult<List<SupportBookingSummary>> = SupportResult.Success(listOf(
        SupportBookingSummary("unrelated", "Other booking", "", "2026-12-08", "COMPLETED"),
        SupportBookingSummary("booking-1", "Kitchen cleaning", "Customer", "2026-12-09", "CANCELLED")
    ))
    override suspend fun loadUserBookings() = bookings
    override suspend fun listRequests(): SupportResult<List<SupportRequestSummary>> = SupportResult.Success(emptyList())
    override suspend fun createRequest(type: SupportRequestType, description: String, bookingId: String?): SupportResult<SupportRequestDetail> = error("Not expected")
    override suspend fun getRequestDetail(requestId: String) = SupportResult.Success(SupportRequestDetail(
        id = requestId, type = SupportRequestType.BOOKING_DISPUTE, description = "Please review this cancellation",
        status = SupportRequestStatus.RESOLVED, bookingId = "booking-1", requestId = "request-1",
        resolutionOutcome = "Your refund has been processed",
        createdAt = Instant.parse("2026-12-09T08:00:00Z"), updatedAt = Instant.parse("2026-12-09T10:00:00Z")
    ))
}
