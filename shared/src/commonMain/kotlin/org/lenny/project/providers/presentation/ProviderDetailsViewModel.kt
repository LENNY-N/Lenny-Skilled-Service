package org.lenny.project.providers.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.lenny.project.providers.domain.model.ProviderUpcomingSlot
import org.lenny.project.providers.domain.model.upcomingAvailability
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.home.Provider
import org.lenny.project.home.ProviderReview
import org.lenny.project.jobs.components.BookingReportUiState
import org.lenny.project.jobs.components.MAX_REPORT_DESCRIPTION_LENGTH
import org.lenny.project.jobs.components.ReportErrorReason
import org.lenny.project.jobs.domain.model.ReportCategory
import org.lenny.project.jobs.domain.model.ReportEntityType
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.providers.domain.repository.ProvidersRepository
import kotlin.math.roundToInt

internal data class ProviderDetailsUiState(
    val provider: Provider? = null,
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    val reviewsLoading: Boolean = false,
    val reviewsFailed: Boolean = false,
    val ratingCounts: Map<Int, Int> = emptyMap(),
    val showAllReviews: Boolean = false,
    val upcomingSlots: List<ProviderUpcomingSlot> = emptyList(),
    val availabilityExpanded: Boolean = false,
    val selectedWorkIndex: Int? = null,
    val currentAccountId: String? = null,
    val isCounterpartBlocked: Boolean = false,
    val reportingReview: ProviderReview? = null,
    val report: BookingReportUiState = BookingReportUiState()
)

sealed interface ProviderDetailsUiEvent {
    data class Load(val providerId: String) : ProviderDetailsUiEvent
    data object Retry : ProviderDetailsUiEvent
    data object RetryReviews : ProviderDetailsUiEvent
    data object OpenAllReviews : ProviderDetailsUiEvent
    data object DismissAllReviews : ProviderDetailsUiEvent
    data object ToggleAvailability : ProviderDetailsUiEvent
    data class ViewWorkSample(val index: Int) : ProviderDetailsUiEvent
    data object DismissWorkSample : ProviderDetailsUiEvent
    data class OpenReportReview(val review: ProviderReview) : ProviderDetailsUiEvent
    data class SelectReportCategory(val category: ReportCategory) : ProviderDetailsUiEvent
    data class UpdateReportDescription(val description: String) : ProviderDetailsUiEvent
    data object SubmitReport : ProviderDetailsUiEvent
    data object DismissReport : ProviderDetailsUiEvent
    data object DismissReportConfirmation : ProviderDetailsUiEvent
}

