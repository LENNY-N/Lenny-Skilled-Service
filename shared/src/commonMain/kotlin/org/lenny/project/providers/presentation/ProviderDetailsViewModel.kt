package org.lenny.project.providers.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.lenny.project.providers.domain.model.ProviderUpcomingSlot
import org.lenny.project.providers.domain.model.upcomingAvailability
import kotlinx.coroutines.launch
import org.lenny.project.home.Provider
import org.lenny.project.providers.domain.repository.ProvidersRepository

internal data class ProviderDetailsUiState(
    val provider: Provider? = null,
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    val upcomingSlots: List<ProviderUpcomingSlot> = emptyList(),
    val availabilityExpanded: Boolean = false,
    val selectedWorkIndex: Int? = null
)

sealed interface ProviderDetailsUiEvent {
    data class Load(val providerId: String) : ProviderDetailsUiEvent
    data object Retry : ProviderDetailsUiEvent
    data object ToggleAvailability : ProviderDetailsUiEvent
    data class ViewWorkSample(val index: Int) : ProviderDetailsUiEvent
    data object DismissWorkSample : ProviderDetailsUiEvent
}

internal class ProviderDetailsViewModel(private val repository: ProvidersRepository) : ViewModel() {
    private val state = MutableStateFlow(ProviderDetailsUiState())
    val uiState = state.asStateFlow()

    private var providerId: String? = null
    private var request: Job? = null

    fun onEvent(event: ProviderDetailsUiEvent) {
        when (event) {
            is ProviderDetailsUiEvent.Load -> if (providerId != event.providerId) load(event.providerId)
            ProviderDetailsUiEvent.Retry -> providerId?.let(::load)
            ProviderDetailsUiEvent.ToggleAvailability -> state.update {
                it.copy(availabilityExpanded = !it.availabilityExpanded)
            }
            is ProviderDetailsUiEvent.ViewWorkSample -> state.update {
                if (it.provider?.previousWork?.getOrNull(event.index) != null) it.copy(selectedWorkIndex = event.index)
                else it
            }
            ProviderDetailsUiEvent.DismissWorkSample -> state.update { it.copy(selectedWorkIndex = null) }
        }
    }

    private fun load(id: String) {
        providerId = id
        request?.cancel()
        state.value = ProviderDetailsUiState()
        request = viewModelScope.launch {
            val result = repository.getProvider(id)
            ensureActive()
            state.value = ProviderDetailsUiState(
                provider = result.getOrNull(),
                isLoading = false,
                failed = result.isFailure,
                upcomingSlots = upcomingAvailability(result.getOrNull()?.bookingHours.orEmpty())
            )
        }
    }
}
