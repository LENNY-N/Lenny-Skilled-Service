package org.lenny.project.setup.presentation.providerprofile.components

import org.lenny.project.setup.presentation.SetupIssue

import io.github.vinceglb.filekit.PlatformFile
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.setup.components.Gender
import org.lenny.project.setup.domain.model.*

enum class ProviderSetupError {
    INVALID_PORTFOLIO_ENTRY, PORTFOLIO_LIMIT, PORTFOLIO_SAVE_UNCONFIRMED,
    LOAD_FAILED, OPTIONS_FAILED, REQUIRED_FIELDS, INVALID_CONTACT, INVALID_EXPERIENCE,
    INVALID_AVAILABILITY, SUMMARY_TOO_LONG, SAVE_FAILED, SESSION_EXPIRED,
    INVALID_DOCUMENT, TOO_MANY_DOCUMENTS, DOCUMENT_READ_FAILED, ID_REQUIRED, UNSAVED_ATTACHMENT,
    PROFILE_REQUIRED, INVALID_RESPONSE, INVALID_PHOTO, PHOTO_REQUIRED, PHOTO_READ_FAILED, INVALID_COVERAGE
}

data class ProviderProfileState(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val emailProvidedByAuth: Boolean = false,
    val phoneProvidedByAuth: Boolean = false,
    val language: String = "en",
    val dateOfBirth: String = "",
    val gender: Gender? = null,
    val serviceArea: ServiceArea? = null,
    val districtOptions: List<ServiceArea> = emptyList(),
    val categoryOptions: List<ProviderSetupCategory> = emptyList(),
    val selectedCategoryIds: Set<String> = emptySet(),
    val primaryCategoryId: String? = null,
    val coverageAreaIds: Set<String> = emptySet(),
    val coversAllAreas: Boolean = false,
    val experienceRange: ProviderExperienceRange? = null,
    val photo: PlatformFile? = null,
    val photoError: ProviderSetupError? = null,
    val hasUploadedPhoto: Boolean = false,
    val savedPhoto: Any? = null,
    val phoneError: String? = null,
    val emailError: String? = null,
    val skills: List<String> = emptyList(),
    val experienceYears: String = "",
    val pricingSummary: String = "",
    val bio: String = "",
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val isSaving: Boolean = false,
    val optionsLoading: Boolean = false,
    val optionsFailed: Boolean = false,
    val issues: List<SetupIssue> = emptyList(),
    val error: ProviderSetupError? = null
)

data class ProviderTimeWindow(val start: String = "08:00", val end: String = "17:00")
data class ProviderDaySchedule(
    val day: ProviderWeekday,
    val enabled: Boolean = false,
    val ranges: List<ProviderTimeWindow> = listOf(ProviderTimeWindow())
)

data class ProviderAvailabilityState(
    val available: Boolean = false,
    val days: List<ProviderDaySchedule> = ProviderWeekday.entries.map { ProviderDaySchedule(it) },
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val isSaving: Boolean = false,
    val issues: List<SetupIssue> = emptyList(),
    val error: ProviderSetupError? = null
)

data class ProviderExperienceState(
    val draft: ProviderExperienceDraft = ProviderExperienceDraft(),
    val qualificationTitle: String = "",
    val qualificationIssuer: String = "",
    val qualificationYear: String = "",
    val workTitle: String = "",
    val workDescription: String = "",
    val workImageUrl: String = "",
    val showQualificationForm: Boolean = false,
    val editingQualificationIndex: Int? = null,
    val showWorkForm: Boolean = false,
    val editingWorkIndex: Int? = null,
    val attachmentEditor: ProviderAttachmentEditor? = null,
    val isSaving: Boolean = false,
    val issues: List<SetupIssue> = emptyList(),
    val error: ProviderSetupError? = null
)

enum class ProviderDocumentKind { IDENTITY, CV, QUALIFICATION, WORK_PHOTO }

data class ProviderAttachmentEditor(
    val id: Int,
    val kind: ProviderDocumentKind,
    val entryIndex: Int?,
    val files: List<ProviderSelectedDocument>,
    val issues: List<SetupIssue> = emptyList(),
    val error: ProviderSetupError? = null
)

data class ProviderFileRequest(
    val kind: ProviderDocumentKind,
    val replaceIndex: Int? = null,
    val editorId: Int? = null
)

data class ProviderSelectedDocument(
    val kind: ProviderDocumentKind,
    val file: PlatformFile,
    val name: String,
    val sizeBytes: Long,
    val entryIndex: Int? = null,
    val localFileId: String? = null
)

data class ProviderVerificationState(
    val documentType: String = "Government ID",
    val identity: ProviderSelectedDocument? = null,
    val supportingDocuments: List<ProviderSelectedDocument> = emptyList(),
    val isSubmitting: Boolean = false,
    val isStaging: Boolean = false,
    val isPreparingKyc: Boolean = false,
    val showKycFlow: Boolean = false,
    val preparedEvidence: List<ProviderEvidence> = emptyList(),
    val issues: List<SetupIssue> = emptyList(),
    val error: ProviderSetupError? = null
)

