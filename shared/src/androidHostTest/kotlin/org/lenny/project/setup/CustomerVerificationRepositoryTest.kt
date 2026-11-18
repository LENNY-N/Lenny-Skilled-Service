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
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.advanceUntilIdle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.customer_verification_timeout
import lenny.shared.generated.resources.customer_verification_finish_failed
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
    fun submissionDeadlineReleasesButtonAndPreservesConfirmedUploadsOnCompletionRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for (uploadConfirmed in listOf(false, true)) {
                withDocument { submission ->
                    val client = HttpClient(MockEngine { error("No real upload is permitted in this test") })
                    var uploads = 0
                    var finishCanSucceed = false
                    val repository = object : org.lenny.project.setup.data.repository.CustomerSetupRepository by
                        CustomerSetupRepositoryImpl(Service(client, TestSession())) {
                        override suspend fun getDistricts() = emptyList<org.lenny.project.auth.core.preferences.ServiceArea>()
                        override suspend fun getProfile(): org.lenny.project.setup.domain.model.CustomerProfile = error("No saved profile")
                        override suspend fun submitVerification(submission: CustomerVerificationSubmission) {
                            uploads++
                            if (!uploadConfirmed) awaitCancellation()
                        }
                        override suspend fun getOnboarding(): org.lenny.project.setup.domain.model.OnboardingStatus {
                            if (!finishCanSucceed) awaitCancellation()
                            return org.lenny.project.setup.domain.model.OnboardingStatus(true, true, true)
                        }
                    }
                    val model = CustomerProfileSetupViewModel(repository, TestSession(), TestPreferences())
                    try {
                        advanceUntilIdle()
                        model.onEvent(CustomerProfileSetupUiEvent.DocumentTypeChanged(submission.documentType))
                        model.selectVerificationDocument(submission.document)
                        model.submitVerification()
                        runCurrent()
                        assertTrue(model.uiState.value.isSubmittingVerification)
                        advanceTimeBy(30_000)
                        runCurrent()
                        assertFalse(model.uiState.value.isSubmittingVerification)
                        assertFalse(model.uiState.value.verificationSubmitted)
                        assertEquals(if (uploadConfirmed) Res.string.customer_verification_finish_failed
                            else Res.string.customer_verification_timeout, model.uiState.value.verificationError)
                        assertEquals(1, uploads)
                        if (uploadConfirmed) {
                            finishCanSucceed = true
                            model.submitVerification()
                            advanceUntilIdle()
                            assertTrue(model.uiState.value.verificationSubmitted)
                            assertFalse(model.uiState.value.isSubmittingVerification)
                            assertEquals(1, uploads)
                        }
                    } finally { model.viewModelScope.cancel(); client.close() }
                }
            }
        } finally { Dispatchers.resetMain() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun confirmedSubmissionRetriesCleanupWithoutUploadingAgain() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var uploads = 0
        var isPending = true
        var cleanupAttempts = 0
        val client = HttpClient(MockEngine { request ->
            if (request.url.encodedPath.endsWith("/districts")) {
                respond("[]", headers = headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                respond("", HttpStatusCode.NotFound)
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            withDocument { submission ->
                lateinit var model: CustomerProfileSetupViewModel
                val preferences = object : CustomerSetupPreferences by TestPreferences() {
                    override suspend fun setCustomerIdUploadPending(accountId: String, pending: Boolean) {
                        assertEquals(1, uploads)
                        assertFalse(model.uiState.value.verificationSubmitted)
                        assertFalse(pending)
                        cleanupAttempts++
                        check(cleanupAttempts > 1) { "Local cleanup failed" }
                        isPending = pending
                    }
                }
                model = CustomerProfileSetupViewModel(
                    object : org.lenny.project.setup.data.repository.CustomerSetupRepository by
                        CustomerSetupRepositoryImpl(Service(client, TestSession())) {
                        // The retry test uses virtual time; real file/network IO is covered below.
                        override suspend fun submitVerification(submission: CustomerVerificationSubmission) {
                            uploads++
                        }
                        override suspend fun getOnboarding(): org.lenny.project.setup.domain.model.OnboardingStatus {
                            assertEquals(1, uploads)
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
                model.uiState.first { it.verificationError != null && !it.isSubmittingVerification }
                assertTrue(isPending)
                assertFalse(model.uiState.value.verificationSubmitted)
                model.submitVerification()
                model.uiState.first { it.verificationSubmitted && !it.isSubmittingVerification }
                assertEquals(2, cleanupAttempts)
                assertFalse(isPending)
                assertEquals(1, uploads)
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
            for (status in listOf(HttpStatusCode.ServiceUnavailable, HttpStatusCode.BadGateway, HttpStatusCode.GatewayTimeout)) {
                withRepository(status, "{}") {
                    val error = assertFailsWith<CustomerVerificationException> { it.submitVerification(submission) }
                    assertEquals(CustomerVerificationException.Reason.UNAVAILABLE, error.reason)
                }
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
