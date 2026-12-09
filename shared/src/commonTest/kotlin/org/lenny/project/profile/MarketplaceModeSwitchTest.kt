package org.lenny.project.profile

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import org.lenny.project.auth.ObservableSessionStorage
import org.lenny.project.auth.core.session.*
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.repository.AuthRepositoryImpl
import org.lenny.project.auth.domain.model.*
import org.lenny.project.navigation.appNavigation.*
import org.lenny.project.profile.data.ProfileAccountRepositoryImpl
import org.lenny.project.profile.domain.ProfileRequestException
import org.lenny.project.profile.presentation.*
import org.lenny.project.setup.ProviderSetupFakeRepository
import org.lenny.project.setup.ProviderSetupMemoryAppPreferences
import org.lenny.project.setup.TestPreferences
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class MarketplaceModeSwitchTest {
    private val provider = User("account", "a@example.com", AccountStatus.ACTIVE,
        setOf(AccountRole.SERVICE_PROVIDER), fullName = "Existing Provider",
        profilePhotoUrl = "/api/v1/me/profile-photo", profilePhotoBytes = byteArrayOf(1, 2),
        marketplaceMode = AccountRole.SERVICE_PROVIDER, canSwitchMarketplaceMode = true)
    private val originalTokens = AuthSession("Bearer", "provider-access", "2030-01-01T00:00:00Z",
        "provider-refresh", "2031-01-01T00:00:00Z")
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test fun settingsSwitchRotatesTokensReloadsCustomerHomeAndAllowsSwitchingBack() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(provider, originalTokens)
        var role = "SERVICE_PROVIDER"
        var activeToken = "provider-access"
        var switches = 0
        val calls = mutableListOf<String>()
        val client = mockClient { request ->
            calls += "${request.method} ${request.url.encodedPath} ${request.headers[HttpHeaders.Authorization]} expected=$activeToken"
            assertEquals("Bearer $activeToken", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/me/marketplace-mode" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    role = Json.parseToJsonElement(request.body.toByteArray().decodeToString())
                        .jsonObject.getValue("mode").jsonPrimitive.content
                    activeToken = "switch-${++switches}"
                    respond(authResponse(role, activeToken), headers = jsonHeaders)
                }
                "/api/v1/providers/me/onboarding", "/api/v1/customers/me/onboarding" -> {
                    assertTrue(request.url.encodedPath.contains(if (role == "CUSTOMER") "customers" else "providers"))
                    // A citywide provider has no customer district. The backend's
                    // inherited setup status, rather than district presence, is authoritative.
                    respond("""{"accountStatus":"ACTIVE","role":"$role","setupStatus":"COMPLETE","setupComplete":true,"profileSetupInherited":${role == "CUSTOMER"},"verificationStatus":"APPROVED","marketplaceEligible":true,"contactVerification":{"emailVerified":true,"phoneVerified":true},"requirements":{"fullNameProvided":true,"professionalProfileProvided":true,"serviceAreaSelected":${role != "CUSTOMER"},"preferredLanguageSelected":true,"requiredContactVerified":true,"dateOfBirthProvided":true,"genderProvided":true}}""", headers = jsonHeaders)
                }
                "/api/v1/me/preferences" -> respond(preferences, headers = jsonHeaders)
                "/api/v1/me" -> respond("{}", headers = jsonHeaders)
                else -> error("Unexpected request: ${request.url.encodedPath}")
            }
        }
        val app = ProviderSetupMemoryAppPreferences()
        val service = Service(client, session)
        val repository = ProfileAccountRepositoryImpl(service, session, appPreferences = app)
        val navigation = AppNavigationViewModel(AuthRepositoryImpl(service, session), session, app,
            CustomerSetupRepositoryImpl(service), service, TestPreferences().apply { pending = false },
            ProviderSetupFakeRepository())
        val settings = SettingsViewModel(repository, session)
        val observedStates = mutableListOf<AppNavigationUiState>()
        val observation = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            navigation.uiState.collect { observedStates += it }
        }
        val settingsObservation = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            settings.uiState.collect {}
        }
        try {
            advanceUntilIdle()
            assertEquals(HomeStartDestination.PROVIDER_HOME,
                assertIs<AppNavigationUiState.Authenticated>(navigation.uiState.value).startDestination)
            assertTrue(settings.uiState.value.showMarketplaceModeSwitch)
            settings.onEvent(SettingsUiEvent.ToggleMarketplaceMode(true))
            // A repeated tap while the first request is pending must not send another request.
            settings.onEvent(SettingsUiEvent.ToggleMarketplaceMode(true))
            advanceUntilIdle()
            assertEquals(1, switches)
            assertEquals(HomeStartDestination.CUSTOMER_HOME,
                assertIs<AppNavigationUiState.Authenticated>(navigation.uiState.value, calls.joinToString("\n")).startDestination)
            assertEquals(setOf(AccountRole.CUSTOMER), session.currentUser.value!!.roles)
            assertEquals("switch-1", session.restoreSession()!!.accessToken)
            assertEquals("switch-1-refresh", session.restoreSession()!!.refreshToken)
            assertEquals(provider.fullName, session.currentUser.value!!.fullName)
            assertContentEquals(provider.profilePhotoBytes, session.currentUser.value!!.profilePhotoBytes)
            assertTrue(settings.uiState.value.showMarketplaceModeSwitch)
            assertTrue(settings.uiState.value.isCustomerMode)
            assertFalse(settings.uiState.value.marketplaceModeError)
            // Reuses the same HTTP client that previously cached the provider token.
            assertEquals(HttpStatusCode.OK, service.getMe().status)

            settings.onEvent(SettingsUiEvent.ToggleMarketplaceMode(false))
            advanceUntilIdle()
            assertEquals(2, switches)
            assertEquals(HomeStartDestination.PROVIDER_HOME,
                assertIs<AppNavigationUiState.Authenticated>(navigation.uiState.value).startDestination)
            assertEquals(setOf(AccountRole.SERVICE_PROVIDER), session.currentUser.value!!.roles)
            assertFalse(settings.uiState.value.isCustomerMode)
            assertTrue(settings.uiState.value.showMarketplaceModeSwitch)
            assertEquals(HttpStatusCode.OK, service.getMe().status)
            assertTrue(observedStates.none { it is AppNavigationUiState.Unauthenticated })
        } finally {
            observation.cancel(); settingsObservation.cancel()
            settings.viewModelScope.cancel(); navigation.viewModelScope.cancel()
            runCurrent()
            client.close(); Dispatchers.resetMain()
        }
    }

    @Test fun switchingDoesNotInventSetupCompletionOrClearPendingDocuments() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(provider, originalTokens)
        val app = ProviderSetupMemoryAppPreferences()
        val pending = TestPreferences().apply { this.pending = true }
        val client = mockClient { respond(authResponse("CUSTOMER", "customer-access"), headers = jsonHeaders) }
        try {
            ProfileAccountRepositoryImpl(Service(client, session), session,
                appPreferences = app, customerPreferences = pending).switchMarketplaceMode(AccountRole.CUSTOMER)
            assertFalse(app.isSetupComplete(provider.id, AccountRole.CUSTOMER))
            assertTrue(pending.isCustomerIdUploadPending(provider.id))
            assertEquals(AccountRole.CUSTOMER, app.getSelectedRole(provider.id))
        } finally { client.close() }
    }

    @Test fun rejectedSwitchKeepsOriginalSessionAndDoesNotSelectCustomerMode() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(provider, originalTokens)
        val app = ProviderSetupMemoryAppPreferences()
        val client = mockClient { respond("{}", HttpStatusCode.Forbidden, jsonHeaders) }
        try {
            assertFailsWith<ProfileRequestException> {
                ProfileAccountRepositoryImpl(Service(client, session), session,
                    appPreferences = app).switchMarketplaceMode(AccountRole.CUSTOMER)
            }
            assertEquals("provider-access", session.restoreSession()!!.accessToken)
            assertEquals(provider, session.currentUser.value)
            assertEquals(AccountRole.SERVICE_PROVIDER, app.getSelectedRole(provider.id))
        } finally { client.close() }
    }

    @Test fun ordinaryCustomersCannotSwitchAndDoNotSeeTheSwitch() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(provider.copy(roles = setOf(AccountRole.CUSTOMER), canSwitchMarketplaceMode = false), originalTokens)
        var switchCalls = 0
        val client = mockClient { request ->
            if (request.url.encodedPath.endsWith("marketplace-mode")) switchCalls++
            respond(preferences, headers = jsonHeaders)
        }
        val repository = ProfileAccountRepositoryImpl(Service(client, session), session)
        val settings = SettingsViewModel(repository, session)
        try {
            assertFalse(settings.uiState.value.showMarketplaceModeSwitch)
            assertFailsWith<IllegalStateException> { repository.switchMarketplaceMode(AccountRole.SERVICE_PROVIDER) }
            settings.onEvent(SettingsUiEvent.ToggleMarketplaceMode(false))
            advanceUntilIdle()
            assertEquals(0, switchCalls)
        } finally { settings.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun settingsUsesTheActiveRoleWhenExplicitModeMetadataIsAbsent() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(provider.copy(roles = setOf(AccountRole.CUSTOMER), marketplaceMode = null), originalTokens)
        val client = mockClient { respond(preferences, headers = jsonHeaders) }
        val settings = SettingsViewModel(ProfileAccountRepositoryImpl(Service(client, session), session), session)
        val observation = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            settings.uiState.collect {}
        }
        try {
            advanceUntilIdle()
            assertTrue(settings.uiState.value.showMarketplaceModeSwitch)
            assertTrue(settings.uiState.value.isCustomerMode)
            session.saveSession(provider.copy(marketplaceMode = null), originalTokens)
            advanceUntilIdle()
            assertTrue(settings.uiState.value.showMarketplaceModeSwitch)
            assertFalse(settings.uiState.value.isCustomerMode)
        } finally {
            observation.cancel(); settings.viewModelScope.cancel(); runCurrent()
            client.close(); Dispatchers.resetMain()
        }
    }

    @Test fun delayedResponseCannotRestoreALoggedOutSession() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(provider, originalTokens)
        val requested = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val client = mockClient {
            requested.complete(Unit)
            release.await()
            respond(authResponse("CUSTOMER", "customer-access"), headers = jsonHeaders)
        }
        try {
            val attempt = async {
                runCatching { ProfileAccountRepositoryImpl(Service(client, session), session)
                    .switchMarketplaceMode(AccountRole.CUSTOMER) }
            }
            requested.await()
            session.clearSession()
            release.complete(Unit)
            assertTrue(attempt.await().isFailure)
            assertNull(session.restoreSession())
            assertNull(session.currentUser.value)
        } finally { client.close() }
    }

    @Test fun invalidSwitchResponsesNeverReplaceTheSession() = runTest {
        for (body in listOf(
            authResponse("CUSTOMER", "customer-access").replace("\"account\"", "\"someone-else\""),
            authResponse("SERVICE_PROVIDER", "customer-access"),
            authResponse("CUSTOMER", ""),
            "{}"
        )) {
            val session = SessionManagerImpl(ObservableSessionStorage())
            session.saveSession(provider, originalTokens)
            val client = mockClient { respond(body, headers = jsonHeaders) }
            try {
                assertTrue(runCatching {
                    ProfileAccountRepositoryImpl(Service(client, session), session).switchMarketplaceMode(AccountRole.CUSTOMER)
                }.isFailure)
                assertEquals("provider-access", session.restoreSession()!!.accessToken)
                assertEquals(provider, session.currentUser.value)
            } finally { client.close() }
        }
    }

    private fun TestScope.mockClient(handler: io.ktor.client.engine.mock.MockRequestHandler) =
        HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler(handler)
        })) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }

    private fun authResponse(role: String, token: String) = """{"tokenType":"Bearer","accessToken":"$token","accessTokenExpiresAt":"2030-01-01T00:00:00Z","refreshToken":"$token-refresh","refreshTokenExpiresAt":"2031-01-01T00:00:00Z","user":{"id":"account","email":"a@example.com","status":"ACTIVE","roles":["$role"],"marketplaceMode":"$role","canSwitchMarketplaceMode":true}}"""
    private val preferences = """{"preferredLanguage":"EN","marketplaceNotificationsEnabled":true,"communicationNotificationsEnabled":true,"supportNotificationsEnabled":true}"""
}
