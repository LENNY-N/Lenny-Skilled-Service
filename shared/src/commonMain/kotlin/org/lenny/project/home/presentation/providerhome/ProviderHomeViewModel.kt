package org.lenny.project.home.presentation.providerhome

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

class ProviderHomeViewModel : ViewModel() {
    private val _state = MutableStateFlow(ProviderHomeUiState())
    val uiState = _state.asStateFlow()

    fun onEvent(event: ProviderHomeUiEvent) {
        if (_state.value.navigation == ProviderHomeNavigation.Logout) return
        when (event) {
            is ProviderHomeUiEvent.TabSelected -> if (event.index in 0..2) {
                _state.update { it.copy(selectedTab = event.index) }
            }
            is ProviderHomeUiEvent.JobClicked -> navigate(ProviderHomeNavigation.OpenJob(event.job))
            ProviderHomeUiEvent.ChangeDistrictClicked -> navigate(ProviderHomeNavigation.ChangeDistrict)
            ProviderHomeUiEvent.LogoutClicked -> navigate(ProviderHomeNavigation.Logout)
        }
    }

    fun takeNavigation(): ProviderHomeNavigation? =
        _state.getAndUpdate { it.copy(navigation = null) }.navigation

    private fun navigate(navigation: ProviderHomeNavigation) {
        _state.update { it.copy(navigation = navigation) }
    }
}
