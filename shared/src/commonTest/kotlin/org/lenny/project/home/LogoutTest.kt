package org.lenny.project.home

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.session.SecureTokenStorage
import org.lenny.project.auth.core.session.SessionManagerImpl
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.home.domain.model.CustomerHomeHeader
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.home.presentation.customerhome.*
import org.lenny.project.home.presentation.providerhome.*
import org.lenny.project.navigation.appNavigation.*
import org.lenny.project.setup.*
import org.lenny.project.setup.domain.model.ProviderSetupProgress
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class LogoutTest {
    @Test
    fun bothRolesClearTokensAndCurrentUserOnceWhilePreservingPreferences() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var logoutRequests = 0
        val client = HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                when (request.url.encodedPath) {
                    "/api/v1/auth/logout" -> {
                        assertEquals(HttpMethod.Post, request.method)
                        assertEquals("Bearer access", request.headers[HttpHeaders.Authorization])
                        logoutRequests++
                        respond("", HttpStatusCode.NoContent)
                    }
                    "/api/v1/customers/me/onboarding" -> respond(
                        """{"role":"CUSTOMER","accountStatus":"ACTIVE","setupStatus":"COMPLETE","setupComplete":true,"marketplaceEligible":true,"contactVerification":{},"requirements":{"fullNameProvided":true,"serviceAreaSelected":true,"preferredLanguageSelected":true,"requiredContactVerified":true},"verificationStatus":"NOT_SUBMITTED"}""",
                        HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                    else -> error("Unexpected path: ${request.url.encodedPath}")
                }
            }
        })) { install(ContentNegotiation) { json() } }
        try {
            for (role in listOf(AccountRole.CUSTOMER, AccountRole.SERVICE_PROVIDER)) {
                val storage = LogoutTokenStorage().apply { gate = CompletableDeferred() }
                val session = SessionManagerImpl(storage)
                val authSession = AuthSession("Bearer", "access", "future", "refresh", "future")
                val user = User("account", "user@example.com", AccountStatus.ACTIVE, setOf(role))
                session.saveSession(user, authSession)
                val preferences = ProviderSetupMemoryAppPreferences()
                preferences.saveProviderSetupStep(user.id, ProviderSetupStep.EXPERIENCE)
                val service = Service(client, session)
                val auth = LogoutAuthRepository { session.currentUser.value }
                val providerRepository = ProviderSetupFakeRepository().apply { progress = ProviderSetupProgress(ProviderSetupStep.EXPERIENCE) }
                val model = AppNavigationViewModel(auth, session, preferences, CustomerSetupRepositoryImpl(service),
                    service, TestPreferences().apply { pending = false }, providerRepository)
                try {
                    advanceUntilIdle()
                    assertIs<AppNavigationUiState.Authenticated>(model.uiState.value)
                    model.onLogout()
                    model.onLogout()
                    assertEquals(AppNavigationUiState.LoggingOut, model.uiState.value)
                    runCurrent()
                    assertEquals(1, storage.clearCalls)
                    assertNotNull(storage.stored)
                    assertNotNull(session.currentUser.value)
                    storage.gate!!.complete(Unit)
                    advanceUntilIdle()
                    assertEquals(AppNavigationUiState.Unauthenticated(false), model.uiState.value)
                    assertNull(storage.stored)
                    assertNull(session.restoreSession())
                    assertNull(session.currentUser.value)
                    assertEquals(1, storage.clearCalls)
                    assertEquals(ProviderSetupStep.EXPERIENCE, preferences.getProviderSetupStep(user.id))
                    assertEquals(1, auth.restores)
                } finally { model.viewModelScope.cancel(); advanceUntilIdle() }
            }
            assertEquals(2, logoutRequests)
        } finally { client.close(); Dispatchers.resetMain() }
    }

    @Test
    fun failedLogoutRetriesSessionClearingRatherThanRestoringTheSession() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val client = HttpClient(MockEngine { error("Unexpected backend request") })
        val storage = LogoutTokenStorage().apply { failNextClear = true }
        val session = SessionManagerImpl(storage)
        session.saveSession(User("account", "user@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER)),
            AuthSession("Bearer", "access", "future", "refresh", "future"))
        val service = Service(client, session)
        val auth = LogoutAuthRepository { session.currentUser.value }
        val model = AppNavigationViewModel(auth, session, ProviderSetupMemoryAppPreferences(),
            CustomerSetupRepositoryImpl(service), service, TestPreferences().apply { pending = false }, ProviderSetupFakeRepository())
        try {
            advanceUntilIdle()
            model.onLogout()
            advanceUntilIdle()
            assertTrue(assertIs<AppNavigationUiState.Error>(model.uiState.value).retryLogout)
            assertNotNull(storage.stored)
            assertNotNull(session.currentUser.value)
            model.retry()
            assertEquals(AppNavigationUiState.LoggingOut, model.uiState.value)
            advanceUntilIdle()
            assertEquals(AppNavigationUiState.Unauthenticated(false), model.uiState.value)
            assertEquals(2, storage.clearCalls)
            assertEquals(1, auth.restores)
            assertNull(storage.stored)
            assertNull(session.currentUser.value)
        } finally { model.viewModelScope.cancel(); advanceUntilIdle(); client.close(); Dispatchers.resetMain() }
    }

    @Test
    fun homeLogoutEventsAreConsumedOnceAndCannotBeOverwrittenWhilePending() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val customer = CustomerHomeViewModel(object : CustomerHomeRepository {
            override suspend fun getSavedHeader() = CustomerHomeHeader()
            override suspend fun getProfileHeader() = CustomerHomeHeader()
            override suspend fun getCategories() = emptyList<org.lenny.project.home.domain.model.HomeCategory>()
        })
        val provider = ProviderHomeViewModel()
        try {
            advanceUntilIdle()
            customer.onEvent(CustomerHomeUiEvent.LogoutClicked)
            customer.onEvent(CustomerHomeUiEvent.LogoutClicked)
            customer.onEvent(CustomerHomeUiEvent.PostJobClicked)
            assertEquals(CustomerHomeNavigation.Logout, customer.takeNavigation())
            assertNull(customer.takeNavigation())
            provider.onEvent(ProviderHomeUiEvent.TabSelected(2))
            provider.onEvent(ProviderHomeUiEvent.LogoutClicked)
            provider.onEvent(ProviderHomeUiEvent.TabSelected(0))
            provider.onEvent(ProviderHomeUiEvent.LogoutClicked)
            assertEquals(2, provider.uiState.value.selectedTab)
            assertEquals(ProviderHomeNavigation.Logout, provider.takeNavigation())
            assertNull(provider.takeNavigation())
        } finally {
            customer.viewModelScope.cancel(); provider.viewModelScope.cancel()
            advanceUntilIdle(); Dispatchers.resetMain()
        }
    }
}

