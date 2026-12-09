package org.lenny.project.support.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.support.domain.*

const val MAX_SUPPORT_DESCRIPTION_LENGTH = 4000

data class CreateSupportRequestUiState(
    val requestType: SupportRequestType = SupportRequestType.SUPPORT,
    val selectedBookingId: String? = null,
    val availableBookings: List<SupportBookingSummary> = emptyList(),
    val isLoadingBookings: Boolean = true,
    val bookingsFailure: SupportFailure? = null,
    val description: String = "",
    val isSubmitting: Boolean = false,
    val descriptionRequired: Boolean = false,
    val submitFailure: SupportFailure? = null
) {
    val selectedBooking: SupportBookingSummary?
        get() = availableBookings.firstOrNull { it.bookingId == selectedBookingId }
}

sealed interface CreateSupportRequestUiEvent {
    data class OnTypeChanged(val type: SupportRequestType) : CreateSupportRequestUiEvent
    data class OnBookingSelected(val bookingId: String?) : CreateSupportRequestUiEvent
    data class OnDescriptionChanged(val description: String) : CreateSupportRequestUiEvent
    data object OnRetryBookings : CreateSupportRequestUiEvent
    data object OnSubmit : CreateSupportRequestUiEvent
}

sealed interface CreateSupportRequestEffect {
    data class Created(val requestId: String) : CreateSupportRequestEffect
}

class CreateSupportRequestViewModel(
    initialBookingId: String?,
    private val repository: SupportRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        CreateSupportRequestUiState(
            requestType = if (initialBookingId.isNullOrBlank()) SupportRequestType.SUPPORT else SupportRequestType.BOOKING_DISPUTE,
            selectedBookingId = initialBookingId?.takeIf { it.isNotBlank() }
        )
    )
    val uiState = _uiState.asStateFlow()
    private val _effects = Channel<CreateSupportRequestEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init { loadBookings() }

    fun onEvent(event: CreateSupportRequestUiEvent) {
        if (_uiState.value.isSubmitting) return
        when (event) {
            is CreateSupportRequestUiEvent.OnTypeChanged ->
                _uiState.update { it.copy(requestType = event.type, submitFailure = null) }
            is CreateSupportRequestUiEvent.OnBookingSelected ->
                _uiState.update { it.copy(selectedBookingId = event.bookingId, submitFailure = null) }
            is CreateSupportRequestUiEvent.OnDescriptionChanged ->
                _uiState.update {
                    it.copy(description = event.description.take(MAX_SUPPORT_DESCRIPTION_LENGTH), descriptionRequired = false, submitFailure = null)
                }
            CreateSupportRequestUiEvent.OnRetryBookings -> loadBookings()
            CreateSupportRequestUiEvent.OnSubmit -> submit()
        }
    }

    private fun loadBookings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBookings = true, bookingsFailure = null) }
            when (val result = repository.loadUserBookings()) {
                is SupportResult.Success -> _uiState.update {
                    it.copy(isLoadingBookings = false, availableBookings = result.value)
                }
                is SupportResult.Failure -> _uiState.update {
                    it.copy(isLoadingBookings = false, bookingsFailure = result.reason)
                }
            }
        }
    }

    private fun submit() {
        val current = _uiState.value
        if (current.isSubmitting) return
        if (current.description.isBlank()) {
            _uiState.update { it.copy(descriptionRequired = true) }
            return
        }
        // Set synchronously so rapid taps cannot enqueue duplicate requests.
        _uiState.update { it.copy(isSubmitting = true, descriptionRequired = false, submitFailure = null) }
        viewModelScope.launch {
            when (val result = repository.createRequest(current.requestType, current.description, current.selectedBookingId)) {
                is SupportResult.Success -> _effects.send(CreateSupportRequestEffect.Created(result.value.id))
                is SupportResult.Failure -> _uiState.update { it.copy(isSubmitting = false, submitFailure = result.reason) }
            }
        }
    }
}
