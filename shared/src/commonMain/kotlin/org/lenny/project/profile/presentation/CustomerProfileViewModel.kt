package org.lenny.project.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.home.ProviderReview
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.navigation.session.MainSessionStore
import kotlin.math.roundToInt

class CustomerProfileViewModel(
    private val repository: CustomerProfileRepository,
    accountRepository: ProfileAccountRepository,
    private val session: SessionManager,
    languages: AppLanguageRepository? = null,
    private val store: MainSessionStore? = null
) : ViewModel() {
    private val accountId = session.currentUser.value?.id
    private val state = MutableStateFlow(buildInitialState())
    val uiState = state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), state.value)
    private val effectChannel = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    val account = ProfileAccountController(
        accountRepository,
        ProfileRole.CUSTOMER,
        viewModelScope,
        languages,
        accountId,
        store?.appPreferencesFlow
    )

    private var reputationJob: Job? = null
    private var loadMoreReviewsJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val districts = repository.getDistricts()
                state.update { current ->
                    val combined =
                        (districts + listOfNotNull(current.original?.serviceArea)).distinctBy { it.id }
                    current.copy(districts = combined)
                }
            } catch (_: Exception) {
            }
        }
        load()
        loadReputation()
    }

    private fun buildInitialState(): CustomerProfileUiState {
        val user = session.currentUser.value ?: return CustomerProfileUiState()
        val prefs = store?.appPreferencesFlow?.value
        val profile = CustomerProfile(
            accountId = user.id,
            fullName = user.fullName,
            email = user.email,
            phone = user.phone,
            emailVerified = user.contactVerification.emailVerified,
            phoneVerified = user.contactVerification.phoneVerified,
            serviceArea = prefs?.customerServiceArea,
            preferredLanguage = prefs?.preferredLanguage?.code ?: "en",
            profilePhotoUrl = user.profilePhotoUrl,
            profilePhotoBytes = user.profilePhotoBytes
        )
        return CustomerProfileUiState(
            original = profile,
            draft = profile.draft(),
            isLoading = false
        )
    }

    fun onEvent(event: CustomerProfileUiEvent) {
        when (event) {
            is CustomerProfileUiEvent.DraftChanged -> if (!state.value.isLoading && !state.value.isSaving) {
                println(">>> [PROFILE] Draft changed: name='${event.draft.fullName}', location='${event.draft.location}', serviceAreaId='${event.draft.serviceAreaId}'")
                val original = state.value.original ?: return
                state.update {
                    it.copy(
                        draft = event.draft.copy(
                            email = original.email.orEmpty(),
                            phone = original.phone.orEmpty()
                        ), error = null, fieldErrors = emptyMap()
                    )
                }
            }

            CustomerProfileUiEvent.Save -> {
                println(">>> [PROFILE] Save event received. hasUnsavedChanges=${state.value.hasUnsavedChanges}, isSaving=${state.value.isSaving}")
                save()
            }

            CustomerProfileUiEvent.Retry -> if (!state.value.isSaving && !state.value.hasUnsavedChanges) load()
            CustomerProfileUiEvent.Refresh -> refresh()
            CustomerProfileUiEvent.Discard -> state.value.original?.let { original ->
                state.update {
                    it.copy(
                        draft = original.draft(),
                        fieldErrors = emptyMap(),
                        error = null
                    )
                }
            }

            CustomerProfileUiEvent.RetryReputation -> loadReputation()
            CustomerProfileUiEvent.LoadMoreReviews -> loadMoreReviews()
        }
    }

    private var loading = false
    private fun refresh() {
        if (loading || state.value.isSaving || account.currentState.isBusy) return
        account.onEvent(ProfileAccountUiEvent.Retry)
        load(isPullRefresh = true)
        loadReputation()
    }

    private fun load(isPullRefresh: Boolean = false) {
        if (loading) return
        loading = true
        state.update {
            it.copy(
                isLoading = it.original == null,
                isRefreshing = isPullRefresh,
                isLoadingDetails = true,
                error = if (it.original == null) null else it.error
            )
        }
        viewModelScope.launch {
            try {
                val profile = repository.getProfile()
                val districts =
                    (repository.getDistricts() + listOfNotNull(profile.serviceArea)).distinctBy { it.id }
                check(session.currentUser.value?.id == accountId)
                state.update { current ->
                    val newDraft = if (current.hasUnsavedChanges) current.draft else profile.draft()
                    current.copy(
                        original = profile,
                        draft = newDraft,
                        districts = districts,
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingDetails = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update {
                    if (it.original == null) it.copy(isLoading = false, isRefreshing = false, isLoadingDetails = false, error = e.profileError())
                    else it.copy(isRefreshing = false, isLoadingDetails = false)
                }
            } finally {
                loading = false
                if (isPullRefresh) state.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private fun save() {
        val current = state.value
        val original = current.original ?: return
        if (current.isLoading || current.isSaving || !current.hasUnsavedChanges) return
        val errors = buildMap {
            if (current.draft.fullName.trim().length !in 2..160) put(
                "fullName",
                ProfileError.INVALID_NAME
            )
            if (current.draft.serviceAreaId == null || current.districts.none { it.id == current.draft.serviceAreaId }) put(
                "location",
                ProfileError.INVALID_AREA
            )
            if (original.email.isNullOrBlank() || original.preferredLanguage.isNullOrBlank()) put(
                "email",
                ProfileError.INVALID_CONTACT
            )
        }
        state.update { it.copy(fieldErrors = errors) }
        if (errors.isNotEmpty()) return
        state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                check(session.currentUser.value?.id == accountId)
                val name =
                    if (current.draft.fullName == original.fullName) current.draft.fullName else current.draft.fullName.trim()
                val saved = repository.saveProfile(
                    CustomerProfileUpdate(
                        name,
                        requireNotNull(original.email),
                        original.phone,
                        requireNotNull(original.preferredLanguage),
                        requireNotNull(current.draft.serviceAreaId),
                        dateOfBirth = original.dateOfBirth,
                        gender = original.gender
                    )
                )
                check(session.currentUser.value?.id == accountId)
                val finalProfile = if (saved.profilePhotoBytes == null) {
                    saved.copy(profilePhotoBytes = original.profilePhotoBytes)
                } else saved
                state.update {
                    it.copy(
                        original = finalProfile,
                        draft = finalProfile.draft(),
                        isSaving = false,
                        fieldErrors = emptyMap()
                    )
                }
                effectChannel.send(ProfileEffect.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(isSaving = false, error = e.profileError(saving = true)) }
            }
        }
    }

    private fun loadReputation() {
        val id = accountId ?: return
        reputationJob?.cancel()
        loadMoreReviewsJob?.cancel()
        state.update { it.copy(reputation = it.reputation.copy(isLoading = true, failed = false)) }
        reputationJob = viewModelScope.launch {
            val (bookingsResult, reviewsResult) = coroutineScope {
                val bookingsDeferred = async { repository.getCompletedBookingsCount() }
                val reviewsDeferred = async { repository.getReceivedReviewsPage(id, page = 0, size = REVIEWS_PAGE_SIZE) }
                bookingsDeferred.await() to reviewsDeferred.await()
            }
            ensureActive()
            if (session.currentUser.value?.id != id) return@launch

            val completedBookings = bookingsResult.getOrNull()
            val reviewsPage = reviewsResult.getOrNull()
            val reviews = reviewsPage?.items.orEmpty()
            val failed = reviewsPage == null

            val reviewCount = maxOf(
                reviewsPage?.totalItems?.coerceIn(0L, Int.MAX_VALUE.toLong())?.toInt() ?: 0,
                reviews.size
            )
            val averageRating = if (reviews.isNotEmpty()) {
                reviews.map { it.rating }.average().toFloat()
            } else {
                null
            }

            state.update { current ->
                current.copy(
                    reputation = ProviderReputationUiState(
                        averageRating = averageRating ?: current.reputation.averageRating,
                        reviewCount = if (reviewsPage != null) reviewCount else current.reputation.reviewCount,
                        completedBookings = completedBookings ?: current.reputation.completedBookings,
                        reviews = if (reviewsPage != null) reviews else current.reputation.reviews,
                        ratingCounts = if (reviewsPage != null) computeRatingCounts(reviews) else current.reputation.ratingCounts,
                        isLoading = false,
                        isLoadingMoreReviews = false,
                        hasMoreReviews = reviewsPage?.hasNext == true,
                        currentPage = reviewsPage?.page ?: 0,
                        failed = failed
                    )
                )
            }
        }
    }

    private fun loadMoreReviews() {
        val id = accountId ?: return
        val rep = state.value.reputation
        if (rep.isLoading || rep.isLoadingMoreReviews || !rep.hasMoreReviews) return
        val nextPage = rep.currentPage + 1
        loadMoreReviewsJob?.cancel()
        state.update { it.copy(reputation = it.reputation.copy(isLoadingMoreReviews = true)) }
        loadMoreReviewsJob = viewModelScope.launch {
            val result = repository.getReceivedReviewsPage(id, page = nextPage, size = REVIEWS_PAGE_SIZE)
            ensureActive()
            if (session.currentUser.value?.id != id) return@launch
            val page = result.getOrNull()
            state.update { current ->
                if (page == null) {
                    current.copy(reputation = current.reputation.copy(isLoadingMoreReviews = false))
                } else {
                    val merged = (current.reputation.reviews + page.items).distinctBy { it.id }
                    val updatedCount = maxOf(
                        current.reputation.reviewCount,
                        page.totalItems.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                        merged.size
                    )
                    val updatedAverage = if (merged.isNotEmpty()) {
                        merged.map { it.rating }.average().toFloat()
                    } else {
                        current.reputation.averageRating
                    }
                    current.copy(
                        reputation = current.reputation.copy(
                            averageRating = updatedAverage,
                            reviews = merged,
                            reviewCount = updatedCount,
                            ratingCounts = computeRatingCounts(merged),
                            isLoadingMoreReviews = false,
                            hasMoreReviews = page.hasNext,
                            currentPage = page.page
                        )
                    )
                }
            }
        }
    }

    private fun computeRatingCounts(reviews: List<ProviderReview>): Map<Int, Int> {
        if (reviews.isEmpty()) return emptyMap()
        return (1..5).associateWith { star -> reviews.count { it.rating.roundToInt() == star } }
    }

    private companion object {
        const val REVIEWS_PAGE_SIZE = 20
    }
}
