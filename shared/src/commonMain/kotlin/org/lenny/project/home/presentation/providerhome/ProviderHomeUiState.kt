package org.lenny.project.home.presentation.providerhome

import org.lenny.project.home.ActiveJob

data class ProviderHomeUiState(
    val providerName: String = "Abebe",
    val district: String = "Bole, Addis Ababa",
    val selectedTab: Int = 0,
    val searchQuery: String = "",
    val navigation: ProviderHomeNavigation? = null
)

sealed interface ProviderHomeUiEvent {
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
