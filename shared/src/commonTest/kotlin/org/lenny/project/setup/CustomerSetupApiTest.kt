package org.lenny.project.setup

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.lenny.project.auth.core.preferences.CustomerSetupDefaults
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User
import org.lenny.project.setup.data.dto.EvidenceDescriptorRequest
import org.lenny.project.setup.data.dto.VerificationSubmissionRequest
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiEvent
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerSetupApiTest {
    @Test
    fun districtsArePublicAndMappedUsingBackendIds() = runTest {
        val client = client { request ->
            assertEquals("/api/v1/districts", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
            respond("""[{"id":"bole","name":"Bole","city":"Addis Ababa"}]""", headers = jsonHeaders)
        }
        try {
            val repository = CustomerSetupRepositoryImpl(Service(client, TestSession()))
            assertEquals(listOf(ServiceArea("bole", "Bole")), repository.getDistricts())
        } finally { client.close() }
    }

    @Test
    fun submissionSendsJsonMetadataAndBinaryFileWithBearerToken() = runTest {
        val client = client { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/customers/me/verification/submissions", request.url.encodedPath)
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            assertTrue(request.body.contentType.toString().startsWith("multipart/form-data"))
            val body = request.body.toByteArray().decodeToString()
            assertTrue(body.contains("name=metadata") || body.contains("name=\"metadata\""))
            assertTrue(body.contains("application/json"))
            assertTrue(body.contains("""{"evidence":[{"type":"Government ID","identifier":"identity-front"}]}"""))
            assertTrue(body.contains("name=files") || body.contains("name=\"files\""))
            assertTrue(body.contains("application/pdf"))
            assertTrue(body.contains("document.pdf"))
            assertTrue(body.contains("%PDF-test-document"))
            respond("{}", HttpStatusCode.OK, headers = jsonHeaders)
        }
        try {
            Service(client, TestSession()).submitCustomerVerification(
                VerificationSubmissionRequest(listOf(EvidenceDescriptorRequest("Government ID", "identity-front"))),
                "%PDF-test-document".encodeToByteArray(), "document.pdf", "application/pdf"
            )
        } finally { client.close() }
    }

    @Test
    fun districtFailureCanRetryAndSkipNeverSubmitsDocument() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var requests = 0
        val client = client(StandardTestDispatcher(testScheduler)) {
            if (it.url.encodedPath == "/api/v1/customers/me/profile") {
                respond("", HttpStatusCode.NotFound, headers = jsonHeaders)
            } else {
                requests++
                if (requests == 1) respond("{}", HttpStatusCode.ServiceUnavailable, headers = jsonHeaders)
                else respond("""[{"id":"bole","name":"Bole","city":"Addis Ababa"}]""", headers = jsonHeaders)
            }
        }
        try {
            val preferences = TestPreferences()
            val model = CustomerProfileSetupViewModel(
                object : org.lenny.project.setup.data.repository.CustomerSetupRepository by
                    CustomerSetupRepositoryImpl(Service(client, TestSession())) {
                    override suspend fun getOnboarding() =
                        org.lenny.project.setup.domain.model.OnboardingStatus(true, true, true)
                }, TestSession(), preferences
            )
            advanceUntilIdle()
            assertTrue(model.uiState.value.districtLoadFailed)
            assertFalse(model.uiState.value.canContinue)
            model.onEvent(CustomerProfileSetupUiEvent.RetryDistrictsClicked)
            advanceUntilIdle()
            assertFalse(model.uiState.value.districtLoadFailed)
            assertFalse(model.uiState.value.isLoadingDistricts)
            // The stale locally stored district must not be submitted.
            assertNull(model.uiState.value.serviceArea)
            model.onEvent(CustomerProfileSetupUiEvent.DistrictChanged(ServiceArea("bole", "Bole")))
            model.onEvent(CustomerProfileSetupUiEvent.NameChanged("Sara Tadesse"))
            model.onEvent(CustomerProfileSetupUiEvent.LanguageChanged("en"))
            assertTrue(model.uiState.value.canContinue)
            var finished = false
            model.skipIdUpload { finished = true }
            advanceUntilIdle()
            assertTrue(finished)
            assertEquals(false, preferences.pending)
            assertEquals(2, requests)
            assertFalse(model.uiState.value.verificationSubmitted)
        } finally {
            client.close()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun savedProfileCannotFinishUntilBackendConfirmsCompletion() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val paths = mutableListOf<String>()
        var onboardingChecks = 0
        var complete = false
        val client = client(StandardTestDispatcher(testScheduler)) { request ->
            if (request.method == HttpMethod.Get && request.url.encodedPath == "/api/v1/customers/me/profile") {
                respond("", HttpStatusCode.NotFound, headers = jsonHeaders)
            } else {
                paths += request.url.encodedPath
                if (request.method == HttpMethod.Put) {
                    respond("""{"accountId":"customer","fullName":"Sara Tadesse","email":"sara@example.com","serviceAreaId":"bole","serviceAreaName":"Bole","preferredLanguage":"en","setupComplete":false,"createdAt":"now","updatedAt":"now"}""", headers = jsonHeaders)
                } else {
                    respond("""[{"id":"bole","name":"Bole","city":"Addis Ababa"}]""", headers = jsonHeaders)
                }
            }
        }
        try {
            val preferences = TestPreferences()
            val repository = object : org.lenny.project.setup.data.repository.CustomerSetupRepository by
                CustomerSetupRepositoryImpl(Service(client, TestSession())) {
                override suspend fun getOnboarding(): org.lenny.project.setup.domain.model.OnboardingStatus {
                    onboardingChecks++
                    return org.lenny.project.setup.domain.model.OnboardingStatus(complete, false, complete)
                }
            }
            val model = CustomerProfileSetupViewModel(repository, TestSession(), preferences)
            advanceUntilIdle()
            model.onEvent(CustomerProfileSetupUiEvent.NameChanged("Sara Tadesse"))
            model.onEvent(CustomerProfileSetupUiEvent.DistrictChanged(ServiceArea("bole", "Bole")))
            model.onEvent(CustomerProfileSetupUiEvent.LanguageChanged("en"))
            model.onEvent(CustomerProfileSetupUiEvent.ContinueClicked)
            advanceUntilIdle()
            assertTrue(model.uiState.value.isProfileSaved)
            assertNull(model.uiState.value.errorMessage)
            assertEquals(0, onboardingChecks)
            assertEquals(true, preferences.pending)
            var finished = false
            model.skipIdUpload { finished = true }
            advanceUntilIdle()
            assertFalse(finished)
            assertEquals(true, preferences.pending)
            assertEquals(1, onboardingChecks)
            assertFalse(model.uiState.value.requiredContactVerified)
            complete = true
            model.skipIdUpload { finished = true }
            advanceUntilIdle()
            assertTrue(finished)
            assertEquals(false, preferences.pending)
            assertEquals(2, onboardingChecks)
            assertTrue(model.uiState.value.requiredContactVerified)
            assertEquals(2, paths.size)
        } finally {
            client.close()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun authFullNameAndExistingRemoteProfilePrefillCustomerSetup() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            // Auth fullName pre-fills when no remote profile exists yet
            run {
                val client = client(StandardTestDispatcher(testScheduler)) { request ->
                    if (request.url.encodedPath == "/api/v1/customers/me/profile") {
                        respond("", HttpStatusCode.NotFound, headers = jsonHeaders)
                    } else {
                        respond("""[{"id":"bole","name":"Bole","city":"Addis Ababa"}]""", headers = jsonHeaders)
                    }
                }
                val session = TestSession(User(
                    id = "customer", email = "mekonnen@example.com", status = AccountStatus.ACTIVE,
                    roles = setOf(AccountRole.CUSTOMER), fullName = "Mekonnen"
                ))
                val preferences = object : CustomerSetupPreferences by TestPreferences() {
                    override suspend fun getDefaults(accountId: String) = CustomerSetupDefaults()
                }
                try {
                    val model = CustomerProfileSetupViewModel(
                        CustomerSetupRepositoryImpl(Service(client, session)),
                        session,
                        preferences
                    )
                    advanceUntilIdle()
                    assertEquals("Mekonnen", model.uiState.value.fullName)
                    assertTrue(model.uiState.value.nameProvidedByAuth)
                } finally { client.close() }
            }

            // Existing remote profile pre-fills name, service area, and normalized language
            run {
                val client = client(StandardTestDispatcher(testScheduler)) { request ->
                    if (request.url.encodedPath == "/api/v1/customers/me/profile") {
                        respond(
                            """{"accountId":"customer","fullName":"Mekonnen Natanim","email":"mekonnen@example.com","serviceAreaId":"bole","serviceAreaName":"Bole","preferredLanguage":"AM","setupComplete":false,"createdAt":"now","updatedAt":"now"}""",
                            headers = jsonHeaders
                        )
                    } else {
                        respond("""[{"id":"bole","name":"Bole","city":"Addis Ababa"}]""", headers = jsonHeaders)
                    }
                }
                val session = TestSession()
                val preferences = object : CustomerSetupPreferences by TestPreferences() {
                    override suspend fun getDefaults(accountId: String) = CustomerSetupDefaults()
                }
                try {
                    val model = CustomerProfileSetupViewModel(
                        CustomerSetupRepositoryImpl(Service(client, session)),
                        session,
                        preferences
                    )
                    advanceUntilIdle()
                    assertEquals("Mekonnen Natanim", model.uiState.value.fullName)
                    assertEquals(ServiceArea("bole", "Bole"), model.uiState.value.serviceArea)
                    assertEquals("am", model.uiState.value.preferredLanguage)
                    assertTrue(model.uiState.value.canContinue)
                } finally { client.close() }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun client(
        dispatcher: CoroutineDispatcher = Dispatchers.Default,
        handler: io.ktor.client.engine.mock.MockRequestHandler
    ): HttpClient =
        HttpClient(MockEngine(MockEngineConfig().apply {
            this.dispatcher = dispatcher
            addHandler(handler)
        })) {
            install(ContentNegotiation) { json() }
        }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
}

internal class TestSession(
    user: User = User(
        id = "customer", email = "sara@example.com", status = AccountStatus.ACTIVE,
        roles = setOf(AccountRole.CUSTOMER)
    )
) : SessionManager {
    override val currentUser = MutableStateFlow<User?>(user)
    override suspend fun getAccessToken() = "test-token"
    override suspend fun restoreSession(): AuthSession =
        AuthSession("Bearer", "test-token", "future", "test-refresh", "future")
    override suspend fun restoreUser(): User? = currentUser.value
    override suspend fun saveSession(user: User, session: AuthSession) = Unit
    override suspend fun clearSession() = Unit
}

internal class TestPreferences : CustomerSetupPreferences {
    var pending: Boolean? = true
    override suspend fun getDefaults(accountId: String) = CustomerSetupDefaults(
        serviceArea = ServiceArea("stale-district", "Old district")
    )
    override suspend fun saveDefaults(accountId: String, defaults: CustomerSetupDefaults) = Unit
    override suspend fun isCustomerIdUploadPending(accountId: String) = pending == true
    override suspend fun setCustomerIdUploadPending(accountId: String, pending: Boolean) {
        this.pending = pending
    }
}