internal class ProviderDetailsViewModel(
    private val repository: ProvidersRepository,
    private val jobsRepository: JobsRepository? = null,
    private val messagingRepository: MessagingRepository? = null,
    private val sessionManager: SessionManager? = null
) : ViewModel() {
    private val state = MutableStateFlow(ProviderDetailsUiState())
    val uiState = state.asStateFlow()

    private var providerId: String? = null
    private var request: Job? = null
    private var reviewsRequest: Job? = null

    fun onEvent(event: ProviderDetailsUiEvent) {
        when (event) {
            is ProviderDetailsUiEvent.Load -> if (providerId != event.providerId) load(event.providerId)
            ProviderDetailsUiEvent.Retry -> providerId?.let(::load)
            ProviderDetailsUiEvent.RetryReviews -> providerId?.let(::loadReviews)
            ProviderDetailsUiEvent.OpenAllReviews -> state.update { it.copy(showAllReviews = true) }
            ProviderDetailsUiEvent.DismissAllReviews -> state.update { it.copy(showAllReviews = false) }
            ProviderDetailsUiEvent.ToggleAvailability -> state.update {
                it.copy(availabilityExpanded = !it.availabilityExpanded)
            }
            is ProviderDetailsUiEvent.ViewWorkSample -> state.update {
                if (it.provider?.previousWork?.getOrNull(event.index) != null) it.copy(selectedWorkIndex = event.index)
                else it
            }
            ProviderDetailsUiEvent.DismissWorkSample -> state.update { it.copy(selectedWorkIndex = null) }
            is ProviderDetailsUiEvent.OpenReportReview -> state.update {
                it.copy(
                    reportingReview = event.review,
                    report = BookingReportUiState(isSheetOpen = true)
                )
            }
            is ProviderDetailsUiEvent.SelectReportCategory -> state.update {
                it.copy(report = it.report.copy(selectedCategory = event.category, errorReason = null))
            }
            is ProviderDetailsUiEvent.UpdateReportDescription -> state.update {
                it.copy(report = it.report.copy(description = event.description, errorReason = null))
            }
            ProviderDetailsUiEvent.SubmitReport -> submitReviewReport()
            ProviderDetailsUiEvent.DismissReport -> state.update {
                if (it.report.isSubmitting) it
                else it.copy(reportingReview = null, report = BookingReportUiState())
            }
            ProviderDetailsUiEvent.DismissReportConfirmation -> state.update {
                it.copy(report = it.report.copy(showSubmittedConfirmation = false))
            }
        }
    }

    private fun load(id: String) {
        providerId = id
        request?.cancel()
        reviewsRequest?.cancel()
        val currentAccountId = sessionManager?.currentUser?.value?.id
        state.value = ProviderDetailsUiState(reviewsLoading = true, currentAccountId = currentAccountId)
        request = viewModelScope.launch {
            val (providerPair, blocksResult) = coroutineScope {
                val providerDeferred = async { repository.getProvider(id) }
                val reviewsDeferred = async { repository.getProviderReviews(id) }
                val blocksDeferred = async { messagingRepository?.getBlockedUsers() }
                (providerDeferred.await() to reviewsDeferred.await()) to blocksDeferred.await()
            }
            val (result, reviewsResult) = providerPair
            ensureActive()
            val reviews = reviewsResult.getOrNull().orEmpty()
            val provider = result.getOrNull()?.copy(reviews = reviews)
            val isBlocked = (blocksResult as? MessagingResult.Success)
                ?.data
                ?.any { it.blockedAccountId == id }
                ?: false
            state.value = ProviderDetailsUiState(
                provider = provider,
                isLoading = false,
                failed = result.isFailure,
                reviewsLoading = false,
                reviewsFailed = reviewsResult.isFailure,
                ratingCounts = computeRatingCounts(reviews),
                upcomingSlots = upcomingAvailability(provider?.bookingHours.orEmpty()),
                currentAccountId = currentAccountId,
                isCounterpartBlocked = isBlocked
            )
        }
    }

    private fun submitReviewReport() {
        val current = state.value
        val review = current.reportingReview ?: return
        val reportedAccountId = review.reviewerAccountId?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val repo = jobsRepository ?: return
        val trimmed = current.report.description.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_REPORT_DESCRIPTION_LENGTH) {
            state.update {
                it.copy(report = it.report.copy(errorReason = ReportErrorReason.VALIDATION))
            }
            return
        }
        viewModelScope.launch {
            state.update { it.copy(report = it.report.copy(isSubmitting = true, errorReason = null)) }
            val result = repo.submitReport(
                reportedAccountId = reportedAccountId,
                category = current.report.selectedCategory,
                description = trimmed,
                relatedEntityType = ReportEntityType.REVIEW,
                relatedEntityId = review.id
            )
            state.update { latest ->
                if (result.isSuccess) {
                    latest.copy(
                        reportingReview = null,
                        report = BookingReportUiState(showSubmittedConfirmation = true)
                    )
                } else {
                    latest.copy(
                        report = latest.report.copy(
                            isSubmitting = false,
                            errorReason = ReportErrorReason.GENERIC
                        )
                    )
                }
            }
        }
    }

    private fun loadReviews(id: String) {
        reviewsRequest?.cancel()
        state.update { it.copy(reviewsLoading = true, reviewsFailed = false) }
        reviewsRequest = viewModelScope.launch {
            val reviewsResult = repository.getProviderReviews(id)
            ensureActive()
            val reviews = reviewsResult.getOrNull()
            state.update { current ->
                current.copy(
                    provider = if (reviews != null) current.provider?.copy(reviews = reviews) else current.provider,
                    reviewsLoading = false,
                    reviewsFailed = reviewsResult.isFailure,
                    ratingCounts = if (reviews != null) computeRatingCounts(reviews) else current.ratingCounts
                )
            }
        }
    }

    private fun computeRatingCounts(reviews: List<ProviderReview>): Map<Int, Int> {
        if (reviews.isEmpty()) return emptyMap()
        return (1..5).associateWith { star -> reviews.count { it.rating.roundToInt() == star } }
    }
}
