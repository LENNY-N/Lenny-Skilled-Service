package org.lenny.project.auth

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.lenny.project.auth.core.session.*
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.remote.Routes
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.repository.AuthRepositoryImpl
import org.lenny.project.auth.domain.model.*
import org.lenny.project.language.LanguageCache
import org.lenny.project.language.data.AppLanguageRepositoryImpl
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.navigation.appNavigation.*
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.profile.data.ProfileAccountRepositoryImpl
import org.lenny.project.profile.domain.ProfilePreferences
import org.lenny.project.setup.ProviderSetupFakeRepository
import org.lenny.project.setup.ProviderSetupMemoryAppPreferences
import org.lenny.project.setup.ProviderSetupMemoryPreferences
import org.lenny.project.setup.TestPreferences
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.core.db.DistrictDao
import org.lenny.project.core.db.DistrictEntity
import kotlinx.coroutines.flow.flowOf
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SessionLifecycleTest {
    private val user = User("account", "a@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER))
    // Deliberately expired: optimistic restoration must not inspect expiry or hit /me.
    private val oldSession = AuthSession("Bearer", "old-access", "2000-01-01T00:00:00Z",
        "old-refresh", "2000-01-01T00:00:00Z")
    private val refreshed = """{"tokenType":"Bearer","accessToken":"new-access","accessTokenExpiresAt":"2030-01-01T00:00:00Z","refreshToken":"new-refresh","refreshTokenExpiresAt":"2031-01-01T00:00:00Z","user":{"id":"account","email":"a@example.com","roles":["CUSTOMER"],"status":"ACTIVE"}}"""
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test fun expiredStoredTokensRestoreOfflineWithoutAnyAuthRequest() = runTest {
        val storage = ObservableSessionStorage()
        val session = SessionManagerImpl(storage)
        session.saveSession(user, oldSession)
        val client = HttpClient(MockEngine { error("Restoration must not use the network") })
        try {
            val repository = AuthRepositoryImpl(Service(client, session), session)
            assertEquals(user, repository.restoreSession())
            assertIs<SessionState.Authenticated>(session.sessionState.first())
            assertEquals(user, session.currentUser.value)
        } finally { client.close() }
    }

    @Test fun simultaneousUnauthorizedRequestsShareOneRefreshAndRetryWithRotatedTokens() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        val allRejected = CompletableDeferred<Unit>()
        var rejected = 0
        var refreshCalls = 0
        var retried = 0
        val client = client {
            when {
                it.url.encodedPath == "/${Routes.REFRESH}" -> {
                    refreshCalls++
                    assertNull(it.headers[HttpHeaders.Authorization])
                    allRejected.await()
                    respond(refreshed, HttpStatusCode.OK, jsonHeaders)
                }
                it.headers[HttpHeaders.Authorization] == "Bearer old-access" -> {
                    if (++rejected == 6) allRejected.complete(Unit)
                    respond("", HttpStatusCode.Unauthorized)
                }
                else -> {
                    assertEquals("Bearer new-access", it.headers[HttpHeaders.Authorization])
                    retried++
                    respond("{}", HttpStatusCode.OK, jsonHeaders)
                }
            }
        }
        try {
            val service = Service(client, session)
            val responses = List(6) { async { service.getMe() } }.awaitAll()
            assertTrue(responses.all { it.status == HttpStatusCode.OK })
            assertEquals(1, refreshCalls)
            assertEquals(6, retried)
            assertEquals("new-refresh", session.restoreSession()?.refreshToken)
        } finally {
            allRejected.complete(Unit)
            client.close()
        }
    }

    @Test fun firstRequestAfterAccountSwitchUsesTheNewAccountsToken() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        val sentTokens = mutableListOf<String?>()
        val client = client {
            sentTokens += it.headers[HttpHeaders.Authorization]
            respond("{}", HttpStatusCode.OK, jsonHeaders)
        }
        try {
            val service = Service(client, session)
            service.getMe()
            session.clearSession()
            session.saveSession(user.copy(id = "other-account"), AuthSession(
                "Bearer", "other-access", "2099-01-01T00:00:00Z",
                "other-refresh", "2099-01-01T00:00:00Z"
            ))
            service.getMe()
            assertEquals(listOf<String?>("Bearer old-access", "Bearer other-access"), sentTokens)
        } finally { client.close() }
    }

    @Test fun publicLoginNeverReceivesTokensOrTriggersRefresh() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        var calls = 0
        val client = client {
            calls++
            assertEquals("/${Routes.LOGIN}", it.url.encodedPath)
            assertNull(it.headers[HttpHeaders.Authorization])
            respond("", HttpStatusCode.Unauthorized)
        }
        try {
            assertEquals(HttpStatusCode.Unauthorized, Service(client, session).login(LoginRequest("a@example.com", "secret")).status)
            assertEquals(1, calls)
            assertNotNull(session.restoreSession())
        } finally { client.close() }
    }

    @Test fun profileUpdateRetainsRotatedTokensAndCannotChangeTheAuthenticatedAccount() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        val snapshot = assertNotNull(session.snapshot())
        val updated = AuthSession("Bearer", "new-access", "future", "new-refresh", "future")
        assertTrue(session.replaceIfCurrent(snapshot, user, updated))
        session.updateUser(user.copy(fullName = "Updated name"))
        assertEquals("new-access", session.restoreSession()?.accessToken)
        assertEquals("Updated name", session.currentUser.value?.fullName)
        assertFailsWith<IllegalStateException> { session.updateUser(user.copy(id = "another-account")) }
        assertEquals("account", session.currentUser.value?.id)
    }

    @Test fun transientRefreshFailureKeepsSessionAndLaterRequestCanTryAgain() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        var refreshCalls = 0
        val client = client {
            if (it.url.encodedPath == "/${Routes.REFRESH}") {
                refreshCalls++
                if (refreshCalls == 1) respond("", HttpStatusCode.ServiceUnavailable)
                else respond(refreshed, HttpStatusCode.OK, jsonHeaders)
            } else if (it.headers[HttpHeaders.Authorization] == "Bearer old-access") {
                respond("", HttpStatusCode.Unauthorized)
            } else respond("{}", HttpStatusCode.OK, jsonHeaders)
        }
        try {
            val service = Service(client, session)
            assertFailsWith<kotlinx.io.IOException> { service.getMe() }
            assertEquals("old-access", session.restoreSession()?.accessToken)
            assertEquals(HttpStatusCode.OK, service.getMe().status)
            assertEquals(2, refreshCalls)
        } finally { client.close() }
    }

    @Test fun aSecondUnauthorizedResponseDoesNotLoopOrClearRefreshedTokens() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        var refreshCalls = 0
        var apiCalls = 0
        val client = client {
            if (it.url.encodedPath == "/${Routes.REFRESH}") {
                refreshCalls++
                respond(refreshed, HttpStatusCode.OK, jsonHeaders)
            } else {
                apiCalls++
                respond("", HttpStatusCode.Unauthorized)
            }
        }
        try {
            assertEquals(HttpStatusCode.Unauthorized, Service(client, session).getMe().status)
            assertEquals(1, refreshCalls)
            assertEquals(2, apiCalls)
            assertEquals("new-access", session.restoreSession()?.accessToken)
        } finally { client.close() }
    }

    @Test fun cancellingOneWaiterDoesNotCancelTheSharedRefresh() = runTest {
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var refreshCalls = 0
        val client = client {
            if (it.url.encodedPath == "/${Routes.REFRESH}") {
                refreshCalls++
                started.complete(Unit)
                finish.await()
                respond(refreshed, HttpStatusCode.OK, jsonHeaders)
            } else if (it.headers[HttpHeaders.Authorization] == "Bearer old-access") {
                respond("", HttpStatusCode.Unauthorized)
            } else respond("{}", HttpStatusCode.OK, jsonHeaders)
        }
        try {
            val service = Service(client, session)
            val cancelled = async { service.getMe() }
            started.await()
            val remaining = async { service.getMe() }
            runCurrent()
            cancelled.cancel()
            finish.complete(Unit)
            cancelled.join()
            assertTrue(cancelled.isCancelled)
            assertEquals(HttpStatusCode.OK, remaining.await().status)
            assertEquals(1, refreshCalls)
        } finally {
            finish.complete(Unit)
            client.close()
        }
    }

    @Test fun localPreferencesRouteWithoutNetworkDelayAndUpdateReactively() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        var calls = 0
        val client = client {
            calls++
            respond("", HttpStatusCode.ServiceUnavailable)
        }
        val service = Service(client, session)
        val appPreferences = ProviderSetupMemoryAppPreferences()
        val model = AppNavigationViewModel(AuthRepositoryImpl(service, session), session,
            appPreferences, CustomerSetupRepositoryImpl(service), service,
            TestPreferences().apply { pending = false }, ProviderSetupFakeRepository())
        try {
            advanceUntilIdle()
            val initial = assertIs<AppNavigationUiState.Authenticated>(model.uiState.value)
            assertEquals(HomeStartDestination.CUSTOMER_PROFILE_SETUP, initial.startDestination)
            assertFalse(initial.isCheckingSetup)
            assertFalse(initial.setupCheckFailed)
            assertEquals(0, calls)

            appPreferences.setSetupComplete(user.id, AccountRole.CUSTOMER, true)
            advanceUntilIdle()
            val updated = assertIs<AppNavigationUiState.Authenticated>(model.uiState.value)
            assertEquals(HomeStartDestination.CUSTOMER_HOME, updated.startDestination)
            assertEquals(0, calls)
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun backendProfileReadinessDoesNotSkipCustomerSetupOnRestore() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        val client = client {
            respond("""{"setupComplete":true,"marketplaceEligible":true,"requirements":{"requiredContactVerified":true}}""", HttpStatusCode.OK, jsonHeaders)
        }
        val service = Service(client, session)
        val preferences = ProviderSetupMemoryAppPreferences()
        val pending = TestPreferences().apply { this.pending = false }
        val model = AppNavigationViewModel(AuthRepositoryImpl(service, session), session,
            preferences, CustomerSetupRepositoryImpl(service), service, pending, ProviderSetupFakeRepository())
        try {
            advanceUntilIdle()
            assertEquals(HomeStartDestination.CUSTOMER_PROFILE_SETUP,
                assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
            assertFalse(preferences.isSetupComplete(user.id, AccountRole.CUSTOMER))
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun staleCustomerIdFlagClearsOnlyForBackendVerifiedAndCompleteAccounts() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for ((verification, complete) in listOf(
                "APPROVED" to true, "VERIFIED" to true, "PENDING" to true,
                "REJECTED" to true, "NOT_SUBMITTED" to true, "APPROVED" to false
            )) {
                val session = SessionManagerImpl(ObservableSessionStorage())
                session.saveSession(user, oldSession)
                var checks = 0
                val client = client { request ->
                    checks++
                    if (complete && verification in setOf("APPROVED", "VERIFIED")) {
                        assertTrue(checks <= 2, "Stale preference emissions must not repeatedly reconcile")
                    }
                    assertEquals("/${Routes.ONBOARDING}", request.url.encodedPath)
                    respond("""{
                        "role":"CUSTOMER","accountStatus":"ACTIVE","setupStatus":"COMPLETE",
                        "setupComplete":$complete,"marketplaceEligible":false,
                        "verificationStatus":"$verification",
                        "contactVerification":{"emailVerified":true,"phoneVerified":false},
                        "requirements":{"fullNameProvided":true,"serviceAreaSelected":true,
                            "preferredLanguageSelected":true,"requiredContactVerified":true}
                    }""", HttpStatusCode.OK, jsonHeaders)
                }
                val service = Service(client, session)
                val preferences = ProviderSetupMemoryAppPreferences().apply {
                    saveSelectedRole(user.id, AccountRole.CUSTOMER)
                }
                val pending = TestPreferences().apply { this.pending = true }
                val model = AppNavigationViewModel(AuthRepositoryImpl(service, session), session,
                    preferences, CustomerSetupRepositoryImpl(service), service, pending, ProviderSetupFakeRepository())
                try {
                    advanceUntilIdle()
                    val verified = complete && verification in setOf("APPROVED", "VERIFIED")
                    val expected = if (verified) HomeStartDestination.CUSTOMER_HOME else HomeStartDestination.CUSTOMER_ID_UPLOAD
                    assertEquals(expected, assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
                    assertEquals(!verified, pending.pending)
                    assertEquals(verified, preferences.isSetupComplete(user.id, AccountRole.CUSTOMER))
                    model.resolveDestination()
                    advanceUntilIdle()
                    assertEquals(expected, assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
                    if (verified) assertEquals(1, checks)
                } finally { model.viewModelScope.cancel(); client.close() }
            }
        } finally { Dispatchers.resetMain() }
    }

    @Test fun failedBackendCheckKeepsPendingIdStepAndCachedCompletionOnRestore() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        val client = client { respond("", HttpStatusCode.ServiceUnavailable) }
        val service = Service(client, session)
        val preferences = ProviderSetupMemoryAppPreferences().apply {
            setSetupComplete(user.id, AccountRole.CUSTOMER, true)
        }
        val model = AppNavigationViewModel(AuthRepositoryImpl(service, session), session,
            preferences, CustomerSetupRepositoryImpl(service), service,
            TestPreferences().apply { pending = true }, ProviderSetupFakeRepository())
        try {
            advanceUntilIdle()
            assertEquals(HomeStartDestination.CUSTOMER_ID_UPLOAD,
                assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun logoutOrNewLoginDuringRefreshCannotRestoreOrClearThePreviousAccount() = runTest {
        for (refreshRejected in listOf(false, true)) {
            for (newLogin in listOf(false, true)) {
                val session = SessionManagerImpl(ObservableSessionStorage())
                session.saveSession(user, oldSession)
                val started = CompletableDeferred<Unit>()
                val finish = CompletableDeferred<Unit>()
                var apiCalls = 0
                val client = client {
                    if (it.url.encodedPath == "/${Routes.REFRESH}") {
                        started.complete(Unit)
                        finish.await()
                        respond(if (refreshRejected) "" else refreshed,
                            if (refreshRejected) HttpStatusCode.Unauthorized else HttpStatusCode.OK, jsonHeaders)
                    } else {
                        apiCalls++
                        respond("", HttpStatusCode.Unauthorized)
                    }
                }
                try {
                    val service = Service(client, session)
                    val request = async { service.getMe() }
                    started.await()
                    session.clearSession()
                    if (newLogin) session.saveSession(user.copy(id = "other-account"), oldSession)
                    finish.complete(Unit)
                    request.await()
                    assertEquals(1, apiCalls)
                    assertEquals(if (newLogin) "other-account" else null, session.currentUser.value?.id)
                    assertEquals(if (newLogin) "old-access" else null, session.restoreSession()?.accessToken)
                } finally {
                    finish.complete(Unit)
                    client.close()
                }
            }
        }
    }

    @Test fun rejectedBearerRefreshAutomaticallyLogsOutAndClearsUserFlow() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(ObservableSessionStorage())
        session.saveSession(user, oldSession)
        val client = client { respond("", HttpStatusCode.Unauthorized) }
        val service = Service(client, session)
        val model = AppNavigationViewModel(AuthRepositoryImpl(service, session), session,
            ProviderSetupMemoryAppPreferences().apply { setSetupComplete(user.id, AccountRole.CUSTOMER, true) },
            CustomerSetupRepositoryImpl(service), service, TestPreferences().apply { pending = false },
            ProviderSetupFakeRepository())
        try {
            advanceUntilIdle()
            assertEquals(HomeStartDestination.CUSTOMER_HOME, assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
            assertEquals(HttpStatusCode.Unauthorized, service.getMe().status)
            advanceUntilIdle()
            assertEquals(AppNavigationUiState.Unauthenticated(false), model.uiState.value)
            assertNull(session.restoreSession())
        } finally { model.viewModelScope.cancel(); client.close(); Dispatchers.resetMain() }
    }

    @Test fun mainSessionStoreSyncsPreferencesOnlyWhenSignedInAndIgnoresStaleGetAfterPut() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            // 1. Logged out -> 0 preference requests and local cache ready immediately
            run {
                val session = SessionManagerImpl(ObservableSessionStorage())
                var preferenceCalls = 0
                val client = client {
                    preferenceCalls++
                    respond("{}", HttpStatusCode.OK, jsonHeaders)
                }
                val service = Service(client, session)
                val langCache = LanguageCache()
                val accounts = ProfileAccountRepositoryImpl(service, session, langCache)
                val langRepo = AppLanguageRepositoryImpl(langCache, accounts, session)
                val storeScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
                val store = MainSessionStore(
                    session, ProviderSetupMemoryAppPreferences(), langCache,
                    TestPreferences().apply { pending = false }, ProviderSetupMemoryPreferences(),
                    accounts, langRepo, service, FakeCategoryDao(), FakeDistrictDao(), storeScope
                )
                try {
                    advanceUntilIdle()
                    assertTrue(store.isLocalCacheReady.value)
                    assertNull(store.authUserFlow.value)
                    assertEquals(0, preferenceCalls)
                } finally { storeScope.cancel(); client.close() }
            }

            // 2. Signed in -> 1 background GET populates appPreferencesFlow; stale GET after PUT is ignored
            run {
                val session = SessionManagerImpl(ObservableSessionStorage())
                session.saveSession(user, oldSession)
                val getGate = CompletableDeferred<Unit>()
                var preferenceGets = 0
                val client = client { request ->
                    if (request.url.encodedPath == "/${Routes.PROFILE_PREFERENCES}" && request.method == HttpMethod.Get) {
                        preferenceGets++
                        getGate.await()
                        respond("""{"preferredLanguage":"EN","marketplaceNotificationsEnabled":true,"communicationNotificationsEnabled":true,"supportNotificationsEnabled":true}""", HttpStatusCode.OK, jsonHeaders)
                    } else {
                        respond("""{"preferredLanguage":"AM","marketplaceNotificationsEnabled":false,"communicationNotificationsEnabled":true,"supportNotificationsEnabled":false}""", HttpStatusCode.OK, jsonHeaders)
                    }
                }
                val service = Service(client, session)
                val langCache = LanguageCache()
                lateinit var store: MainSessionStore
                val accounts = ProfileAccountRepositoryImpl(service, session, langCache) {
                    store.recordLocalPreferenceWrite()
                }
                val langRepo = AppLanguageRepositoryImpl(langCache, accounts, session) {
                    store.recordLocalPreferenceWrite()
                }
                val storeScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
                store = MainSessionStore(
                    session, ProviderSetupMemoryAppPreferences(), langCache,
                    TestPreferences().apply { pending = false }, ProviderSetupMemoryPreferences(),
                    accounts, langRepo, service, FakeCategoryDao(), FakeDistrictDao(), storeScope
                )
                try {
                    runCurrent()
                    assertTrue(store.isLocalCacheReady.value)
                    assertEquals(user.id, store.authUserFlow.value?.id)
                    assertEquals(1, preferenceGets)

                    // Simulate user saving a PUT update while cold-start GET is still suspended
                    accounts.savePreferences(ProfilePreferences("AM", false, true, false))
                    assertEquals(AppLanguage.AMHARIC, langCache.values[user.id])

                    // Complete slow cold-start GET -> must not overwrite newer AM choice
                    getGate.complete(Unit)
                    advanceUntilIdle()
                    assertEquals(AppLanguage.AMHARIC, langCache.values[user.id])
                } finally { storeScope.cancel(); client.close() }
            }
        } finally { Dispatchers.resetMain() }
    }

    private fun TestScope.client(handler: io.ktor.client.engine.mock.MockRequestHandler): HttpClient =
        HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler(handler)
        })) { install(ContentNegotiation) { json() } }
}

