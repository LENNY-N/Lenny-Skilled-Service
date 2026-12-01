package org.lenny.project.kyc

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User
import org.lenny.project.kyc.data.repository.KycRepositoryImpl
import org.lenny.project.kyc.domain.model.KycDocumentType
import org.lenny.project.kyc.domain.model.KycSubmissionStatus
import org.lenny.project.profile.domain.ProfileRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KycRepositoryTest {

    private fun createService(handler: suspend (io.ktor.client.request.HttpRequestData) -> Pair<HttpStatusCode, String>): Service {
        val engine = MockEngine { request ->
            val (status, body) = handler(request)
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
        val sessionManager = object : SessionManager {
            override val currentUser: StateFlow<User?> = MutableStateFlow(null)
            override suspend fun restoreSession(): AuthSession? = AuthSession("test-token", "refresh-token")
            override suspend fun restoreUser(): User? = null
            override suspend fun saveSession(user: User, session: AuthSession) = Unit
            override suspend fun getAccessToken(): String = "test-token"
            override suspend fun clearSession() = Unit
        }
        return Service(client, sessionManager)
    }

    @Test
    fun submitPassportOmitsBackAndParsesPending() = runTest {
        var requestedPath = ""
        val service = createService { req ->
            requestedPath = req.url.encodedPath
            HttpStatusCode.OK to """
                {
                  "id": "verif-1",
                  "subjectUserId": "user-1",
                  "status": "PENDING",
                  "submittedAt": "2026-11-30T00:00:00Z",
                  "submissions": [
                    {
                      "id": "sub-1",
                      "submittedAt": "2026-11-30T00:00:00Z",
                      "evidence": [
                        { "id": "e-1", "identifier": "identity-front", "type": "Valid Passport" },
                        { "id": "e-2", "identifier": "selfie", "type": "SELFIE" }
                      ]
                    }
                  ]
                }
            """.trimIndent()
        }

        val repo = KycRepositoryImpl(service)
        val result = repo.submitKycVerification(
            role = ProfileRole.CUSTOMER,
            documentType = KycDocumentType.PASSPORT,
            frontBytes = byteArrayOf(1, 2, 3),
            backBytes = null,
            selfieBytes = byteArrayOf(4, 5, 6)
        )

        assertTrue(requestedPath.endsWith("api/v1/customers/me/verification/submissions"))
        assertEquals(KycSubmissionStatus.PENDING, result.status)
        assertEquals(2, result.evidenceCount)
    }

    @Test
    fun getStatusParsesRejectedReasonAndApprovedStatus() = runTest {
        val service = createService {
            HttpStatusCode.OK to """
                {
                  "id": "verif-2",
                  "subjectUserId": "user-2",
                  "status": "REJECTED",
                  "decisionReason": "Document photo is blurry",
                  "reviewedAt": "2026-11-30T01:00:00Z",
                  "submissions": []
                }
            """.trimIndent()
        }

        val repo = KycRepositoryImpl(service)
        val result = repo.getVerificationStatus(ProfileRole.PROVIDER)

        assertEquals(KycSubmissionStatus.REJECTED, result.status)
        assertEquals("Document photo is blurry", result.decisionReason)
        assertEquals(KycSubmissionStatus.APPROVED, KycSubmissionStatus.fromBackend("APPROVED"))
        assertEquals(KycSubmissionStatus.APPROVED, KycSubmissionStatus.fromBackend("VERIFIED"))
        assertEquals(KycSubmissionStatus.NOT_SUBMITTED, KycSubmissionStatus.fromBackend("PENDING", submittedAt = null))
        assertEquals(KycSubmissionStatus.PENDING, KycSubmissionStatus.fromBackend("PENDING", submittedAt = "2026-11-30T00:00:00Z"))
    }
}
