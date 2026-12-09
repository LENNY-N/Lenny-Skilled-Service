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
                        override suspend fun getProfile() = storedCustomerProfile()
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
                        override suspend fun getProfile() = storedCustomerProfile()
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

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun failedSignupPhotoUploadKeepsSetupOpenAndRetriesWithoutRecreatingProfile() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val file = File.createTempFile("lenny-photo-", ".jpg")
        val client = HttpClient(MockEngine { error("Unexpected network request") })
        val area = org.lenny.project.auth.core.preferences.ServiceArea("bole", "Bole")
        val profile = org.lenny.project.setup.domain.model.CustomerProfile(
            "customer", "Customer", "sara@example.com", null, true, false, area, "en")
        var creates = 0
        var uploads = 0
        val repository = object : org.lenny.project.setup.data.repository.CustomerSetupRepository by
            CustomerSetupRepositoryImpl(Service(client, TestSession())) {
            override suspend fun getProfile() = profile
            override suspend fun getDistricts() = listOf(area)
            override suspend fun createProfile(profile: org.lenny.project.setup.domain.model.CustomerProfileCreate): org.lenny.project.setup.domain.model.CustomerProfile {
                creates++
                return org.lenny.project.setup.domain.model.CustomerProfile(
                    "customer", "Customer", "sara@example.com", null, true, false, area, "en")
            }
            override suspend fun uploadProfilePhoto(bytes: ByteArray, fileName: String, mimeType: String) {
                uploads++
                check(uploads > 1) { "Upload unavailable" }
            }
        }
        val model = CustomerProfileSetupViewModel(repository, TestSession(), TestPreferences())
        try {
            file.writeBytes(byteArrayOf(1, 2, 3))
            advanceUntilIdle()
            model.onEvent(CustomerProfileSetupUiEvent.DateOfBirthChanged("1995-04-12"))
            model.onEvent(CustomerProfileSetupUiEvent.GenderChanged(org.lenny.project.setup.components.Gender.FEMALE))
            model.onEvent(CustomerProfileSetupUiEvent.PhotoChanged(PlatformFile(file)))
            model.onEvent(CustomerProfileSetupUiEvent.ContinueClicked)
            model.uiState.first { !it.isSubmitting }
            assertFalse(model.uiState.value.isProfileSaved)
            assertTrue(model.uiState.value.errorResource != null)
            model.onEvent(CustomerProfileSetupUiEvent.ContinueClicked)
            model.uiState.first { !it.isSubmitting }
            assertTrue(model.uiState.value.isProfileSaved)
            assertEquals(1, creates)
            assertEquals(2, uploads)
        } finally {
            model.viewModelScope.cancel(); client.close(); file.delete(); Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun pendingIdCannotBeResubmittedBeforeAdminRejection() = runTest {
        val client = HttpClient(MockEngine { error("Pending evidence must not be uploaded") })
        val session = TestSession()
        var status = "PENDING"
        var uploads = 0
        val submitted = kotlinx.coroutines.CompletableDeferred<Unit>()
        val repository = object : org.lenny.project.profile.domain.ProfileAccountRepository by
            org.lenny.project.profile.data.ProfileAccountRepositoryImpl(Service(client, session), session) {
            override suspend fun getVerification(role: org.lenny.project.profile.domain.ProfileRole) =
                org.lenny.project.profile.domain.ProfileVerification(status, emptyList())
            override suspend fun submitEvidence(role: org.lenny.project.profile.domain.ProfileRole, type: String,
                fileName: String, mimeType: String, bytes: ByteArray): org.lenny.project.profile.domain.ProfileVerification {
                uploads++
                submitted.complete(Unit)
                return org.lenny.project.profile.domain.ProfileVerification("PENDING", emptyList())
            }
        }
        val file = File.createTempFile("lenny-id-", ".jpg")
        val controller = org.lenny.project.profile.presentation.ProfileAccountController(
            repository, org.lenny.project.profile.domain.ProfileRole.CUSTOMER, backgroundScope)
        try {
            file.writeBytes(byteArrayOf(1, 2, 3))
            runCurrent()
            val event = org.lenny.project.profile.presentation.ProfileAccountUiEvent.SubmitDocument("National ID", PlatformFile(file))
            controller.onEvent(event)
            runCurrent()
            assertEquals(0, uploads)
            status = "REJECTED"
            val reopened = org.lenny.project.profile.presentation.ProfileAccountController(
                repository, org.lenny.project.profile.domain.ProfileRole.CUSTOMER, backgroundScope)
            runCurrent()
            reopened.onEvent(event)
            submitted.await()
            assertEquals(1, uploads)
        } finally { client.close(); file.delete() }
    }

    private fun storedCustomerProfile() = org.lenny.project.setup.domain.model.CustomerProfile(
        "customer", "Customer", "sara@example.com", null, true, false, null, "en",
        profilePhotoBytes = byteArrayOf(1, 2, 3))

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
