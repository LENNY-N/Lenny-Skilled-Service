package org.lenny.project.setup

import io.github.vinceglb.filekit.PlatformFile
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.setup.domain.model.CustomerVerificationException
import org.lenny.project.setup.domain.model.CustomerVerificationSubmission
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupViewModel
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class CustomerVerificationRepositoryTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun mockSubmissionSkipsUploadAndSignalsSuccessAfterClearingPending() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var uploads = 0
        var isPending = true
        val client = HttpClient(MockEngine { request ->
            if (request.url.encodedPath.endsWith("/districts")) {
                respond("[]", headers = headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                uploads++
                respond(confirmation, headers = headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            withDocument { submission ->
                lateinit var model: CustomerProfileSetupViewModel
                val preferences = object : CustomerSetupPreferences by TestPreferences() {
                    override suspend fun setCustomerIdUploadPending(accountId: String, pending: Boolean) {
                        assertEquals(0, uploads)
                        assertFalse(model.uiState.value.verificationSubmitted)
                        assertFalse(pending)
                        isPending = pending
                    }
                }
                model = CustomerProfileSetupViewModel(
                    object : org.lenny.project.setup.data.repository.CustomerSetupRepository by
                        CustomerSetupRepositoryImpl(Service(client, TestSession())) {
                        override suspend fun getOnboarding(): org.lenny.project.setup.domain.model.OnboardingStatus {
                            assertEquals(0, uploads)
                            return org.lenny.project.setup.domain.model.OnboardingStatus(true, true, true)
                        }
                    }, TestSession(), preferences
                )
                model.uiState.first { !it.isLoading && !it.isLoadingDistricts }
                model.onEvent(CustomerProfileSetupUiEvent.DocumentTypeChanged(submission.documentType))
                model.selectVerificationDocument(submission.document)
                model.submitVerification()
                assertTrue(model.uiState.value.isSubmittingVerification)
                model.submitVerification()
                model.uiState.first { it.verificationSubmitted && !it.isSubmittingVerification }
                assertFalse(isPending)
                assertEquals(0, uploads)
            }
        } finally { client.close(); Dispatchers.resetMain() }
    }

    @Test
    fun realFileSubmissionRequiresServerEvidenceConfirmation() = runTest {
        withDocument { submission ->
            withRepository(HttpStatusCode.OK, confirmation) { it.submitVerification(submission) }
            withRepository(HttpStatusCode.OK, confirmation.replace("identity-front", "unrelated")) {
                val error = assertFailsWith<CustomerVerificationException> { it.submitVerification(submission) }
                assertEquals(CustomerVerificationException.Reason.INVALID_RESPONSE, error.reason)
            }
        }
    }

    @Test
    fun validationAndUnavailableResponsesNeverBecomeSuccess() = runTest {
        withDocument { submission ->
            withRepository(HttpStatusCode.BadRequest, "{}") {
                val error = assertFailsWith<CustomerVerificationException> { it.submitVerification(submission) }
                assertEquals(CustomerVerificationException.Reason.VALIDATION, error.reason)
            }
            withRepository(HttpStatusCode.ServiceUnavailable, "{}") {
                val error = assertFailsWith<CustomerVerificationException> { it.submitVerification(submission) }
                assertEquals(CustomerVerificationException.Reason.UNAVAILABLE, error.reason)
            }
        }
    }

    @Test
    fun invalidDocumentIsRejectedBeforeAnyNetworkRequest() = runTest {
        val file = File.createTempFile("lenny-invalid-", ".exe")
        val client = HttpClient(MockEngine { error("Invalid document must not be sent") })
        try {
            file.writeText("not a supported file")
            val repository = CustomerSetupRepositoryImpl(Service(client, TestSession()))
            val error = assertFailsWith<CustomerVerificationException> {
                repository.submitVerification(CustomerVerificationSubmission("Government ID", PlatformFile(file)))
            }
            assertEquals(CustomerVerificationException.Reason.INVALID_DOCUMENT, error.reason)
        } finally { client.close(); file.delete() }
    }

    @Test
    fun cancellationPropagatesToCaller() = runTest {
        withDocument { submission ->
            val client = HttpClient(MockEngine { throw CancellationException("Cancelled upload") })
            try {
                assertFailsWith<CancellationException> {
                    CustomerSetupRepositoryImpl(Service(client, TestSession())).submitVerification(submission)
                }
            } finally { client.close() }
        }
    }

    private suspend fun withDocument(block: suspend (CustomerVerificationSubmission) -> Unit) {
        val file = File.createTempFile("lenny-verification-", ".pdf")
        try {
            file.writeText("%PDF-test-document")
            block(CustomerVerificationSubmission("Government ID", PlatformFile(file)))
        } finally { file.delete() }
    }

    private suspend fun withRepository(
        status: HttpStatusCode,
        body: String,
        block: suspend (CustomerSetupRepositoryImpl) -> Unit
    ) {
        val client = HttpClient(MockEngine {
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try { block(CustomerSetupRepositoryImpl(Service(client, TestSession()))) }
        finally { client.close() }
    }

    private val confirmation = """{
        "id":"verification-id","subjectUserId":"customer","status":"PENDING",
        "submissions":[{"id":"submission-id","submittedAt":"2026-11-16T00:00:00Z",
        "evidence":[{"id":"evidence-id","identifier":"identity-front"}]}]
    }"""
}
