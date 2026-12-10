package org.lenny.project.kyc

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.kyc.data.repository.KycRepositoryImpl
import org.lenny.project.kyc.domain.model.KycDocumentType
import org.lenny.project.kyc.domain.model.KycSubmissionStatus
import org.lenny.project.profile.domain.ProfileRole
import org.lenny.project.setup.TestSession
import org.lenny.project.setup.domain.model.ProviderEvidence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith
import kotlin.test.assertContentEquals

class KycRepositoryTest {

    private fun supporting(id: String, type: String = "CERTIFICATE") =
        ProviderEvidence(type, id, "$id.pdf", "application/pdf", "%PDF-1.4 $id".encodeToByteArray())

    private fun acknowledged(ids: List<String>, current: String = "current") =
        """{"id":"verification","subjectUserId":"user-1","status":"PENDING","submittedAt":"2026-12-10T10:00:00Z","currentSubmissionId":"$current","submissions":[{"id":"current","submittedAt":"2026-12-10T10:00:00Z","evidence":[${ids.joinToString(",") { """{"id":"$it","identifier":"$it"}""" }}]}]}"""

    @Test fun providerMultipartContainsEveryResumeAndCertificateInTheSameRequest() = runTest {
        val extra = listOf(supporting("resume", "CV"), supporting("certificate-1"), supporting("certificate-2"))
        val expected = listOf("identity-front", "identity-back", "selfie") + extra.map { it.identifier }
        val service = createService { request ->
            assertTrue(request.url.encodedPath.endsWith("/providers/me/verification/submissions"))
            val bytes = request.body.toByteArray()
            val multipart = bytes.decodeToString()
            expected.forEach { assertTrue(multipart.contains("\"identifier\":\"$it\"")) }
            extra.forEach { assertTrue(multipart.contains(it.fileName)); assertTrue(multipart.contains(it.bytes.decodeToString())) }
            HttpStatusCode.OK to acknowledged(expected)
        }
        val record = KycRepositoryImpl(service).submitKycVerification(ProfileRole.PROVIDER, KycDocumentType.NATIONAL_ID,
            byteArrayOf(1), byteArrayOf(2), byteArrayOf(3), extra)
        assertEquals(6, record.evidenceCount)
        assertEquals(expected.toSet(), record.evidenceIdentifiers)
    }

    @Test fun missingSupportingDocumentsOrWrongCurrentSubmissionNeverReportSuccess() = runTest {
        for (response in listOf(acknowledged(listOf("identity-front", "selfie")),
            acknowledged(listOf("identity-front", "selfie", "resume"), "different-submission"))) {
            val repository = KycRepositoryImpl(createService { HttpStatusCode.OK to response })
            assertFailsWith<IllegalStateException> {
                repository.submitKycVerification(ProfileRole.PROVIDER, KycDocumentType.PASSPORT,
                    byteArrayOf(1), null, byteArrayOf(2), listOf(supporting("resume", "CV")))
            }
        }
    }

    @Test fun invalidSupportingFilesAndCustomerExtrasAreRejectedBeforeSending() = runTest {
        var calls = 0
        val repository = KycRepositoryImpl(createService { calls++; HttpStatusCode.OK to "{}" })
        val valid = supporting("cv", "CV")
        val cases = listOf(listOf(valid, valid), listOf(valid.copy(identifier = "selfie")),
            listOf(valid.copy(type = "PORTFOLIO")), listOf(valid.copy(type = "WORK_PHOTO")),
            listOf(valid.copy(mimeType = "text/plain")), listOf(valid.copy(bytes = byteArrayOf())),
            listOf(valid.copy(bytes = ByteArray(5 * 1024 * 1024 + 1))),
            List(9) { supporting("file-$it") })
        for (extra in cases) {
            assertFailsWith<IllegalArgumentException> {
                repository.submitKycVerification(ProfileRole.PROVIDER, KycDocumentType.PASSPORT, byteArrayOf(1), null, byteArrayOf(2), extra)
            }
        }
        assertFailsWith<IllegalArgumentException> {
            repository.submitKycVerification(ProfileRole.CUSTOMER, KycDocumentType.PASSPORT, byteArrayOf(1), null, byteArrayOf(2), listOf(valid))
        }
        assertEquals(0, calls)
    }

    @Test fun existingHistoryDoesNotInflateCurrentEvidenceCount() = runTest {
        val current = acknowledged(listOf("identity-front", "selfie", "resume"))
        val response = current.replace("\"submissions\":[", "\"submissions\":[{\"id\":\"old\",\"submittedAt\":\"2026-12-09T10:00:00Z\",\"evidence\":[{\"id\":\"old-cert\",\"identifier\":\"old-cert\"}]},")
        val record = KycRepositoryImpl(createService { HttpStatusCode.OK to response }).getVerificationStatus(ProfileRole.PROVIDER)
        assertEquals(3, record.evidenceCount)
        assertEquals(setOf("identity-front", "selfie", "resume"), record.evidenceIdentifiers)
    }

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
        return Service(client, TestSession())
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
