package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.navigation.appNavigation.*
import org.lenny.project.setup.domain.model.ProviderSetupProgress
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderSetupNavigationTest {
    @Test
    fun savedStepsAndLocalMockCompletionResolveWithoutSkippingToBackendProfileCompletion() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = ProviderSetupFakeSession()
        val client = HttpClient(MockEngine { error("Saved progress must not query backend completion") })
        val service = Service(client, session)
        val auth = object : AuthRepository {
            override suspend fun signUpCustomer(email: String, password: String): SignUpResult = error("Not used")
            override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult = error("Not used")
            override suspend fun login(email: String, password: String): LoginResult = error("Not used")
            override suspend fun restoreSession() = session.currentUser.value
        }
        try {
            val repo = ProviderSetupFakeRepository()
            for ((step, destination) in listOf(
                ProviderSetupStep.PROFILE to HomeStartDestination.PROVIDER_PROFILE_SETUP,
                ProviderSetupStep.AVAILABILITY to HomeStartDestination.PROVIDER_AVAILABILITY,
                ProviderSetupStep.EXPERIENCE to HomeStartDestination.PROVIDER_EXPERIENCE,
                ProviderSetupStep.VERIFICATION to HomeStartDestination.PROVIDER_VERIFICATION,
                null to HomeStartDestination.PROVIDER_HOME
            )) {
                repo.progress = ProviderSetupProgress(step, mockCompleted = step == null)
                val model = AppNavigationViewModel(auth, session, ProviderSetupMemoryAppPreferences(),
                    CustomerSetupRepositoryImpl(service), service, TestPreferences(), repo)
                try {
                    advanceUntilIdle()
                    val state = assertIs<AppNavigationUiState.Authenticated>(model.uiState.value)
                    assertEquals(destination, state.startDestination)
                    assertEquals("provider", state.accountId)
                    assertEquals(AccountRole.SERVICE_PROVIDER, state.role)
                } finally { model.viewModelScope.cancel(); advanceUntilIdle() }
            }
        } finally { client.close(); Dispatchers.resetMain() }
    }
}
