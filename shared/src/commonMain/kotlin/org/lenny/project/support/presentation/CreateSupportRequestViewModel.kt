package org.lenny.project.support.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.support.domain.SupportAttachmentDraft
import org.lenny.project.support.domain.SupportBookingSummary
import org.lenny.project.support.domain.SupportCategory
import org.lenny.project.support.domain.SupportFailure
import org.lenny.project.support.domain.SupportRepository
import org.lenny.project.support.domain.SupportRequestType
import org.lenny.project.support.domain.SupportResult

const val MAX_SUPPORT_SUBJECT_LENGTH = 120
const val MAX_SUPPORT_DESCRIPTION_LENGTH = 2000
const val MAX_SUPPORT_ATTACHMENTS = 5

enum class CreateSupportValidationError {
    SUBJECT_REQUIRED,
    DESCRIPTION_REQUIRED,
    BOOKING_REQUIRED
}

data class CreateSupportRequestUiState(
    val requestType: SupportRequestType = SupportRequestType.GENERAL,
    val selectedBookingId: String? = null,
    val availableBookings: List<SupportBookingSummary> = emptyList(),
    val isLoadingBookings: Boolean = false,
    val category: SupportCategory = SupportCategory.OTHER,
    val subject: String = "",
    val description: String = "",
    val attachments: List<SupportAttachmentDraft> = emptyList(),
    val isSubmitting: Boolean = false,
    val validationError: CreateSupportValidationError? = null,
    val submitFailure: SupportFailure? = null
) {
    val selectedBooking: SupportBookingSummary?
        get() = availableBookings.firstOrNull { it.bookingId == selectedBookingId }
}

sealed interface CreateSupportRequestUiEvent {
    data class OnTypeChanged(val type: SupportRequestType) : CreateSupportRequestUiEvent
    data class OnBookingSelected(val bookingId: String) : CreateSupportRequestUiEvent
    data class OnCategoryChanged(val category: SupportCategory) : CreateSupportRequestUiEvent
    data class OnSubjectChanged(val subject: String) : CreateSupportRequestUiEvent
    data class OnDescriptionChanged(val description: String) : CreateSupportRequestUiEvent
    data class OnAddAttachment(val attachment: SupportAttachmentDraft) : CreateSupportRequestUiEvent
    data class OnRemoveAttachment(val attachmentId: String) : CreateSupportRequestUiEvent
    data object OnSubmit : CreateSupportRequestUiEvent
    data object OnDismissError : CreateSupportRequestUiEvent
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
            requestType = if (!initialBookingId.isNullOrBlank()) {
                SupportRequestType.BOOKING
            } else {
                SupportRequestType.GENERAL
            },
            selectedBookingId = initialBookingId?.takeIf { it.isNotBlank() },
            category = if (!initialBookingId.isNullOrBlank()) {
                SupportCategory.BOOKING_ISSUE
            } else {
                SupportCategory.OTHER
            }
        )
    )
    val uiState: StateFlow<CreateSupportRequestUiState> = _uiState.asStateFlow()

    private val _effects = Channel<CreateSupportRequestEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        loadBookings()
    }

    fun onEvent(event: CreateSupportRequestUiEvent) {
        when (event) {
            is CreateSupportRequestUiEvent.OnTypeChanged -> {
                _uiState.update { state ->
                    val nextCategory = if (event.type == SupportRequestType.BOOKING && state.category == SupportCategory.OTHER) {
                        SupportCategory.BOOKING_ISSUE
                    } else {
                        state.category
                    }
                    state.copy(
                        requestType = event.type,
                        category = nextCategory,
                        validationError = null,
                        submitFailure = null
                    )
                }
            }
            is CreateSupportRequestUiEvent.OnBookingSelected -> {
                _uiState.update {
                    it.copy(
                        selectedBookingId = event.bookingId,
                        validationError = null,
                        submitFailure = null
                    )
                }
            }
            is CreateSupportRequestUiEvent.OnCategoryChanged -> {
                _uiState.update { it.copy(category = event.category, submitFailure = null) }
            }
            is CreateSupportRequestUiEvent.OnSubjectChanged -> {
                _uiState.update {
                    it.copy(
                        subject = event.subject.take(MAX_SUPPORT_SUBJECT_LENGTH),
                        validationError = null,
                        submitFailure = null
                    )
                }
            }
            is CreateSupportRequestUiEvent.OnDescriptionChanged -> {
                _uiState.update {
                    it.copy(
                        description = event.description.take(MAX_SUPPORT_DESCRIPTION_LENGTH),
                        validationError = null,
                        submitFailure = null
                    )
                }
            }
            is CreateSupportRequestUiEvent.OnAddAttachment -> {
                _uiState.update { state ->
                    if (state.attachments.size >= MAX_SUPPORT_ATTACHMENTS) state
                    else state.copy(attachments = state.attachments + event.attachment)
                }
            }
            is CreateSupportRequestUiEvent.OnRemoveAttachment -> {
                _uiState.update { state ->
                    state.copy(attachments = state.attachments.filterNot { it.id == event.attachmentId })
                }
            }
            CreateSupportRequestUiEvent.OnDismissError -> {
                _uiState.update { it.copy(validationError = null, submitFailure = null) }
            }
            CreateSupportRequestUiEvent.OnSubmit -> submit()
        }
    }

    private fun loadBookings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBookings = true) }
            val bookings = repository.loadUserBookings()
            _uiState.update { state ->
                state.copy(
                    isLoadingBookings = false,
                    availableBookings = bookings
                )
            }
        }
    }

    private fun submit() {
        val current = _uiState.value
        if (current.isSubmitting) return

        val validationError = when {
            current.requestType == SupportRequestType.BOOKING && current.selectedBookingId.isNullOrBlank() ->
                CreateSupportValidationError.BOOKING_REQUIRED
            current.subject.isBlank() -> CreateSupportValidationError.SUBJECT_REQUIRED
            current.description.isBlank() -> CreateSupportValidationError.DESCRIPTION_REQUIRED
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(validationError = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationError = null, submitFailure = null) }
            val result = repository.createRequest(
                type = current.requestType,
                category = current.category,
                subject = current.subject,
                description = current.description,
                bookingId = if (current.requestType == SupportRequestType.BOOKING) current.selectedBookingId else null,
                attachments = current.attachments
            )
            when (result) {
                is SupportResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.send(CreateSupportRequestEffect.Created(result.value.id))
                }
                is SupportResult.Failure -> {
                    _uiState.update { it.copy(isSubmitting = false, submitFailure = result.reason) }
                }
            }
        }
    }
}
