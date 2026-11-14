package org.lenny.project.setup.presentation.availability

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProviderAvailabilityUiState(
    val availableForJobs: Boolean = true,
    val days: List<DayAvailability> = List(7) { index -> DayAvailability(index != 6, listOf(TimeRange())) }
)

sealed interface ProviderAvailabilityUiEvent {
    data class AvailabilityChanged(val value: Boolean) : ProviderAvailabilityUiEvent
    data class DaysChanged(val value: List<DayAvailability>) : ProviderAvailabilityUiEvent
}

class ProviderAvailabilityViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ProviderAvailabilityUiState())
    val uiState = _uiState.asStateFlow()

    fun onEvent(event: ProviderAvailabilityUiEvent) {
        _uiState.update { state ->
            when (event) {
                is ProviderAvailabilityUiEvent.AvailabilityChanged -> state.copy(availableForJobs = event.value)
                is ProviderAvailabilityUiEvent.DaysChanged -> state.copy(days = event.value.toList())
            }
        }
    }
}
