package org.lenny.project.support.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.support.domain.*

data class SupportRequestDetailUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val detail: SupportRequestDetail? = null,
    val failure: SupportFailure? = null,
    val booking: SupportBookingSummary? = null,
    val isLoadingBooking: Boolean = false
)

sealed interface SupportRequestDetailUiEvent {
    data object OnRefresh : SupportRequestDetailUiEvent
}

class SupportRequestDetailViewModel(
    private val requestId: String,
    private val repository: SupportRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SupportRequestDetailUiState())
    val uiState = _uiState.asStateFlow()
    init { load(false) }

    fun onEvent(event: SupportRequestDetailUiEvent) {
        when (event) { SupportRequestDetailUiEvent.OnRefresh -> load(true) }
    }

    private fun load(isRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, failure = null)
                else it.copy(isLoading = true, failure = null)
            }
            when (val result = repository.getRequestDetail(requestId)) {
                is SupportResult.Success -> {
                    val bookingId = result.value.bookingId
                    _uiState.update {
                        it.copy(
                            isLoading = false, isRefreshing = false, detail = result.value, failure = null,
                            booking = it.booking?.takeIf { booking -> booking.bookingId == bookingId },
                            isLoadingBooking = bookingId != null
                        )
                    }
                    if (bookingId != null) {
                        val bookings = repository.loadUserBookings()
                        _uiState.update {
                            it.copy(
                                isLoadingBooking = false,
                                booking = (bookings as? SupportResult.Success)?.value
                                    ?.firstOrNull { booking -> booking.bookingId == bookingId } ?: it.booking
                            )
                        }
                    }
                }
                is SupportResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, failure = result.reason)
                }
            }
        }
    }
}
