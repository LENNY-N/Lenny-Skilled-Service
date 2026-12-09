package org.lenny.project.auth

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.Json
import org.lenny.project.auth.core.session.SessionManagerImpl
import org.lenny.project.auth.data.dto.UserDto
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.remote.toDomain
import org.lenny.project.auth.data.repository.AuthRepositoryImpl
import org.lenny.project.auth.domain.model.*
import org.lenny.project.navigation.appNavigation.*
import org.lenny.project.navigation.session.resolveActiveRole
import org.lenny.project.profile.data.ProfileAccountRepositoryImpl
import org.lenny.project.setup.ProviderSetupFakeRepository
import org.lenny.project.setup.ProviderSetupMemoryAppPreferences
import org.lenny.project.setup.TestPreferences
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class MarketplaceModeSessionTest {
    private val tokens = AuthSession("Bearer", "old-access", "2099-01-01T00:00:00Z",
        "old-refresh", "2099-01-01T00:00:00Z")
    private val headers = headersOf(HttpHeaders.ContentType, "application/json")
    private val customerMode = User("account", "a@example.com", AccountStatus.ACTIVE,
        setOf(AccountRole.CUSTOMER), marketplaceMode = AccountRole.CUSTOMER, canSwitchMarketplaceMode = true)

    @Test fun backendModeOverridesStalePreferenceWithoutInventingRoles() {
        val dto = Json.decodeFromString<UserDto>(accountJson())
        val user = dto.toDomain()
        assertTrue(user.canSwitchModes)
        assertEquals(setOf(AccountRole.CUSTOMER), user.roles)
        assertEquals(AccountRole.CUSTOMER, user.resolveActiveRole(AccountRole.SERVICE_PROVIDER))
        assertEquals(AccountRole.SERVICE_PROVIDER, user.copy(marketplaceMode = AccountRole.SERVICE_PROVIDER)
            .resolveActiveRole(AccountRole.CUSTOMER))
        assertFalse(user.copy(canSwitchMarketplaceMode = false).canSwitchModes)
        assertEquals(AccountRole.SERVICE_PROVIDER,
            User("legacy", null, AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER)).resolveActiveRole(null))
    }

    @Test fun switchingPersistsReturnedTokensAndDoesNotMarkSetupComplete() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(customerMode, tokens)
        val client = client {
            assertEquals("/api/v1/me/marketplace-mode", it.url.encodedPath)
            assertEquals("Bearer old-access", it.headers[HttpHeaders.Authorization])
            respond(authJson("SERVICE_PROVIDER"), headers = headers)
        }
        val preferences = ProviderSetupMemoryAppPreferences()
        try {
            ProfileAccountRepositoryImpl(Service(client, session), session, appPreferences = preferences)
                .switchMarketplaceMode(AccountRole.SERVICE_PROVIDER)
            assertEquals("new-access", session.restoreSession()?.accessToken)
            assertEquals("new-refresh", session.restoreSession()?.refreshToken)
            assertEquals(AccountRole.SERVICE_PROVIDER, session.restoreUser()?.marketplaceMode)
            assertEquals(setOf(AccountRole.SERVICE_PROVIDER), session.restoreUser()?.roles)
            assertEquals(AccountRole.SERVICE_PROVIDER, preferences.getSelectedRole("account"))
            assertFalse(preferences.isSetupComplete("account", AccountRole.CUSTOMER))
            assertFalse(preferences.isSetupComplete("account", AccountRole.SERVICE_PROVIDER))
        } finally { client.close() }
    }

    @Test fun modeSwitchCannotRestoreAnAccountLoggedOutDuringTheRequest() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(customerMode, tokens)
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        val client = client {
            started.complete(Unit)
            finish.await()
            respond(authJson("SERVICE_PROVIDER"), headers = headers)
        }
        try {
            val result = async {
                runCatching { ProfileAccountRepositoryImpl(Service(client, session), session)
                    .switchMarketplaceMode(AccountRole.SERVICE_PROVIDER) }
            }
            started.await()
            session.clearSession()
            finish.complete(Unit)
            assertTrue(result.await().isFailure)
            assertNull(session.restoreSession())
            assertNull(session.currentUser.value)
        } finally { finish.complete(Unit); client.close() }
    }

    @Test fun customerModeUsesCustomerOnboardingDespiteProviderCapabilityAndStaleSavedMode() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(customerMode, tokens)
        val preferences = ProviderSetupMemoryAppPreferences().apply {
            saveSelectedRole("account", AccountRole.SERVICE_PROVIDER)
        }
        val client = client {
            assertEquals("/api/v1/customers/me/onboarding", it.url.encodedPath)
            respond(customerOnboarding(true), headers = headers)
        }
        val model = navigation(client, session, preferences)
        try {
            advanceUntilIdle()
            val state = assertIs<AppNavigationUiState.Authenticated>(model.uiState.value)
            assertEquals(HomeStartDestination.CUSTOMER_HOME, state.startDestination)
            assertEquals(AccountRole.CUSTOMER, state.role)
            assertFalse(preferences.isSetupComplete("account", AccountRole.SERVICE_PROVIDER))
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun loggingIntoAnotherAccountRoutesWithoutManualRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(customerMode, tokens)
        var switched = false
        val client = client {
            assertEquals(if (switched) "Bearer other-access" else "Bearer old-access",
                it.headers[HttpHeaders.Authorization])
            when (it.url.encodedPath) {
                "/api/v1/me" -> respond(accountJson("SERVICE_PROVIDER")
                    .replace("\"account\"", "\"other-account\""), headers = headers)
                "/api/v1/customers/me/onboarding" -> {
                    assertFalse(switched)
                    respond(customerOnboarding(true), headers = headers)
                }
                "/api/v1/providers/me/onboarding" -> {
                    assertTrue(switched)
                    respond(providerOnboarding(true), headers = headers)
                }
                else -> error("Unexpected request: ${it.url.encodedPath}")
            }
        }
        val model = navigation(client, session, ProviderSetupMemoryAppPreferences())
        try {
            advanceUntilIdle()
            assertIs<AppNavigationUiState.Authenticated>(model.uiState.value)
            session.clearSession()
            advanceUntilIdle()
            assertIs<AppNavigationUiState.Unauthenticated>(model.uiState.value)
            switched = true
            session.saveSession(customerMode.copy(id = "other-account",
                roles = setOf(AccountRole.SERVICE_PROVIDER), marketplaceMode = null,
                canSwitchMarketplaceMode = null), AuthSession(
                "Bearer", "other-access", "2099-01-01T00:00:00Z",
                "other-refresh", "2099-01-01T00:00:00Z"))
            model.onAuthenticated()
            advanceUntilIdle()
            val state = assertIs<AppNavigationUiState.Authenticated>(model.uiState.value)
            assertEquals("other-account", state.accountId)
            assertEquals(AccountRole.SERVICE_PROVIDER, state.role)
            assertEquals(HomeStartDestination.PROVIDER_HOME, state.startDestination)
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun legacySessionsRefreshAccountMetadataAndFailedChecksOfferRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(customerMode.copy(marketplaceMode = null, canSwitchMarketplaceMode = null), tokens)
        var fail = true
        var accountReads = 0
        val client = client {
            when (it.url.encodedPath) {
                "/api/v1/me" -> {
                    accountReads++
                    respond(accountJson(), headers = headers)
                }
                "/api/v1/customers/me/onboarding" -> {
                    if (fail) respond("{}", HttpStatusCode.ServiceUnavailable, headers)
                    else respond(customerOnboarding(true), headers = headers)
                }
                else -> error("Unexpected request: ${it.url.encodedPath}")
            }
        }
        val model = navigation(client, session, ProviderSetupMemoryAppPreferences())
        try {
            advanceUntilIdle()
            assertIs<AppNavigationUiState.Error>(model.uiState.value)
            assertTrue(session.restoreUser()?.canSwitchModes == true)
            fail = false
            model.retry()
            advanceUntilIdle()
            assertEquals(HomeStartDestination.CUSTOMER_HOME,
                assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
            assertEquals(1, accountReads)
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun customerSetupDoesNotUseCachedProviderCompletionToBypassBackendStatus() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(customerMode, tokens)
        val preferences = ProviderSetupMemoryAppPreferences().apply {
            setSetupComplete("account", AccountRole.SERVICE_PROVIDER, true)
        }
        val client = client {
            assertEquals("/api/v1/customers/me/onboarding", it.url.encodedPath)
            respond(customerOnboarding(false), headers = headers)
        }
        val model = navigation(client, session, preferences)
        try {
            advanceUntilIdle()
            assertEquals(HomeStartDestination.CUSTOMER_PROFILE_SETUP,
                assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun setupTimeoutOffersRetryInsteadOfRemainingOnLoading() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(customerMode, tokens)
        var slow = true
        val client = client {
            if (slow) delay(20_000)
            respond(customerOnboarding(true), headers = headers)
        }
        val model = navigation(client, session, ProviderSetupMemoryAppPreferences())
        try {
            advanceUntilIdle()
            assertIs<AppNavigationUiState.Error>(model.uiState.value)
            slow = false
            model.retry()
            advanceUntilIdle()
            assertEquals(HomeStartDestination.CUSTOMER_HOME,
                assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun providerCompletionAndNormalCustomerSetupUseTheirOwnBackendStatus() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for ((mode, complete, destination) in listOf(
                Triple(AccountRole.SERVICE_PROVIDER, true, HomeStartDestination.PROVIDER_HOME),
                Triple(AccountRole.SERVICE_PROVIDER, false, HomeStartDestination.PROVIDER_PROFILE_SETUP),
                Triple(AccountRole.CUSTOMER, false, HomeStartDestination.CUSTOMER_PROFILE_SETUP)
            )) {
                val session = SessionManagerImpl(ObservableSessionStorage())
                session.saveSession(customerMode.copy(roles = setOf(mode), marketplaceMode = mode,
                    canSwitchMarketplaceMode = mode == AccountRole.SERVICE_PROVIDER), tokens)
                val client = client {
                    if (mode == AccountRole.SERVICE_PROVIDER) {
                        assertEquals("/api/v1/providers/me/onboarding", it.url.encodedPath)
                        respond(providerOnboarding(complete), headers = headers)
                    } else {
                        assertEquals("/api/v1/customers/me/onboarding", it.url.encodedPath)
                        respond("""{"role":"CUSTOMER","accountStatus":"ACTIVE","setupStatus":"INCOMPLETE",
                            "setupComplete":false,"marketplaceEligible":false,"verificationStatus":"NOT_SUBMITTED",
                            "contactVerification":{},"requirements":{"fullNameProvided":false,"serviceAreaSelected":false,
                            "preferredLanguageSelected":false,"requiredContactVerified":false}}""", headers = headers)
                    }
                }
                val model = navigation(client, session, ProviderSetupMemoryAppPreferences())
                try {
                    advanceUntilIdle()
                    assertEquals(destination, assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
                } finally { model.viewModelScope.cancel(); client.close() }
            }
        } finally { Dispatchers.resetMain() }
    }

    private fun navigation(client: HttpClient, session: SessionManagerImpl, preferences: ProviderSetupMemoryAppPreferences): AppNavigationViewModel {
        val service = Service(client, session)
        return AppNavigationViewModel(AuthRepositoryImpl(service, session), session, preferences,
            CustomerSetupRepositoryImpl(service), service, TestPreferences().apply { pending = false }, ProviderSetupFakeRepository())
    }

    private fun TestScope.client(handler: MockRequestHandler) =
        HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler(handler)
        })) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }

    private fun accountJson(mode: String = "CUSTOMER") = """{"id":"account","email":"a@example.com",
        "status":"ACTIVE","roles":["$mode"],"marketplaceMode":"$mode","canSwitchMarketplaceMode":true}"""

    private fun authJson(mode: String) = """{"tokenType":"Bearer","accessToken":"new-access",
        "accessTokenExpiresAt":"2099-01-01T00:00:00Z","refreshToken":"new-refresh",
        "refreshTokenExpiresAt":"2099-01-01T00:00:00Z","user":${accountJson(mode)}}"""

    private fun providerOnboarding(complete: Boolean) = """{"accountStatus":"ACTIVE","role":"SERVICE_PROVIDER",
        "setupComplete":$complete,"verificationStatus":"APPROVED","marketplaceEligible":true}"""

    private fun customerOnboarding(complete: Boolean) = """{"role":"CUSTOMER","accountStatus":"ACTIVE","setupStatus":"${if (complete) "COMPLETE" else "INCOMPLETE"}",
        "setupComplete":$complete,"marketplaceEligible":$complete,"verificationStatus":"APPROVED","contactVerification":{},
        "requirements":{"fullNameProvided":$complete,"serviceAreaSelected":$complete,"preferredLanguageSelected":$complete,"requiredContactVerified":true}}"""
}
