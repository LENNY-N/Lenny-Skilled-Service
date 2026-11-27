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
import org.lenny.project.home.Provider
import org.lenny.project.home.ProviderReview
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
    val selectedWorkIndex: Int? = null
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
}

internal class ProviderDetailsViewModel(private val repository: ProvidersRepository) : ViewModel() {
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
        }
    }

    private fun load(id: String) {
        providerId = id
        request?.cancel()
        reviewsRequest?.cancel()
        state.value = ProviderDetailsUiState(reviewsLoading = true)
        request = viewModelScope.launch {
            val (result, reviewsResult) = coroutineScope {
                val providerDeferred = async { repository.getProvider(id) }
                val reviewsDeferred = async { repository.getProviderReviews(id) }
                providerDeferred.await() to reviewsDeferred.await()
            }
            ensureActive()
            val reviews = reviewsResult.getOrNull().orEmpty()
            val provider = result.getOrNull()?.copy(reviews = reviews)
            state.value = ProviderDetailsUiState(
                provider = provider,
                isLoading = false,
                failed = result.isFailure,
                reviewsLoading = false,
                reviewsFailed = reviewsResult.isFailure,
                ratingCounts = computeRatingCounts(reviews),
                upcomingSlots = upcomingAvailability(provider?.bookingHours.orEmpty())
            )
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
