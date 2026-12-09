package org.lenny.project.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.Provider
import org.lenny.project.jobs.components.BookingFeedbackUiState
import org.lenny.project.jobs.components.BookingReportUiState
import org.lenny.project.jobs.components.FeedbackErrorReason
import org.lenny.project.jobs.components.MAX_REPORT_DESCRIPTION_LENGTH
import org.lenny.project.jobs.components.MAX_RESCHEDULE_REASON_LENGTH
import org.lenny.project.jobs.components.ReportErrorReason
import org.lenny.project.jobs.components.RescheduleErrorReason
import org.lenny.project.jobs.components.RescheduleUiState
import org.lenny.project.jobs.components.buildAddisScheduledStartIso
import org.lenny.project.jobs.components.toFeedbackErrorReason
import org.lenny.project.jobs.components.toRescheduleError
import org.lenny.project.jobs.domain.model.BookingActionItem
import org.lenny.project.jobs.domain.model.BookingActionKind
import org.lenny.project.jobs.domain.model.BookingReschedule
import org.lenny.project.jobs.domain.model.BookingSession
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.model.ReportCategory
import org.lenny.project.jobs.domain.model.ReportEntityType
import org.lenny.project.jobs.domain.model.RescheduleDecision
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.providers.domain.repository.ProvidersRepository

data class CustomerBookingDetailsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val loadFailed: Boolean = false,
    val booking: CustomerBookingDetailsData? = null,
    val feedback: BookingFeedbackUiState = BookingFeedbackUiState(),
    val report: BookingReportUiState = BookingReportUiState(),
    val canRateProvider: Boolean = true,
    val isActionLoading: Boolean = false,
    val actionFailed: Boolean = false,
    val showCancelDialog: Boolean = false,
    val cancelReason: String = "",
    val reschedule: RescheduleUiState = RescheduleUiState()
)

sealed interface CustomerBookingDetailsUiEvent {
    data object Refresh : CustomerBookingDetailsUiEvent
    data object OpenFeedback : CustomerBookingDetailsUiEvent
    data object DismissFeedback : CustomerBookingDetailsUiEvent
    data class SelectRating(val rating: Int) : CustomerBookingDetailsUiEvent
    data class UpdateComment(val comment: String) : CustomerBookingDetailsUiEvent
    data object SubmitFeedback : CustomerBookingDetailsUiEvent
    data object ConfirmCompletion : CustomerBookingDetailsUiEvent
    data object OpenCancelDialog : CustomerBookingDetailsUiEvent
    data object DismissCancelDialog : CustomerBookingDetailsUiEvent
    data class UpdateCancelReason(val reason: String) : CustomerBookingDetailsUiEvent
    data object SubmitCancel : CustomerBookingDetailsUiEvent
    data object OpenReport : CustomerBookingDetailsUiEvent
    data object DismissReport : CustomerBookingDetailsUiEvent
    data class SelectReportCategory(val category: ReportCategory) : CustomerBookingDetailsUiEvent
    data class UpdateReportDescription(val description: String) : CustomerBookingDetailsUiEvent
    data object SubmitReport : CustomerBookingDetailsUiEvent
    data object DismissReportConfirmation : CustomerBookingDetailsUiEvent
    data object OpenReschedule : CustomerBookingDetailsUiEvent
    data object DismissReschedule : CustomerBookingDetailsUiEvent
    data class UpdateRescheduleDate(val date: String) : CustomerBookingDetailsUiEvent
    data class UpdateRescheduleTime(val time: String) : CustomerBookingDetailsUiEvent
    data class UpdateRescheduleReason(val reason: String) : CustomerBookingDetailsUiEvent
    data object SubmitReschedule : CustomerBookingDetailsUiEvent
    data class RespondToReschedule(val rescheduleId: String, val decision: RescheduleDecision) : CustomerBookingDetailsUiEvent
}

data class CustomerBookingDetailsData(
    val activeJob: ActiveJob,
    val rawStatus: String,
    val statusLabel: String,
    val category: String,
    val issueDescription: String,
    val conditions: String,
    val generalArea: String,
    val durationLabel: String?,
    val provider: Provider?,
    val availableActions: List<BookingActionItem> = emptyList(),
    val canProposeReschedule: Boolean = false,
    val reschedule: BookingReschedule? = null,
    val sessions: List<BookingSession> = emptyList()
)

