package org.lenny.project.profile.presentation

import io.github.vinceglb.filekit.PlatformFile
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.home.ProviderReview
import org.lenny.project.profile.domain.ProfileRequestException
import org.lenny.project.profile.domain.ProfileSaveUnconfirmedException
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile

enum class ProfileError { LOAD_FAILED, SAVE_FAILED, SAVE_TIMEOUT, MISSING_PROFILE, INVALID_NAME, INVALID_AREA, INVALID_BIO, INVALID_YEARS, INVALID_PRICING, INVALID_SKILLS, INVALID_CONTACT, INVALID_SCHEDULE, INVALID_DOCUMENT, VERIFICATION_DOCUMENTS_LOCKED, UNAVAILABLE, DELETE_FAILED }

internal fun Throwable.profileError(saving: Boolean = false, missingProfile: Boolean = true) = when {
    this is ProfileSaveUnconfirmedException -> ProfileError.SAVE_TIMEOUT
    this is ProfileRequestException && status == 404 && missingProfile -> ProfileError.MISSING_PROFILE
    this is ProfileRequestException && status in setOf(404, 405, 501, 503) -> ProfileError.UNAVAILABLE
    saving -> ProfileError.SAVE_FAILED
    else -> ProfileError.LOAD_FAILED
}

sealed interface ProfileEffect { data object Saved : ProfileEffect }

data class CustomerProfileUiState(
    val original: CustomerProfile? = null,
    val draft: CustomerProfileDraft = CustomerProfileDraft(),
    val districts: List<ServiceArea> = emptyList(),
    val reputation: ProviderReputationUiState = ProviderReputationUiState(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingDetails: Boolean = false,
    val isSaving: Boolean = false,
    val error: ProfileError? = null,
    val fieldErrors: Map<String, ProfileError> = emptyMap()
) {
    val hasUnsavedChanges: Boolean get() = original?.let { draft != it.draft() } ?: false
}

sealed interface CustomerProfileUiEvent {
    data class DraftChanged(val draft: CustomerProfileDraft) : CustomerProfileUiEvent
    data object Save : CustomerProfileUiEvent
    data object Retry : CustomerProfileUiEvent
    data object Refresh : CustomerProfileUiEvent
    data object Discard : CustomerProfileUiEvent
    data object RetryReputation : CustomerProfileUiEvent
    data object LoadMoreReviews : CustomerProfileUiEvent
}

internal fun CustomerProfile.draft() = CustomerProfileDraft(fullName.orEmpty(), phone.orEmpty(), email.orEmpty(), serviceArea?.name.orEmpty(), serviceArea?.id)

data class ProviderReputationUiState(
    val averageRating: Float? = null,
    val reviewCount: Int = 0,
    val completedBookings: Int? = null,
    val reviews: List<ProviderReview> = emptyList(),
    val ratingCounts: Map<Int, Int> = emptyMap(),
    val isLoading: Boolean = false,
    val isLoadingMoreReviews: Boolean = false,
    val hasMoreReviews: Boolean = false,
    val currentPage: Int = 0,
    val failed: Boolean = false
)

data class ProviderProfileUiState(
    val original: ProviderProfessionalProfile? = null,
    val draft: ProviderProfileDraft = ProviderProfileDraft(),
    val districts: List<ServiceArea> = emptyList(),
    val profilePhotoUrl: String? = null,
    val profilePhotoBytes: ByteArray? = null,
    val reputation: ProviderReputationUiState = ProviderReputationUiState(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingDetails: Boolean = false,
    val isSaving: Boolean = false,
    val isUploadingWork: Boolean = false,
    val error: ProfileError? = null,
    val workUploadError: ProfileError? = null,
    val fieldErrors: Map<String, ProfileError> = emptyMap()
) {
    val hasUnsavedChanges: Boolean get() = original?.let { draft != it.draft() } ?: false

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as ProviderProfileUiState
        if (original != other.original) return false
        if (draft != other.draft) return false
        if (districts != other.districts) return false
        if (profilePhotoUrl != other.profilePhotoUrl) return false
        if (profilePhotoBytes != null) {
            if (other.profilePhotoBytes == null) return false
            if (!profilePhotoBytes.contentEquals(other.profilePhotoBytes)) return false
        } else if (other.profilePhotoBytes != null) return false
        if (reputation != other.reputation) return false
        if (isLoading != other.isLoading) return false
        if (isRefreshing != other.isRefreshing) return false
        if (isLoadingDetails != other.isLoadingDetails) return false
        if (isSaving != other.isSaving) return false
        if (isUploadingWork != other.isUploadingWork) return false
        if (error != other.error) return false
        if (workUploadError != other.workUploadError) return false
        if (fieldErrors != other.fieldErrors) return false
        return true
    }

    override fun hashCode(): Int {
        var result = original?.hashCode() ?: 0
        result = 31 * result + draft.hashCode()
        result = 31 * result + districts.hashCode()
        result = 31 * result + (profilePhotoUrl?.hashCode() ?: 0)
        result = 31 * result + (profilePhotoBytes?.contentHashCode() ?: 0)
        result = 31 * result + reputation.hashCode()
        result = 31 * result + isLoading.hashCode()
        result = 31 * result + isRefreshing.hashCode()
        result = 31 * result + isLoadingDetails.hashCode()
        result = 31 * result + isSaving.hashCode()
        result = 31 * result + isUploadingWork.hashCode()
        result = 31 * result + (error?.hashCode() ?: 0)
        result = 31 * result + (workUploadError?.hashCode() ?: 0)
        result = 31 * result + fieldErrors.hashCode()
        return result
    }
}

sealed interface ProviderProfileUiEvent {
    data class DraftChanged(val draft: ProviderProfileDraft) : ProviderProfileUiEvent
    data object Save : ProviderProfileUiEvent
    data object Retry : ProviderProfileUiEvent
    data object Refresh : ProviderProfileUiEvent
    data object Discard : ProviderProfileUiEvent
    data object RetryReputation : ProviderProfileUiEvent
    data object LoadMoreReviews : ProviderProfileUiEvent
    data class UploadPreviousWork(val title: String, val description: String, val file: PlatformFile) : ProviderProfileUiEvent
}

internal fun ProviderProfessionalProfile.draft() = ProviderProfileDraft(fullName, phone.orEmpty(), email.orEmpty(), serviceArea,
    skills = skills.joinToString(", "), yearsExperience = experienceYears.toString(), pricingSummary = pricingSummary, bio = professionalDescription)
