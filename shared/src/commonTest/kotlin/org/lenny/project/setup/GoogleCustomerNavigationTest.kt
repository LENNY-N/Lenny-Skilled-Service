package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.navigation.appNavigation.*
import org.lenny.project.setup.domain.model.OnboardingStatus
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupViewModel
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class GoogleCustomerNavigationTest {
    @Test fun backendCompletionRefreshesLocalRoutingAndFailuresUseCachedProgress() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = TestSession()
        val client = HttpClient(MockEngine { error("Startup must not call /onboarding") })
        val service = Service(client, session)
        val auth = object : AuthRepository {
            override suspend fun restoreSession() = session.currentUser.value
            override suspend fun loginWithGoogle(idToken: String, requestedRole: AccountRole?): LoginResult = error("unused")
            override suspend fun login(email: String, password: String): LoginResult = error("unused")
            override suspend fun signUpCustomer(email: String, password: String): SignUpResult = error("unused")
            override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult = error("unused")
            override suspend fun requestPhoneCode(phone: String, isSignUp: Boolean, requestedRole: AccountRole?): PhoneCodeResult = error("unused")
            override suspend fun verifyPhoneCode(challengeId: String, code: String): PhoneVerificationResult = error("unused")
            override suspend fun registerWithVerifiedPhone(verificationToken: String, role: AccountRole): LoginResult = error("unused")
            override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult = error("unused")
            override suspend fun authenticateWithPhone(challengeId: String, code: String): PhoneAuthenticationResult = error("unused")
        }
        try {
            for (serverComplete in listOf(false, true)) {
                for ((complete, pending, expected) in listOf(
                    Triple(false, false, HomeStartDestination.CUSTOMER_PROFILE_SETUP),
                    Triple(false, true, HomeStartDestination.CUSTOMER_ID_UPLOAD),
                    Triple(true, true, HomeStartDestination.CUSTOMER_ID_UPLOAD),
                    Triple(true, false, HomeStartDestination.CUSTOMER_HOME)
                )) {
                    val appPreferences = ProviderSetupMemoryAppPreferences().apply {
                        setSetupComplete(session.currentUser.value!!.id, AccountRole.CUSTOMER, complete)
                    }
                    val repo = object : CustomerSetupRepository by CustomerSetupRepositoryImpl(service) {
                        override suspend fun getOnboarding(): OnboardingStatus =
                            if (serverComplete) OnboardingStatus(true, false, true, "UNVERIFIED")
                            else error("Onboarding temporarily unavailable")
                    }
                    val model = AppNavigationViewModel(auth, session, appPreferences, repo,
                        service, TestPreferences().apply { this.pending = pending }, ProviderSetupFakeRepository())
                    try {
                        advanceUntilIdle()
                        assertEquals(if (serverComplete) HomeStartDestination.CUSTOMER_HOME else expected,
                            assertIs<AppNavigationUiState.Authenticated>(model.uiState.value).startDestination)
                        assertEquals(serverComplete || complete,
                            appPreferences.isSetupComplete(session.currentUser.value!!.id, AccountRole.CUSTOMER))
                    } finally { model.viewModelScope.cancel() }
                }
            }

            // Mandatory evidence prevents an unfinished customer setup from reaching Home.
            val appPreferences = ProviderSetupMemoryAppPreferences()
            val setupPrefs = TestPreferences().apply { pending = true }
            val repo = object : CustomerSetupRepository by CustomerSetupRepositoryImpl(service) {
                override suspend fun getDistricts() = emptyList<org.lenny.project.auth.core.preferences.ServiceArea>()
                override suspend fun getProfile(): org.lenny.project.setup.domain.model.CustomerProfile = error("none")
                override suspend fun getOnboarding() = OnboardingStatus(false, false, true)
            }
            val navModel = AppNavigationViewModel(auth, session, appPreferences, repo, service, setupPrefs, ProviderSetupFakeRepository())
            val setupModel = CustomerProfileSetupViewModel(repo, session, setupPrefs, appPreferences)
            try {
                advanceUntilIdle()
                assertEquals(HomeStartDestination.CUSTOMER_ID_UPLOAD, assertIs<AppNavigationUiState.Authenticated>(navModel.uiState.value).startDestination)
                setupModel.submitVerification()
                advanceUntilIdle()
                assertFalse(setupModel.uiState.value.verificationSubmitted)
                assertFalse(appPreferences.isSetupComplete(session.currentUser.value!!.id, AccountRole.CUSTOMER))
                assertEquals(HomeStartDestination.CUSTOMER_ID_UPLOAD, assertIs<AppNavigationUiState.Authenticated>(navModel.uiState.value).startDestination)
            } finally {
                setupModel.viewModelScope.cancel()
                navModel.viewModelScope.cancel()
            }
        } finally { client.close(); Dispatchers.resetMain() }
    }
}