class CustomerBookingDetailsViewModel(
    private val jobsRepository: JobsRepository,
    private val providersRepository: ProvidersRepository,
    private val sessionManager: SessionManager? = null
) : ViewModel() {
    private val _state = MutableStateFlow(CustomerBookingDetailsUiState())
    val uiState: StateFlow<CustomerBookingDetailsUiState> = _state.asStateFlow()
    private var currentBookingId: String? = null
    private var loadJob: Job? = null

    fun load(bookingId: String) {
        if (currentBookingId == bookingId && (_state.value.booking != null || loadJob?.isActive == true)) return
        if (currentBookingId != bookingId) {
            _state.update { it.copy(feedback = BookingFeedbackUiState()) }
        }
        currentBookingId = bookingId
        fetch(bookingId)
    }

    fun refresh() {
        val id = currentBookingId ?: return
        if (loadJob?.isActive == true) return
        fetch(id)
    }

    private fun refreshFromPull() {
        val id = currentBookingId ?: return
        if (_state.value.isRefreshing || _state.value.isActionLoading || loadJob?.isActive == true) return
        _state.update { it.copy(isRefreshing = true) }
        fetch(id, isPullRefresh = true)
    }

    fun onEvent(event: CustomerBookingDetailsUiEvent) {
        when (event) {
            CustomerBookingDetailsUiEvent.Refresh -> refreshFromPull()
            CustomerBookingDetailsUiEvent.OpenFeedback -> _state.update {
                if (it.feedback.isSubmitted || !it.canRateProvider) it
                else it.copy(feedback = it.feedback.copy(isSheetOpen = true, errorReason = null))
            }
            CustomerBookingDetailsUiEvent.DismissFeedback -> _state.update {
                if (it.feedback.isSubmitting) it
                else it.copy(feedback = it.feedback.copy(isSheetOpen = false, errorReason = null))
            }
            is CustomerBookingDetailsUiEvent.SelectRating -> _state.update {
                it.copy(feedback = it.feedback.copy(rating = event.rating.coerceIn(1, 5), errorReason = null))
            }
            is CustomerBookingDetailsUiEvent.UpdateComment -> _state.update {
                it.copy(feedback = it.feedback.copy(comment = event.comment, errorReason = null))
            }
            CustomerBookingDetailsUiEvent.SubmitFeedback -> submitFeedback()
            CustomerBookingDetailsUiEvent.ConfirmCompletion -> confirmCompletion()
            CustomerBookingDetailsUiEvent.OpenCancelDialog -> _state.update {
                if (it.isActionLoading) it else it.copy(showCancelDialog = true, actionFailed = false)
            }
            CustomerBookingDetailsUiEvent.DismissCancelDialog -> _state.update {
                if (it.isActionLoading) it else it.copy(showCancelDialog = false)
            }
            is CustomerBookingDetailsUiEvent.UpdateCancelReason -> _state.update {
                it.copy(cancelReason = event.reason)
            }
            CustomerBookingDetailsUiEvent.SubmitCancel -> submitCancel()
            CustomerBookingDetailsUiEvent.OpenReport -> _state.update {
                it.copy(report = it.report.copy(isSheetOpen = true, errorReason = null))
            }
            CustomerBookingDetailsUiEvent.DismissReport -> _state.update {
                if (it.report.isSubmitting) it
                else it.copy(report = it.report.copy(isSheetOpen = false, errorReason = null))
            }
            is CustomerBookingDetailsUiEvent.SelectReportCategory -> _state.update {
                it.copy(report = it.report.copy(selectedCategory = event.category, errorReason = null))
            }
            is CustomerBookingDetailsUiEvent.UpdateReportDescription -> _state.update {
                it.copy(report = it.report.copy(description = event.description, errorReason = null))
            }
            CustomerBookingDetailsUiEvent.SubmitReport -> submitReport()
            CustomerBookingDetailsUiEvent.DismissReportConfirmation -> _state.update {
                it.copy(report = it.report.copy(showSubmittedConfirmation = false))
            }
            CustomerBookingDetailsUiEvent.OpenReschedule -> _state.update { current ->
                if (current.isActionLoading || current.booking?.canProposeReschedule != true) current
                else current.copy(
                    reschedule = RescheduleUiState(
                        isSheetOpen = true,
                        selectedDate = current.booking.activeJob.scheduledDate.ifBlank { addisDate() },
                        selectedTime = current.booking.activeJob.scheduledTime.substringBefore('–').trim().take(5)
                    )
                )
            }
            CustomerBookingDetailsUiEvent.DismissReschedule -> _state.update {
                if (it.reschedule.isSubmitting) it
                else it.copy(reschedule = it.reschedule.copy(isSheetOpen = false, errorReason = null, serverErrorDetail = null))
            }
            is CustomerBookingDetailsUiEvent.UpdateRescheduleDate -> _state.update {
                it.copy(reschedule = it.reschedule.copy(selectedDate = event.date, errorReason = null, serverErrorDetail = null))
            }
            is CustomerBookingDetailsUiEvent.UpdateRescheduleTime -> _state.update {
                it.copy(reschedule = it.reschedule.copy(selectedTime = event.time, errorReason = null, serverErrorDetail = null))
            }
            is CustomerBookingDetailsUiEvent.UpdateRescheduleReason -> _state.update {
                it.copy(reschedule = it.reschedule.copy(reason = event.reason, errorReason = null, serverErrorDetail = null))
            }
            CustomerBookingDetailsUiEvent.SubmitReschedule -> submitReschedule()
            is CustomerBookingDetailsUiEvent.RespondToReschedule -> respondToReschedule(event.rescheduleId, event.decision)
        }
    }

    private fun confirmCompletion() {
        val bookingId = currentBookingId ?: return
        val current = _state.value
        if (current.isActionLoading) return
        val actionPath = current.booking?.availableActions
            ?.firstOrNull { it.kind == BookingActionKind.CONFIRM_COMPLETION }?.path
        viewModelScope.launch {
            _state.update { it.copy(isActionLoading = true, actionFailed = false) }
            val result = jobsRepository.confirmCustomerBookingCompletion(bookingId, actionPath)
            if (result.isSuccess) {
                fetchSync(bookingId)
                _state.update { it.copy(isActionLoading = false, actionFailed = false) }
            } else {
                _state.update { it.copy(isActionLoading = false, actionFailed = true) }
            }
        }
    }

    private fun submitCancel() {
        val bookingId = currentBookingId ?: return
        val current = _state.value
        if (current.isActionLoading) return
        val actionPath = current.booking?.availableActions
            ?.firstOrNull { it.kind == BookingActionKind.CANCEL }?.path
        viewModelScope.launch {
            _state.update { it.copy(isActionLoading = true, actionFailed = false, showCancelDialog = false) }
            val result = jobsRepository.cancelCustomerBooking(
                bookingId = bookingId,
                reason = current.cancelReason,
                actionPath = actionPath
            )
            if (result.isSuccess) {
                fetchSync(bookingId)
                _state.update { it.copy(isActionLoading = false, actionFailed = false) }
            } else {
                _state.update { it.copy(isActionLoading = false, actionFailed = true) }
            }
        }
    }

    private fun submitReschedule() {
        val bookingId = currentBookingId ?: return
        val current = _state.value.reschedule
        if (current.isSubmitting) return
        val scheduledStartIso = buildAddisScheduledStartIso(current.selectedDate, current.selectedTime)
        if (scheduledStartIso == null) {
            _state.update {
                it.copy(reschedule = it.reschedule.copy(errorReason = RescheduleErrorReason.INVALID_DATE_TIME, serverErrorDetail = null))
            }
            return
        }
        val trimmedReason = current.reason.trim()
        if (trimmedReason.length > MAX_RESCHEDULE_REASON_LENGTH) {
            _state.update {
                it.copy(reschedule = it.reschedule.copy(errorReason = RescheduleErrorReason.REASON_TOO_LONG, serverErrorDetail = null))
            }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(reschedule = it.reschedule.copy(isSubmitting = true, errorReason = null, serverErrorDetail = null))
            }
            val result = jobsRepository.proposeCustomerBookingReschedule(
                bookingId = bookingId,
                scheduledStart = scheduledStartIso,
                reason = trimmedReason.takeIf { it.isNotEmpty() }
            )
            result.fold(
                onSuccess = {
                    fetchSync(bookingId)
                    _state.update { it.copy(reschedule = RescheduleUiState()) }
                },
                onFailure = { error ->
                    val (reason, detail) = error.toRescheduleError()
                    _state.update {
                        it.copy(
                            reschedule = it.reschedule.copy(
                                isSubmitting = false,
                                errorReason = reason,
                                serverErrorDetail = detail
                            )
                        )
                    }
                }
            )
        }
    }

    private fun respondToReschedule(rescheduleId: String, decision: RescheduleDecision) {
        val bookingId = currentBookingId ?: return
        if (_state.value.isActionLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isActionLoading = true, actionFailed = false) }
            val result = jobsRepository.respondToCustomerBookingReschedule(bookingId, rescheduleId, decision)
            if (result.isSuccess) {
                fetchSync(bookingId)
                _state.update { it.copy(isActionLoading = false, actionFailed = false) }
            } else {
                _state.update { it.copy(isActionLoading = false, actionFailed = true) }
            }
        }
    }

    private fun submitReport() {
        val bookingId = currentBookingId ?: return
        val reportedAccountId = _state.value.booking?.activeJob?.provider?.id.orEmpty()
        val current = _state.value.report
        if (current.isSubmitting) return
        val trimmedDescription = current.description.trim()
        if (trimmedDescription.isEmpty() || trimmedDescription.length > MAX_REPORT_DESCRIPTION_LENGTH) {
            _state.update { it.copy(report = it.report.copy(errorReason = ReportErrorReason.VALIDATION)) }
            return
        }
        if (reportedAccountId.isBlank()) {
            _state.update { it.copy(report = it.report.copy(errorReason = ReportErrorReason.GENERIC)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(report = it.report.copy(isSubmitting = true, errorReason = null)) }
            val result = jobsRepository.submitReport(
                reportedAccountId = reportedAccountId,
                category = current.selectedCategory,
                description = trimmedDescription,
                relatedEntityType = ReportEntityType.BOOKING,
                relatedEntityId = bookingId
            )
            if (result.isSuccess) {
                _state.update {
                    it.copy(
                        report = BookingReportUiState(showSubmittedConfirmation = true)
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        report = it.report.copy(
                            isSubmitting = false,
                            errorReason = ReportErrorReason.GENERIC
                        )
                    )
                }
            }
        }
    }

    private fun submitFeedback() {
        val bookingId = currentBookingId ?: return
        if (!_state.value.canRateProvider) return
        val current = _state.value.feedback
        if (current.isSubmitting || current.isSubmitted || current.rating !in 1..5) return
        viewModelScope.launch {
            _state.update { it.copy(feedback = it.feedback.copy(isSubmitting = true, errorReason = null)) }
            val result = jobsRepository.submitProviderFeedback(
                bookingId = bookingId,
                rating = current.rating,
                comment = current.comment
            )
            if (result.isSuccess) {
                _state.update {
                    it.copy(
                        feedback = it.feedback.copy(
                            isSheetOpen = false,
                            isSubmitting = false,
                            isSubmitted = true,
                            errorReason = null
                        )
                    )
                }
                fetch(bookingId)
            } else {
                val reason = result.exceptionOrNull()?.toFeedbackErrorReason() ?: FeedbackErrorReason.GENERIC
                _state.update {
                    it.copy(
                        feedback = it.feedback.copy(
                            isSubmitting = false,
                            isSubmitted = reason == FeedbackErrorReason.ALREADY_SUBMITTED,
                            errorReason = reason
                        )
                    )
                }
            }
        }
    }

    private fun fetch(bookingId: String, isPullRefresh: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (_state.value.booking == null) {
                _state.update { it.copy(isLoading = true, loadFailed = false) }
            }
            try {
                fetchSync(bookingId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        loadFailed = _state.value.booking == null
                    )
                }
            } finally {
                if (isPullRefresh) {
                    _state.update { it.copy(isRefreshing = false) }
                }
            }
        }
    }

    private suspend fun fetchSync(bookingId: String) {
        val booking = jobsRepository.getCustomerBooking(bookingId)
        if (booking == null) {
            _state.update { it.copy(isLoading = false, isRefreshing = false, loadFailed = false, booking = null) }
            return
        }
        val provider = booking.providerId.takeIf(String::isNotBlank)?.let { providerId ->
            try {
                providersRepository.getProvider(providerId).getOrNull()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }
        val alreadyReviewed = jobsRepository.hasSubmittedProviderFeedback(bookingId)
        val currentUserId = sessionManager?.currentUser?.value?.id
        val isSelfBooking = !currentUserId.isNullOrBlank() && booking.providerId == currentUserId
        _state.update {
            it.copy(
                isLoading = false,
                isRefreshing = false,
                loadFailed = false,
                booking = booking.toDetailsData(provider),
                canRateProvider = !isSelfBooking,
                feedback = it.feedback.copy(isSubmitted = it.feedback.isSubmitted || alreadyReviewed)
            )
        }
    }

    private fun CustomerBooking.toDetailsData(provider: Provider?): CustomerBookingDetailsData {
        val resolvedProvider = provider ?: Provider(
            id = providerId,
            name = "",
            trade = category,
            rating = 0f,
            reviewCount = 0,
            distanceKm = 0f,
            area = generalArea,
            hourlyRate = agreedPrice.toInt(),
            hasPublicName = false
        )
        val activeJob = ActiveJob(
            id = id,
            title = title.ifBlank { description.lineSequence().firstOrNull()?.trim().orEmpty() },
            category = category,
            provider = resolvedProvider,
            status = jobStatus,
            scheduledDate = scheduledDateText,
            scheduledTime = scheduledTimeRangeText,
            address = exactLocation.ifBlank { locationUrl?.takeIf(String::isNotBlank) ?: generalArea },
            agreedRate = agreedPrice.toInt(),
            estimatedHours = estimatedHours,
            notes = specialInstructions
        )
        return CustomerBookingDetailsData(
            activeJob = activeJob,
            rawStatus = status,
            statusLabel = statusOptionLabel,
            category = category,
            issueDescription = description,
            conditions = conditions,
            generalArea = generalArea,
            durationLabel = expectedTimeline.trim().takeIf { it.isNotBlank() },
            provider = provider,
            availableActions = availableActions,
            canProposeReschedule = canProposeReschedule,
            reschedule = reschedule,
            sessions = sessions
        )
    }
}