internal class ObservableSessionStorage : SecureTokenStorage {
    private var session: AuthSession? = null
    private var user: User? = null
    override val sessionState = MutableStateFlow<SessionState>(SessionState.Unauthenticated)
    override suspend fun saveSession(session: AuthSession, user: User) {
        this.session = session
        this.user = user
        sessionState.value = SessionState.Authenticated(user)
    }
    override suspend fun getSession() = session
    override suspend fun getUser() = user
    override suspend fun clearSession() {
        session = null
        user = null
        sessionState.value = SessionState.Unauthenticated
    }
}

private class FakeCategoryDao : CategoryDao {
    private val categories = mutableListOf<CategoryEntity>()
    override fun observeAll(): kotlinx.coroutines.flow.Flow<List<CategoryEntity>> = flowOf(categories)
    override suspend fun getAll(): List<CategoryEntity> = categories
    override suspend fun upsertAll(categories: List<CategoryEntity>) { this.categories.addAll(categories) }
    override suspend fun deleteAll() { categories.clear() }
}

private class FakeDistrictDao : DistrictDao {
    private val districts = mutableListOf<DistrictEntity>()
    override fun observeAll(): kotlinx.coroutines.flow.Flow<List<DistrictEntity>> = flowOf(districts)
    override suspend fun getAll(): List<DistrictEntity> = districts
    override suspend fun upsertAll(districts: List<DistrictEntity>) { this.districts.addAll(districts) }
    override suspend fun deleteAll() { districts.clear() }
}
