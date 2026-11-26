package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.http.*
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.navigation.appNavigation.*
import org.lenny.project.setup.data.repository.ProviderSetupRepositoryImpl
import org.lenny.project.setup.domain.model.ProviderSetupProgress
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderSetupNavigationTest {
    @Test
    fun savedStepsResumeWithoutStartupNetworkCallsAndFinishSetupMovesToHome() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = ProviderSetupFakeSession()
        var checks = 0
        val client = HttpClient(MockEngine { request ->
            checks++
            assertEquals("/api/v1/providers/me/onboarding", request.url.encodedPath)
            respond("""{"accountStatus":"ACTIVE","role":"SERVICE_PROVIDER","setupComplete":true,"verificationStatus":"PENDING","marketplaceEligible":false}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } }
        val service = Service(client, session)
        val auth = object : AuthRepository {
            override suspend fun signUpCustomer(email: String, password: String): SignUpResult = error("Not used")
            override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult = error("Not used")
            override suspend fun loginWithGoogle(idToken: String, requestedRole: AccountRole?): LoginResult = error("Not used by this test")
            override suspend fun login(email: String, password: String): LoginResult = error("Not used")
            override suspend fun restoreSession() = session.currentUser.value
            override suspend fun requestPhoneCode(phone: String, isSignUp: Boolean, requestedRole: AccountRole?): PhoneCodeResult = error("Not used")
            override suspend fun verifyPhoneCode(challengeId: String, code: String): PhoneVerificationResult = error("Not used")
            override suspend fun registerWithVerifiedPhone(verificationToken: String, role: AccountRole): LoginResult = error("Not used")
            override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult = error("Not used")
            override suspend fun authenticateWithPhone(challengeId: String, code: String): PhoneAuthenticationResult = error("Not used")
        }
        try {
            val repo = ProviderSetupFakeRepository()
            for ((step, complete, destination) in listOf(
                Triple(ProviderSetupStep.PROFILE, false, HomeStartDestination.PROVIDER_PROFILE_SETUP),
                Triple(ProviderSetupStep.AVAILABILITY, false, HomeStartDestination.PROVIDER_AVAILABILITY),
                Triple(ProviderSetupStep.EXPERIENCE, false, HomeStartDestination.PROVIDER_EXPERIENCE),
                Triple(ProviderSetupStep.VERIFICATION, false, HomeStartDestination.PROVIDER_VERIFICATION),
                Triple(null, false, HomeStartDestination.PROVIDER_PROFILE_SETUP),
                Triple(null, true, HomeStartDestination.PROVIDER_HOME)
            )) {
                repo.progress = ProviderSetupProgress(step)
                val appPreferences = ProviderSetupMemoryAppPreferences().apply {
                    setSetupComplete("provider", AccountRole.SERVICE_PROVIDER, complete)
                }
                val model = AppNavigationViewModel(auth, session, appPreferences,
                    CustomerSetupRepositoryImpl(service), service, TestPreferences(), repo)
                try {
                    advanceUntilIdle()
                    val state = assertIs<AppNavigationUiState.Authenticated>(model.uiState.first { it is AppNavigationUiState.Authenticated })
                    assertFalse(state.setupCheckFailed)
                    assertEquals(0, checks)
                    assertEquals(destination, state.startDestination)
                    assertEquals("provider", state.accountId)
                    assertEquals(AccountRole.SERVICE_PROVIDER, state.role)
                } finally { model.viewModelScope.cancel(); advanceUntilIdle() }
            }

            // Explicit finishSetup() hits onboarding endpoint once and marks setupComplete = true
            val appPreferences = ProviderSetupMemoryAppPreferences().apply {
                saveProviderSetupStep("provider", ProviderSetupStep.VERIFICATION)
            }
            val realProviderRepo = ProviderSetupRepositoryImpl(service, session, ProviderSetupMemoryPreferences(), appPreferences)
            val model = AppNavigationViewModel(auth, session, appPreferences,
                CustomerSetupRepositoryImpl(service), service, TestPreferences(), realProviderRepo)
            try {
                advanceUntilIdle()
                assertEquals(HomeStartDestination.PROVIDER_VERIFICATION, assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
                realProviderRepo.finishSetup()
                advanceUntilIdle()
                assertEquals(1, checks)
                assertTrue(appPreferences.isSetupComplete("provider", AccountRole.SERVICE_PROVIDER))
                assertEquals(HomeStartDestination.PROVIDER_HOME, assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
            } finally { model.viewModelScope.cancel(); advanceUntilIdle() }
        } finally { client.close(); Dispatchers.resetMain() }
    }
}
