package org.lenny.project.home.presentation.providerhome

import org.lenny.project.home.ActiveJob
import org.lenny.project.home.domain.model.ProviderHomeHeader

data class ProviderHomeUiState(
    val header: ProviderHomeHeader = ProviderHomeHeader(),
    val isLoadingProfile: Boolean = true,
    val isRefreshing: Boolean = false,
    val profileLoadFailed: Boolean = false,
    val selectedTab: Int = 0,
    val searchQuery: String = "",
    val navigation: ProviderHomeNavigation? = null
)

sealed interface ProviderHomeUiEvent {
    data object Refresh : ProviderHomeUiEvent
    data object RetryProfile : ProviderHomeUiEvent
    data class TabSelected(val index: Int) : ProviderHomeUiEvent
    data class JobClicked(val job: ActiveJob) : ProviderHomeUiEvent
    data object ChangeDistrictClicked : ProviderHomeUiEvent
    data object LogoutClicked : ProviderHomeUiEvent
}

sealed interface ProviderHomeNavigation {
    data class OpenJob(val job: ActiveJob) : ProviderHomeNavigation
    data object ChangeDistrict : ProviderHomeNavigation
    data object Logout : ProviderHomeNavigation
}