private class LogoutTokenStorage : SecureTokenStorage {
    var stored: AuthSession? = null
    var storedUser: User? = null
    var clearCalls = 0
    var failNextClear = false
    var gate: CompletableDeferred<Unit>? = null
    override suspend fun saveSession(session: AuthSession, user: User) { stored = session; storedUser = user }
    override suspend fun getSession() = stored
    override suspend fun getUser() = storedUser
    override suspend fun clearSession() {
        clearCalls++
        gate?.await()
        if (failNextClear) { failNextClear = false; error("Storage unavailable") }
        stored = null
        storedUser = null
    }
}

private class LogoutAuthRepository(private val user: () -> User?) : AuthRepository {
    var restores = 0
    override suspend fun restoreSession(): User? { restores++; return user() }
    override suspend fun loginWithGoogle(idToken: String, requestedRole: org.lenny.project.auth.domain.model.AccountRole?): org.lenny.project.auth.domain.model.LoginResult = error("Not used by this test")
    override suspend fun login(email: String, password: String): LoginResult = error("Not used")
    override suspend fun signUpCustomer(email: String, password: String): SignUpResult = error("Not used")
    override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult = error("Not used")
    override suspend fun requestPhoneCode(phone: String, isSignUp: Boolean, requestedRole: org.lenny.project.auth.domain.model.AccountRole?): org.lenny.project.auth.domain.model.PhoneCodeResult = error("Not used")
    override suspend fun verifyPhoneCode(challengeId: String, code: String): org.lenny.project.auth.domain.model.PhoneVerificationResult = error("Not used")
    override suspend fun registerWithVerifiedPhone(verificationToken: String, role: org.lenny.project.auth.domain.model.AccountRole): LoginResult = error("Not used")
    override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult = error("Not used")
    override suspend fun authenticateWithPhone(challengeId: String, code: String): org.lenny.project.auth.domain.model.PhoneAuthenticationResult = error("Not used")
}
