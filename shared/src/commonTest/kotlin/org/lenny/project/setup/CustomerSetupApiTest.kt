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
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.setup_error_dob_underage
import lenny.shared.generated.resources.setup_photo_required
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
    fun districtFailureCanRetryButMissingPhotoBlocksContinue() = runTest {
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
            assertFalse(model.uiState.value.canContinue)
            model.onEvent(CustomerProfileSetupUiEvent.ContinueClicked)
            advanceUntilIdle()
            assertEquals(lenny.shared.generated.resources.Res.string.setup_photo_required, model.uiState.value.issues.first { it.field == "photo" }.resource)
            assertEquals(true, preferences.pending)
            assertFalse(model.uiState.value.verificationSubmitted)
        } finally {
            client.close()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun verificationCannotFinishWithoutPhotoOrId() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val client = client(StandardTestDispatcher(testScheduler)) {
            respond("", HttpStatusCode.NotFound)
        }
        val prefs = TestPreferences()
        val model = CustomerProfileSetupViewModel(CustomerSetupRepositoryImpl(Service(client, TestSession())), TestSession(), prefs)
        try {
            advanceUntilIdle()
            model.submitVerification()
            advanceUntilIdle()
            assertEquals(lenny.shared.generated.resources.Res.string.setup_photo_required, model.uiState.value.verificationError)
            assertFalse(model.uiState.value.verificationSubmitted)
            assertEquals(true, prefs.pending)
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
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
                            """{"accountId":"customer","fullName":"Mekonnen Natanim","email":"mekonnen@example.com","serviceAreaId":"bole","serviceAreaName":"Bole","preferredLanguage":"AM","dateOfBirth":"1995-04-12","gender":"MALE","profilePhotoUrl":"/api/v1/me/profile-photo","setupComplete":false,"createdAt":"now","updatedAt":"now"}""",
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

    @Test
    fun phoneSignupKeepsEmailOptionalWhileValidatingNonBlankEmail() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val client = client(StandardTestDispatcher(testScheduler)) { request ->
            when (request.url.encodedPath) {
                "/api/v1/customers/me/profile" -> {
                    if (request.method == io.ktor.http.HttpMethod.Get) {
                        respond("", HttpStatusCode.NotFound, headers = jsonHeaders)
                    } else {
                        respond(
                            """{"accountId":"customer","fullName":"Sara","phone":"+251911234567","serviceAreaId":"bole","serviceAreaName":"Bole","preferredLanguage":"en","profilePhotoUrl":"/api/v1/me/profile-photo","setupComplete":false,"createdAt":"now","updatedAt":"now"}""",
                            headers = jsonHeaders
                        )
                    }
                }
                else -> respond("""[{"id":"bole","name":"Bole","city":"Addis Ababa"}]""", headers = jsonHeaders)
            }
        }
        val session = TestSession(
            User(
                id = "customer",
                email = null,
                phone = "+251911234567",
                status = AccountStatus.ACTIVE,
                roles = setOf(AccountRole.CUSTOMER),
                fullName = "Sara"
            )
        )
        val preferences = object : CustomerSetupPreferences by TestPreferences() {
            override suspend fun getDefaults(accountId: String) = CustomerSetupDefaults(
                serviceArea = ServiceArea("bole", "Bole"),
                preferredLanguage = "en"
            )
        }
        try {
            val model = CustomerProfileSetupViewModel(
                CustomerSetupRepositoryImpl(Service(client, session)),
                session,
                preferences
            )
            advanceUntilIdle()
            assertTrue(model.uiState.value.phoneProvidedByAuth)
            assertFalse(model.uiState.value.emailProvidedByAuth)

            // Reject malformed non-blank email
            model.onEvent(CustomerProfileSetupUiEvent.EmailChanged("invalid-email"))
            model.onEvent(CustomerProfileSetupUiEvent.ContinueClicked)
            assertTrue(model.uiState.value.issues.any { it.field == "email" })

            // Allow blank email for phone sign-up
            model.onEvent(CustomerProfileSetupUiEvent.EmailChanged(""))
            assertFalse(model.uiState.value.issues.any { it.field == "email" })

            // Even without photo, email should not be reported as an issue
            model.onEvent(CustomerProfileSetupUiEvent.ContinueClicked)
            assertFalse(model.uiState.value.issues.any { it.field == "email" })
        } finally {
            client.close()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun dobUnder18AndMissingGenderBlockCustomerContinue() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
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
            override suspend fun getDefaults(accountId: String) = CustomerSetupDefaults(
                serviceArea = ServiceArea("bole", "Bole"),
                preferredLanguage = "en"
            )
        }
        try {
            val model = CustomerProfileSetupViewModel(
                CustomerSetupRepositoryImpl(Service(client, session)),
                session,
                preferences
            )
            advanceUntilIdle()
            val todayYear = org.lenny.project.jobs.presentation.addisDate().substringBefore("-").toInt()
            model.onEvent(CustomerProfileSetupUiEvent.DateOfBirthChanged("${todayYear - 17}-01-01"))
            model.onEvent(CustomerProfileSetupUiEvent.ContinueClicked)
            val fields = model.uiState.value.issues.map { it.field }
            assertTrue("dateOfBirth" in fields)
            assertTrue("gender" in fields)
            assertEquals(
                Res.string.setup_error_dob_underage,
                model.uiState.value.issues.first { it.field == "dateOfBirth" }.resource
            )
            assertFalse(model.uiState.value.isSubmitting)

            model.onEvent(CustomerProfileSetupUiEvent.DateOfBirthChanged("${todayYear - 20}-01-01"))
            model.onEvent(CustomerProfileSetupUiEvent.GenderChanged(org.lenny.project.setup.components.Gender.MALE))
            assertFalse(model.uiState.value.issues.any { it.field == "dateOfBirth" || it.field == "gender" })
        } finally {
            client.close()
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


