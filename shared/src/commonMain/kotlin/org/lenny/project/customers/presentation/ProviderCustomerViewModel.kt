package org.lenny.project.customers.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.customers.domain.*
import kotlin.math.roundToInt

data class CustomerProfileUiState(
    val isLoading: Boolean = true,
    val failed: Boolean = false,
    val profile: CustomerProfile? = null,
    val photo: ByteArray? = null,
    val photoLoading: Boolean = false,
    val photoFailed: Boolean = false,
    val reviewsLoading: Boolean = false,
    val reviewsFailed: Boolean = false,
    val showAllReviews: Boolean = false
)

sealed interface CustomerProfileUiEvent {
    data class Load(val target: CustomerProfileTarget) : CustomerProfileUiEvent
    data object Retry : CustomerProfileUiEvent
    data object RetryPhoto : CustomerProfileUiEvent
    data object RetryReviews : CustomerProfileUiEvent
    data object OpenAllReviews : CustomerProfileUiEvent
    data object DismissAllReviews : CustomerProfileUiEvent
}

class ProviderCustomerViewModel(private val repository: ProviderCustomersRepository) : ViewModel() {
    private val state = MutableStateFlow(CustomerProfileUiState())
    val uiState = state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomerProfileUiState())
    private var target: CustomerProfileTarget? = null
    private var loadJob: Job? = null
    private var photoJob: Job? = null
    private var reviewsJob: Job? = null

    fun onEvent(event: CustomerProfileUiEvent) {
        when (event) {
            is CustomerProfileUiEvent.Load -> if (target != event.target) { target = event.target; load(event.target) }
            CustomerProfileUiEvent.Retry -> target?.let(::load)
            CustomerProfileUiEvent.RetryPhoto -> target?.takeIf {
                state.value.profile?.hasPhoto == true && !state.value.photoLoading
            }?.let(::loadPhoto)
            CustomerProfileUiEvent.RetryReviews -> state.value.profile?.id?.let(::loadReviews)
            CustomerProfileUiEvent.OpenAllReviews -> state.update { it.copy(showAllReviews = true) }
            CustomerProfileUiEvent.DismissAllReviews -> state.update { it.copy(showAllReviews = false) }
        }
    }

    private fun load(value: CustomerProfileTarget) {
        loadJob?.cancel()
        photoJob?.cancel()
        reviewsJob?.cancel()
        state.value = CustomerProfileUiState()
        loadJob = viewModelScope.launch {
            try {
                val profile = repository.getProfile(value)
                currentCoroutineContext().ensureActive()
                if (target != value) return@launch
                val needsFullReviews = profile.reviews.isEmpty() ||
                    profile.reviews.any { it.reviewerName.isBlank() || it.reviewerPhotoUrl.isNullOrBlank() }
                state.value = CustomerProfileUiState(
                    isLoading = false,
                    profile = profile,
                    reviewsLoading = profile.reviews.isEmpty()
                )
                if (profile.hasPhoto) loadPhoto(value)
                if (needsFullReviews) loadReviews(profile.id)
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                if (target == value) state.value = CustomerProfileUiState(isLoading = false, failed = true)
            }
        }
    }

    private fun loadReviews(customerId: String) {
        reviewsJob?.cancel()
        val hasExistingReviews = state.value.profile?.reviews?.isNotEmpty() == true
        state.update { it.copy(reviewsLoading = !hasExistingReviews, reviewsFailed = false) }
        reviewsJob = viewModelScope.launch {
            val result = repository.getReviews(customerId)
            currentCoroutineContext().ensureActive()
            val reviews = result.getOrNull()
            state.update { current ->
                if (current.profile?.id != customerId) return@update current
                val updatedProfile = if (!reviews.isNullOrEmpty() || (reviews != null && current.profile.reviews.isEmpty())) {
                    val counts = if (reviews.isNotEmpty()) {
                        (1..5).associateWith { star -> reviews.count { it.rating.roundToInt() == star } }
                    } else {
                        current.profile.ratingCounts
                    }
                    current.profile.copy(reviews = reviews, ratingCounts = counts)
                } else {
                    current.profile
                }
                current.copy(
                    profile = updatedProfile,
                    reviewsLoading = false,
                    reviewsFailed = result.isFailure && updatedProfile.reviews.isEmpty()
                )
            }
        }
    }

    private fun loadPhoto(value: CustomerProfileTarget) {
        photoJob?.cancel()
        state.update { it.copy(photoLoading = true, photoFailed = false, photo = null) }
        photoJob = viewModelScope.launch {
            try {
                val bytes = repository.getPhoto(value)
                currentCoroutineContext().ensureActive()
                if (target != value) return@launch
                state.update { it.copy(photo = bytes, photoLoading = false) }
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                if (target == value) state.update { it.copy(photoLoading = false, photoFailed = true) }
            }
        }
    }
}
