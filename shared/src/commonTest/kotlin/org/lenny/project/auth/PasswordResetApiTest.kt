package org.lenny.project.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.*
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.repository.PasswordResetRepositoryImpl
import org.lenny.project.auth.domain.model.*
import kotlin.test.*

class PasswordResetApiTest {
    @Test fun sendsEmailOnlyWithoutCredentialsAndAcceptsEmptySuccessResponses() = runTest {
        val paths = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            assertEquals("lenny.tera.et", request.url.host)
            assertEquals(HttpMethod.Post, request.method)
            assertNull(request.headers[HttpHeaders.Authorization])
            assertTrue(request.body.contentType?.match(ContentType.Application.Json) == true)
            paths += request.url.encodedPath
            val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            assertEquals("person@example.com", body["email"]!!.jsonPrimitive.content)
            if (request.url.encodedPath.endsWith("/forgot")) {
                assertEquals(setOf("email"), body.keys)
                respond("", HttpStatusCode.Accepted)
            } else {
                assertEquals(setOf("email", "code", "newPassword"), body.keys)
                assertEquals("123456", body["code"]!!.jsonPrimitive.content)
                assertEquals(" secret12 ", body["newPassword"]!!.jsonPrimitive.content)
                respond("", HttpStatusCode.NoContent)
            }
        }) {
            defaultRequest { url("https://lenny.tera.et/") }
            install(ContentNegotiation) { json() }
        }
        try {
            val repository = PasswordResetRepositoryImpl(Service(client, unusedSession))
            assertEquals(PasswordResetResult.Success, repository.requestCode("person@example.com"))
            assertEquals(PasswordResetResult.Success, repository.resetPassword("person@example.com", "123456", " secret12 "))
            assertEquals(listOf("/api/v1/auth/password/forgot", "/api/v1/auth/password/reset"), paths)
        } finally { client.close() }
    }

    @Test fun mapsRejectedResponsesAndDoesNotTreatOtherSuccessStatusesAsCompletion() = runTest {
        var status = HttpStatusCode.BadRequest
        val client = HttpClient(MockEngine { respond("", status) }) {
            install(ContentNegotiation) { json() }
        }
        try {
            val repository = PasswordResetRepositoryImpl(Service(client, unusedSession))
            assertEquals(PasswordResetResult.Failure(PasswordResetError.INVALID_INPUT), repository.requestCode("a@example.com"))
            assertEquals(PasswordResetResult.Failure(PasswordResetError.INVALID_CODE), repository.resetPassword("a@example.com", "123456", "password"))
            status = HttpStatusCode.TooManyRequests
            assertEquals(PasswordResetResult.Failure(PasswordResetError.RATE_LIMITED), repository.requestCode("a@example.com"))
            status = HttpStatusCode.ServiceUnavailable
            assertEquals(PasswordResetResult.Failure(PasswordResetError.UNAVAILABLE), repository.requestCode("a@example.com"))
            status = HttpStatusCode.OK
            assertEquals(PasswordResetResult.Failure(PasswordResetError.UNAVAILABLE), repository.resetPassword("a@example.com", "123456", "password"))
        } finally { client.close() }
    }

    @Test fun mapsNetworkFailureAndPropagatesCancellation() = runTest {
        var cancelled = false
        val client = HttpClient(MockEngine {
            if (cancelled) throw CancellationException("Cancelled")
            throw IOException("Offline")
        }) { install(ContentNegotiation) { json() } }
        try {
            val repository = PasswordResetRepositoryImpl(Service(client, unusedSession))
            assertEquals(PasswordResetResult.Failure(PasswordResetError.NETWORK), repository.requestCode("a@example.com"))
            cancelled = true
            assertFailsWith<CancellationException> { repository.requestCode("a@example.com") }
        } finally { client.close() }
    }

    private val unusedSession = object : SessionManager {
        override val currentUser = MutableStateFlow<User?>(null)
        override suspend fun restoreSession(): AuthSession? = error("Public reset must not access sessions")
        override suspend fun restoreUser(): User? = error("Public reset must not access sessions")
        override suspend fun saveSession(user: User, session: AuthSession) = error("Unexpected session save")
        override suspend fun getAccessToken(): String = error("Unexpected token access")
        override suspend fun clearSession() = error("Unexpected session clear")
    }
}