data class ProviderSetupUiState(
    val profile: ProviderProfileState = ProviderProfileState(),
    val availability: ProviderAvailabilityState = ProviderAvailabilityState(),
    val experience: ProviderExperienceState = ProviderExperienceState(),
    val verification: ProviderVerificationState = ProviderVerificationState(),
    val currentStep: ProviderSetupStep = ProviderSetupStep.PROFILE,
    val isInitializing: Boolean = true,
    val initializationFailed: Boolean = false,
    val navigation: ProviderSetupNavigation? = null,
    val fileRequest: ProviderFileRequest? = null
) {
    val isBusy: Boolean get() = isInitializing || profile.isSaving || availability.isSaving ||
        experience.isSaving || verification.isSubmitting || verification.isStaging || verification.isPreparingKyc
}

sealed interface ProviderSetupNavigation {
    data class Step(val step: ProviderSetupStep) : ProviderSetupNavigation
    data object Exit : ProviderSetupNavigation
    data object Finished : ProviderSetupNavigation
}

sealed interface ProviderSetupUiEvent {
    data object RetryLoad : ProviderSetupUiEvent
    data object RetryOptions : ProviderSetupUiEvent
    data class PhotoChanged(val file: PlatformFile?) : ProviderSetupUiEvent
    data object PhotoSelectionFailed : ProviderSetupUiEvent
    data class PrimaryCategoryChanged(val id: String) : ProviderSetupUiEvent
    data class CoverageChanged(val ids: Set<String>) : ProviderSetupUiEvent
    data class AllCoverageChanged(val selected: Boolean) : ProviderSetupUiEvent
    data class ExperienceRangeChanged(val range: ProviderExperienceRange) : ProviderSetupUiEvent
    data class NameChanged(val value: String) : ProviderSetupUiEvent
    data class EmailChanged(val value: String) : ProviderSetupUiEvent
    data class PhoneChanged(val value: String) : ProviderSetupUiEvent
    data class LanguageChanged(val value: String) : ProviderSetupUiEvent
    data class DateOfBirthChanged(val value: String) : ProviderSetupUiEvent
    data class GenderChanged(val value: Gender) : ProviderSetupUiEvent
    data class DistrictChanged(val value: ServiceArea) : ProviderSetupUiEvent
    data class CategoryChanged(val id: String) : ProviderSetupUiEvent
    data class SkillsChanged(val value: List<String>) : ProviderSetupUiEvent
    data class ExperienceYearsChanged(val value: String) : ProviderSetupUiEvent
    data class PricingChanged(val value: String) : ProviderSetupUiEvent
    data class BioChanged(val value: String) : ProviderSetupUiEvent
    data object ProfileContinueClicked : ProviderSetupUiEvent
    data class AvailableChanged(val value: Boolean) : ProviderSetupUiEvent
    data class DayChanged(val day: ProviderWeekday, val enabled: Boolean) : ProviderSetupUiEvent
    data class TimeChanged(val day: ProviderWeekday, val index: Int, val start: String, val end: String) : ProviderSetupUiEvent
    data class AddTimeRange(val day: ProviderWeekday) : ProviderSetupUiEvent
    data class RemoveTimeRange(val day: ProviderWeekday, val index: Int) : ProviderSetupUiEvent
    data object AvailabilityContinueClicked : ProviderSetupUiEvent
    data class SummaryChanged(val value: String) : ProviderSetupUiEvent
    data class ShowQualificationForm(val show: Boolean) : ProviderSetupUiEvent
    data class ShowWorkForm(val show: Boolean) : ProviderSetupUiEvent
    data class QualificationTitleChanged(val value: String) : ProviderSetupUiEvent
    data class QualificationIssuerChanged(val value: String) : ProviderSetupUiEvent
    data class QualificationYearChanged(val value: String) : ProviderSetupUiEvent
    data class WorkTitleChanged(val value: String) : ProviderSetupUiEvent
    data class WorkImageUrlChanged(val value: String) : ProviderSetupUiEvent
    data class WorkDescriptionChanged(val value: String) : ProviderSetupUiEvent
    data class EditQualification(val index: Int) : ProviderSetupUiEvent
    data class EditWork(val index: Int) : ProviderSetupUiEvent
    data object AddQualification : ProviderSetupUiEvent
    data object AddWork : ProviderSetupUiEvent
    data class RemoveQualification(val index: Int) : ProviderSetupUiEvent
    data class RemoveWork(val index: Int) : ProviderSetupUiEvent
    data object ExperienceContinueClicked : ProviderSetupUiEvent
    data class DocumentTypeChanged(val value: String) : ProviderSetupUiEvent
    data class PickDocument(val kind: ProviderDocumentKind, val replaceIndex: Int? = null) : ProviderSetupUiEvent
    data object PickExperienceAttachment : ProviderSetupUiEvent
    data class RemoveExperienceAttachment(val index: Int) : ProviderSetupUiEvent
    data class DocumentSelected(
        val kind: ProviderDocumentKind,
        val file: PlatformFile,
        val replaceIndex: Int? = null,
        val editorId: Int? = null
    ) : ProviderSetupUiEvent
    data class DocumentPickerFailed(val kind: ProviderDocumentKind, val editorId: Int? = null) : ProviderSetupUiEvent
    data class RemoveDocument(val index: Int? = null) : ProviderSetupUiEvent
    data object VerificationSubmitClicked : ProviderSetupUiEvent
    data object StartKycClicked : ProviderSetupUiEvent
    data object DismissKycFlow : ProviderSetupUiEvent
    data object KycVerificationCompleted : ProviderSetupUiEvent
    data class KycVerificationCompletedWithStatus(val submittedInSession: Boolean) : ProviderSetupUiEvent
    data class BackClicked(val from: ProviderSetupStep) : ProviderSetupUiEvent
}
