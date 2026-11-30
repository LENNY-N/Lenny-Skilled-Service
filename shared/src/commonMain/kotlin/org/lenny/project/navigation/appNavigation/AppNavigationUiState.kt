package org.lenny.project.navigation.appNavigation

import org.lenny.project.auth.domain.model.AccountRole

sealed interface AppNavigationUiState {

    data object Loading : AppNavigationUiState
    data object LoggingOut : AppNavigationUiState

    data class Unauthenticated(
        val showOnboarding: Boolean = false,
        val startInLogin: Boolean = false
    ) : AppNavigationUiState

    data class Authenticated(
        val accountId: String,
        val role: AccountRole,
        val startDestination: HomeStartDestination,
        val isCheckingSetup: Boolean = false,
        val setupCheckFailed: Boolean = false
    ) : AppNavigationUiState

    data class Error(
        val message: String,
        val retryLogout: Boolean = false
    ) : AppNavigationUiState
}

enum class HomeStartDestination {
    CUSTOMER_PROFILE_SETUP,
    CUSTOMER_ID_UPLOAD,
    PROVIDER_PROFILE_SETUP,
    PROVIDER_VERIFICATION,
    PROVIDER_AVAILABILITY,
    PROVIDER_EXPERIENCE,
    CUSTOMER_HOME,
    PROVIDER_HOME
}
