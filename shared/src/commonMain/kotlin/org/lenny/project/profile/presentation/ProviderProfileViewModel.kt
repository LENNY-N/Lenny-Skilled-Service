package org.lenny.project.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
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
import org.lenny.project.providers.domain.repository.ProviderNotFoundException
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.utils.compressImageIfNeeded
import kotlin.math.roundToInt

class ProviderProfileViewModel(
    private val repository: ProviderProfileRepository,
    accountRepository: ProfileAccountRepository,
    private val session: SessionManager,
    languages: AppLanguageRepository? = null,
    private val store: MainSessionStore? = null,
    private val providersRepository: ProvidersRepository? = null
) : ViewModel() {
    private val accountId = session.currentUser.value?.id
    private val state = MutableStateFlow(buildInitialState())
    val uiState = combine(state, session.currentUser) { profile, user ->
        val photoUrl = if (user != null && user.id == accountId) {
            profile.original?.profilePhotoUrl?.trim()?.takeIf(String::isNotBlank)
                ?: user.profilePhotoUrl?.trim()?.takeIf(String::isNotBlank)
        } else null
        val photoBytes = if (user != null && user.id == accountId) {
            profile.original?.profilePhotoBytes ?: user.profilePhotoBytes
        } else null
        profile.copy(profilePhotoUrl = photoUrl, profilePhotoBytes = photoBytes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), state.value)
    private val effectChannel = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    val account = ProfileAccountController(
        accountRepository,
        ProfileRole.PROVIDER,
        viewModelScope,
        languages,
        accountId,
        store?.appPreferencesFlow
    )

    private var reputationJob: Job? = null
    private var loadMoreReviewsJob: Job? = null

    init {
        load()
        loadReputation()
    }

//    private fun buildInitialState(): ProviderProfileUiState {
//        val user = session.currentUser.value ?: return ProviderProfileUiState()
//        val prefs = store?.appPreferencesFlow?.value
//        val profile = ProviderProfessionalProfile(
//            fullName = user.fullName.orEmpty(),
//            email = user.email.orEmpty(),
//            phone = user.phone,
//            experienceYears = 0,
//            skills = emptyList(),
//            serviceArea = prefs?.providerServiceAreaName.orEmpty(),
//            pricingSummary = "",
//            professionalDescription = "",
//            profilePhotoUrl = user.profilePhotoUrl
//        )
//        return ProviderProfileUiState(
//            original = profile,
//            draft = profile.draft(),
//            isLoading = false
//        )
//    }

    private fun buildInitialState(): ProviderProfileUiState {
        val user = session.currentUser.value
            ?: return ProviderProfileUiState()

        val prefs = store?.appPreferencesFlow?.value

        ProviderProfileLogger.section(
            stage = "01 - SESSION USER RECEIVED",
            source = "SessionManager.currentUser.value",
            destination = "ProviderProfileViewModel.buildInitialState",
            fields = mapOf(
                "userId" to "[REDACTED]",
                "fullName" to user.fullName,
                "email" to "[REDACTED]",
                "phone" to "[REDACTED]",
                "hasProfilePhoto" to
                        !user.profilePhotoUrl.isNullOrBlank()
            )
        )

        ProviderProfileLogger.section(
            stage = "02 - PREFERENCES RECEIVED",
            source = "MainSessionStore.appPreferencesFlow.value",
            destination = "ProviderProfessionalProfile.serviceArea",
            fields = mapOf(
                "preferencesAvailable" to (prefs != null),
                "providerServiceAreaName" to
                        prefs?.providerServiceAreaName
            )
        )

        val profile = ProviderProfessionalProfile(
            fullName = user.fullName.orEmpty(),
            email = user.email.orEmpty(),
            phone = user.phone,
            experienceYears = 0,
            skills = emptyList(),
            serviceArea = prefs?.providerServiceAreaName.orEmpty(),
            pricingSummary = "",
            professionalDescription = "",
            profilePhotoUrl = user.profilePhotoUrl,
            profilePhotoBytes = user.profilePhotoBytes
        )

        ProviderProfileLogger.profile(
            stage = "03 - INITIAL PROFILE CREATED",
            source = "SessionManager + MainSessionStore",
            destination = "ProviderProfileUiState.original + draft",
            profile = profile
        )

        return ProviderProfileUiState(
            original = profile,
            draft = profile.draft(),
            isLoading = false
        )
    }


    fun onEvent(event: ProviderProfileUiEvent) {
        when (event) {
            is ProviderProfileUiEvent.DraftChanged -> if (!state.value.isLoading && !state.value.isSaving) {
                println(">>> [PROVIDER PROFILE] Draft changed: name='${event.draft.fullName}', location='${event.draft.location}'")
                val original = state.value.original ?: return
                state.update {
                    it.copy(
                        draft = event.draft.copy(
                            email = original.email.orEmpty(), phone = original.phone.orEmpty(),
                            serviceCategory = "", projectsServedPerYear = ""
                        ), error = null, fieldErrors = emptyMap()
                    )
                }
            }

            ProviderProfileUiEvent.Save -> {
                println(">>> [PROVIDER PROFILE] Save event received. hasUnsavedChanges=${state.value.hasUnsavedChanges}, isSaving=${state.value.isSaving}")
                save()
            }

            ProviderProfileUiEvent.Retry -> if (!state.value.isSaving && !state.value.hasUnsavedChanges) load()
            ProviderProfileUiEvent.Refresh -> refresh()
            ProviderProfileUiEvent.Discard -> state.value.original?.let { original ->
                state.update {
                    it.copy(
                        draft = original.draft(),
                        fieldErrors = emptyMap(),
                        error = null
                    )
                }
            }

            ProviderProfileUiEvent.RetryReputation -> loadReputation()
            ProviderProfileUiEvent.LoadMoreReviews -> loadMoreReviews()

            is ProviderProfileUiEvent.UploadPreviousWork -> uploadPreviousWork(event.title, event.description, event.file)
        }
    }

    private var loading = false
    private fun refresh() {
        if (loading || state.value.isSaving || account.currentState.isBusy) return
        account.onEvent(ProfileAccountUiEvent.Retry)
        account.onEvent(ProfileAccountUiEvent.RefreshVerification)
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
                val districts = try {
                    repository.getDistricts()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
                ProviderProfileLogger.profile(
                    stage = "04 - BACKEND PROFILE LOADED",
                    source = "ProviderProfileRepository.getProfile()",
                    destination = "ProviderProfileUiState.original",
                    profile = profile
                )
                check(session.currentUser.value?.id == accountId)
                state.update { current ->
                    val newDraft = if (current.hasUnsavedChanges) current.draft else profile.draft()
                    current.copy(
                        original = profile,
                        draft = newDraft,
                        districts = districts.ifEmpty { current.districts },
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingDetails = false,
                        error = null
                    )
                }
                ProviderProfileLogger.section(
                    stage = "05 - UI DRAFT UPDATED",
                    source = "ProviderProfileUiState",
                    destination = "ProviderEditProfileScreen",
                    fields = mapOf(
                        "fullName" to state.value.draft.fullName,
                        "location" to state.value.draft.location,
                        "skills" to state.value.draft.skills,
                        "yearsExperience" to state.value.draft.yearsExperience,
                        "bioLength" to state.value.draft.bio.length,
                        "hasUnsavedChanges" to state.value.hasUnsavedChanges
                    )
                )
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
        val original = current.original
        if (original == null) {
            println(">>> [PROVIDER PROFILE SAVE ABORTED] original is null")
            return
        }
        if (current.isLoading || current.isSaving) {
            println(">>> [PROVIDER PROFILE SAVE ABORTED] busy: isLoading=${current.isLoading}, isSaving=${current.isSaving}")
            return
        }
        if (!current.hasUnsavedChanges) {
            println(">>> [PROVIDER PROFILE SAVE ABORTED] no unsaved changes (draft == original)")
            return
        }
        val skills =
            if (current.draft.skills == original.draft().skills) original.skills else current.draft.skills.split(
                ','
            ).map(String::trim).filter(String::isNotEmpty).distinct()
        val years = current.draft.yearsExperience.toIntOrNull()
        val pricingChanged = current.draft.pricingSummary != original.pricingSummary
        val pricingTrimmed = current.draft.pricingSummary.trim()
        val pricingValue = pricingTrimmed.toDoubleOrNull()
        val errors = buildMap {
            if (current.draft.fullName.trim().length !in 2..160) put(
                "fullName",
                ProfileError.INVALID_NAME
            )
            if (current.draft.location.trim().length !in 2..160) put(
                "location",
                ProfileError.INVALID_AREA
            )
            if (current.draft.bio.trim().length !in 20..4000) put("bio", ProfileError.INVALID_BIO)
            if (years == null || years !in 0..80) put("yearsExperience", ProfileError.INVALID_YEARS)
            if (pricingChanged && (pricingTrimmed.length !in 2..1000 || pricingValue == null || pricingValue <= 0.0)) {
                put("pricingSummary", ProfileError.INVALID_PRICING)
            }
            if (skills.size > 30) put("skills", ProfileError.INVALID_SKILLS)
        }
        state.update { it.copy(fieldErrors = errors) }
        if (errors.isNotEmpty()) {
            println(">>> [PROVIDER PROFILE SAVE VALIDATION FAILED] errors=$errors, draft=${current.draft}")
            return
        }
        println(">>> [PROVIDER PROFILE SAVE EXECUTING]: sending update to backend for user $accountId...")
        state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                check(session.currentUser.value?.id == accountId)
                val updatedProfile = original.copy(
                    fullName = if (current.draft.fullName == original.fullName)
                        original.fullName
                    else current.draft.fullName.trim(),

                    serviceArea = if (current.draft.location == original.serviceArea)
                        original.serviceArea
                    else current.draft.location.trim(),

                    experienceYears = requireNotNull(years),
                    skills = skills,
                    pricingSummary = if (pricingChanged) pricingTrimmed else original.pricingSummary,

                    professionalDescription =
                        if (current.draft.bio == original.professionalDescription)
                            original.professionalDescription
                        else current.draft.bio.trim()
                )

                ProviderProfileLogger.profile(
                    stage = "06 - PROFILE SAVE REQUEST",
                    source = "ProviderProfileViewModel.save()",
                    destination = "ProviderProfileRepository.saveProfile()",
                    profile = updatedProfile
                )

                val saved = repository.saveProfile(updatedProfile)

                ProviderProfileLogger.profile(
                    stage = "07 - PROFILE SAVE RESPONSE",
                    source = "ProviderProfileRepository.saveProfile()",
                    destination = "ProviderProfileUiState",
                    profile = saved
                )
                check(session.currentUser.value?.id == accountId)
                val finalSaved = if (saved.profilePhotoBytes == null) {
                    saved.copy(profilePhotoBytes = original.profilePhotoBytes)
                } else saved
                state.update {
                    it.copy(
                        original = finalSaved,
                        draft = finalSaved.draft(),
                        isSaving = false,
                        fieldErrors = emptyMap()
                    )
                }
                effectChannel.send(ProfileEffect.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println(">>> [PROVIDER PROFILE SAVE ERROR]: ${e.message}")
                state.update { it.copy(isSaving = false, error = e.profileError(saving = true)) }
            }
        }
    }

    private fun uploadPreviousWork(title: String, description: String, file: PlatformFile) {
        val current = state.value
        if (current.isUploadingWork || current.isSaving || current.isLoading) return
        state.update { it.copy(isUploadingWork = true, workUploadError = null) }
        viewModelScope.launch {
            try {
                require(file.size() > 0)
                val extension = file.name.substringAfterLast('.', "").lowercase()
                val mimeType = when (extension) {
                    "png" -> "image/png"
                    "jpg", "jpeg" -> "image/jpeg"
                    "heic", "heif" -> "image/heic"
                    "webp" -> "image/webp"
                    else -> throw IllegalArgumentException("Unsupported image format")
                }
                val rawBytes = file.readBytes()
                val compressed = compressImageIfNeeded(rawBytes, file.name, mimeType)
                require(compressed.bytes.size in 1..5 * 1024 * 1024)
                val safeTitle = title.trim().ifBlank { file.name.substringBeforeLast('.').ifBlank { "Project" } }
                val uploaded = repository.uploadPreviousWork(
                    title = safeTitle,
                    description = description.trim(),
                    bytes = compressed.bytes,
                    fileName = compressed.fileName,
                    mimeType = compressed.mimeType
                )
                state.update { s ->
                    val orig = s.original
                    val updatedOrig = orig?.copy(previousWork = orig.previousWork.orEmpty() + uploaded)
                    s.copy(original = updatedOrig, isUploadingWork = false, workUploadError = null)
                }
                effectChannel.send(ProfileEffect.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update {
                    it.copy(
                        isUploadingWork = false,
                        workUploadError = if (e is IllegalArgumentException) ProfileError.INVALID_DOCUMENT else e.profileError(saving = true, missingProfile = false)
                    )
                }
            }
        }
    }

    private fun loadReputation() {
        val id = accountId ?: return
        val repo = providersRepository ?: return
        reputationJob?.cancel()
        loadMoreReviewsJob?.cancel()
        state.update { it.copy(reputation = it.reputation.copy(isLoading = true, failed = false)) }
        reputationJob = viewModelScope.launch {
            val (providerResult, reviewsResult) = coroutineScope {
                val providerDeferred = async { repo.getProvider(id) }
                val reviewsDeferred = async { repo.getProviderReviewsPage(id, page = 0, size = REVIEWS_PAGE_SIZE) }
                providerDeferred.await() to reviewsDeferred.await()
            }
            ensureActive()
            if (session.currentUser.value?.id != id) return@launch

            val provider = providerResult.getOrNull()
            val providerNotFound = providerResult.exceptionOrNull() is ProviderNotFoundException
            val reviewsPage = reviewsResult.getOrNull()
            val reviews = reviewsPage?.items.orEmpty()
            val failed = provider == null && !providerNotFound && reviewsPage == null

            val reviewCount = maxOf(
                provider?.reviewCount ?: 0,
                reviewsPage?.totalItems?.coerceIn(0L, Int.MAX_VALUE.toLong())?.toInt() ?: 0,
                reviews.size
            )
            val averageRating = when {
                provider != null && (provider.reviewCount > 0 || provider.rating > 0f) -> provider.rating
                reviews.isNotEmpty() -> (reviews.map { it.rating }.average()).toFloat()
                else -> null
            }
            val completedBookings = provider?.completedJobs ?: if (providerNotFound) 0 else null

            state.update { current ->
                current.copy(
                    reputation = if (failed) {
                        current.reputation.copy(
                            isLoading = false,
                            isLoadingMoreReviews = false,
                            failed = true
                        )
                    } else {
                        ProviderReputationUiState(
                            averageRating = averageRating,
                            reviewCount = reviewCount,
                            completedBookings = completedBookings,
                            reviews = reviews,
                            ratingCounts = computeRatingCounts(reviews),
                            isLoading = false,
                            isLoadingMoreReviews = false,
                            hasMoreReviews = reviewsPage?.hasNext == true,
                            currentPage = reviewsPage?.page ?: 0,
                            failed = false
                        )
                    }
                )
            }
        }
    }

    private fun loadMoreReviews() {
        val id = accountId ?: return
        val repo = providersRepository ?: return
        val rep = state.value.reputation
        if (rep.isLoading || rep.isLoadingMoreReviews || !rep.hasMoreReviews) return
        val nextPage = rep.currentPage + 1
        loadMoreReviewsJob?.cancel()
        state.update { it.copy(reputation = it.reputation.copy(isLoadingMoreReviews = true)) }
        loadMoreReviewsJob = viewModelScope.launch {
            val result = repo.getProviderReviewsPage(id, page = nextPage, size = REVIEWS_PAGE_SIZE)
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
                    current.copy(
                        reputation = current.reputation.copy(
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
