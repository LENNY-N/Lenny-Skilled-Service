
package org.lenny.project.navigation.appNavigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.setup.data.dto.ProviderOnboardingStatusResponse
import org.lenny.project.setup.data.repository.CustomerSetupRepository

class AppNavigationViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
    private val appPreferences: AppPreferences,
    private val customerSetupRepository: CustomerSetupRepository,
    private val service: Service,
    private val customerSetupPreferences: CustomerSetupPreferences
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<AppNavigationUiState>(
            AppNavigationUiState.Loading
        )

    val uiState = _uiState.asStateFlow()

    private var navigationJob: Job? = null

    init {
        resolveDestination()
    }

    fun resolveDestination() {

        if (navigationJob?.isActive == true) return

        navigationJob = viewModelScope.launch {
            _uiState.value = AppNavigationUiState.Loading

            try {
                val user = authRepository.restoreSession()

                if (user == null) {
                    _uiState.value =
                        AppNavigationUiState.Unauthenticated(
                            showOnboarding =
                                !appPreferences.hasSeenOnboarding()
                        )

                    return@launch
                }

                val role = resolveRole(user)

                val destination = when (role) {

                    AccountRole.CUSTOMER ->
                        resolveCustomerDestination(user.id)

                    AccountRole.SERVICE_PROVIDER ->
                        resolveProviderDestination(user.id)

                    else -> error("Unsupported account role")
                }

                _uiState.value =
                    AppNavigationUiState.Authenticated(
                        accountId = user.id,
                        role = role,
                        startDestination = destination
                    )

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = AppNavigationUiState.Error(
                    message = "Unable to restore your session. Please retry."
                )
            }
        }
    }

    private suspend fun resolveRole(user: User): AccountRole {

        val savedRole = appPreferences.getSelectedRole(user.id)

        val role = when {

            savedRole != null &&
                    savedRole in user.roles &&
                    (
                            savedRole == AccountRole.CUSTOMER ||
                                    savedRole == AccountRole.SERVICE_PROVIDER
                            ) -> savedRole

            AccountRole.CUSTOMER in user.roles ->
                AccountRole.CUSTOMER

            AccountRole.SERVICE_PROVIDER in user.roles ->
                AccountRole.SERVICE_PROVIDER

            else -> error("No supported account role")
        }

        appPreferences.saveSelectedRole(
            accountId = user.id,
            role = role
        )

        return role
    }

    private suspend fun resolveCustomerDestination(
        accountId: String
    ): HomeStartDestination {

        val onboarding = customerSetupRepository.getOnboarding()

        return when {

            !onboarding.setupComplete ->
                HomeStartDestination.CUSTOMER_PROFILE_SETUP

            customerSetupPreferences.isCustomerIdUploadPending(accountId) ->
                HomeStartDestination.CUSTOMER_ID_UPLOAD

            else ->
                HomeStartDestination.CUSTOMER_HOME
        }
    }

    private suspend fun resolveProviderDestination(
        accountId: String
    ): HomeStartDestination {

        val response = service.getProviderOnboarding()

        check(response.status.isSuccess()) {
            "Unable to retrieve provider onboarding status"
        }

        val onboarding =
            response.body<ProviderOnboardingStatusResponse>()

        if (onboarding.setupComplete) {

            appPreferences.clearProviderSetupStep(accountId)

            return HomeStartDestination.PROVIDER_HOME
        }

        return when (
            appPreferences.getProviderSetupStep(accountId)
        ) {
            ProviderSetupStep.PROFILE,
            null ->
                HomeStartDestination.PROVIDER_PROFILE_SETUP

            ProviderSetupStep.VERIFICATION ->
                HomeStartDestination.PROVIDER_VERIFICATION

            ProviderSetupStep.AVAILABILITY ->
                HomeStartDestination.PROVIDER_AVAILABILITY

            ProviderSetupStep.EXPERIENCE ->
                HomeStartDestination.PROVIDER_EXPERIENCE
        }
    }

    fun onOnboardingFinished() {
        viewModelScope.launch {
            appPreferences.setOnboardingSeen(true)

            _uiState.value =
                AppNavigationUiState.Unauthenticated(
                    showOnboarding = false
                )
        }
    }

    fun onAuthenticated() {
        resolveDestination()
    }

    fun onLogout() {

        navigationJob?.cancel()

        navigationJob = viewModelScope.launch {
            _uiState.value = AppNavigationUiState.Loading

            try {
                sessionManager.clearSession()

                _uiState.value =
                    AppNavigationUiState.Unauthenticated(
                        showOnboarding = false
                    )

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = AppNavigationUiState.Error(
                    message = "Unable to clear your session."
                )
            }
        }
    }

    fun retry() {
        resolveDestination()
    }
}
