package org.lenny.project.profile.presentation

import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.profile.domain.ProfileRequestException
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile

enum class ProfileError { LOAD_FAILED, SAVE_FAILED, MISSING_PROFILE, INVALID_NAME, INVALID_AREA, INVALID_BIO, INVALID_YEARS, INVALID_SKILLS, INVALID_CONTACT, INVALID_SCHEDULE, INVALID_DOCUMENT, UNAVAILABLE }

internal fun Throwable.profileError(saving: Boolean = false, missingProfile: Boolean = true) = when {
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
    val isLoading: Boolean = true,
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
    data object Discard : CustomerProfileUiEvent
}

internal fun CustomerProfile.draft() = CustomerProfileDraft(fullName.orEmpty(), phone.orEmpty(), email.orEmpty(), serviceArea?.name.orEmpty(), serviceArea?.id)

data class ProviderProfileUiState(
    val original: ProviderProfessionalProfile? = null,
    val draft: ProviderProfileDraft = ProviderProfileDraft(),
    val profilePhotoUrl: String? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val error: ProfileError? = null,
    val fieldErrors: Map<String, ProfileError> = emptyMap()
) {
    val hasUnsavedChanges: Boolean get() = original?.let { draft != it.draft() } ?: false
}

sealed interface ProviderProfileUiEvent {
    data class DraftChanged(val draft: ProviderProfileDraft) : ProviderProfileUiEvent
    data object Save : ProviderProfileUiEvent
    data object Retry : ProviderProfileUiEvent
    data object Discard : ProviderProfileUiEvent
}

internal fun ProviderProfessionalProfile.draft() = ProviderProfileDraft(fullName, phone.orEmpty(), email, serviceArea,
    skills = skills.joinToString(", "), yearsExperience = experienceYears.toString(), bio = professionalDescription)
