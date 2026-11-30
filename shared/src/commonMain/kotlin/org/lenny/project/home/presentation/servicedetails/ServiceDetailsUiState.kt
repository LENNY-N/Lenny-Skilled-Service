package org.lenny.project.home.presentation.servicedetails

import kotlinx.serialization.Serializable
import org.lenny.project.jobs.domain.model.MIN_SERVICE_DESCRIPTION_LENGTH
import org.lenny.project.home.JobDraft
import org.lenny.project.home.JobPhoto
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.jobs.domain.model.isGoogleMapsLink
import org.lenny.project.jobs.domain.model.MAX_SERVICE_ADDRESS_LENGTH

sealed interface ServiceDetailsNavigation {
    data class MatchingProviders(val draft: JobDraft) : ServiceDetailsNavigation
    data class PostJobDetails(val draft: JobDraft) : ServiceDetailsNavigation
    data object Back : ServiceDetailsNavigation
    data object ChangeArea : ServiceDetailsNavigation
}

@Serializable
enum class ServiceDetailsStep { DESCRIPTION, ISSUE_DETAILS, ADDRESS, ADDITIONAL }

data class ServiceDetailsUiState(
    val step: ServiceDetailsStep = ServiceDetailsStep.DESCRIPTION,
    val title: String = "",
    val category: String = "",
    val categoryId: String = "",
    val service: String = "",
    val availableServices: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val description: String = "",
    val preferredDate: String = "Date",
    val timeWindow: String = "8:00 AM – 11:00 AM",
    val urgency: String = "Normal",
    val budgetMin: String = "",
    val budgetMax: String = "",
    val area: String = "Bole, Addis Ababa",
    val availableDistricts: List<String> = emptyList(),
    val instructions: String = "",
    val exactLocation: String = "",
    val mapsLink: String = "",
    val mapsOpenFailed: Boolean = false,
    val photos: List<JobPhoto> = emptyList(),
    val categories: List<HomeCategory> = emptyList(),
    val isPostJob: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val categoriesLoadFailed: Boolean = false,
    val showDatePicker: Boolean = false,
    val showTimePicker: Boolean = false,
    val showAreaPicker: Boolean = false,
    val aiPrefilled: Boolean = false,
    val errorMessage: String? = null
) {
    val hasValidDescription: Boolean
        get() = title.isNotBlank() && categories.any { it.id == categoryId } &&
            description.trim().length >= MIN_SERVICE_DESCRIPTION_LENGTH

    val canSubmit: Boolean
        get() = hasValidDescription && area.isNotBlank() && hasValidLocation

    val canContinue: Boolean
        get() = when (step) {
            ServiceDetailsStep.DESCRIPTION -> hasValidDescription
            ServiceDetailsStep.ISSUE_DETAILS -> area.isNotBlank()
            ServiceDetailsStep.ADDRESS -> hasValidLocation
            ServiceDetailsStep.ADDITIONAL -> canSubmit
        }

    val hasValidLocation: Boolean
        get() = (mapsLink.isBlank() || isGoogleMapsLink(mapsLink)) &&
            exactLocation.trim().length <= MAX_SERVICE_ADDRESS_LENGTH &&
            (exactLocation.isNotBlank() || isGoogleMapsLink(mapsLink))

    fun toJobDraft(): JobDraft {
        val minVal = budgetMin.toLongOrNull()
        val maxVal = budgetMax.toLongOrNull()
        val (formattedMin, formattedMax) = if (minVal != null && maxVal != null && minVal > maxVal) {
            maxVal.toString() to minVal.toString()
        } else {
            budgetMin to budgetMax
        }
        return JobDraft(
            title = title,
            category = category,
            categoryId = categoryId,
            exactLocation = exactLocation.trim(),
            locationUrl = mapsLink.trim().takeIf(String::isNotBlank),
            service = service,
            tags = if (service.isNotBlank() && service !in tags) tags + service else tags,
            description = description,
            preferredDate = preferredDate,
            timeWindow = timeWindow,
            urgency = urgency,
            budgetMin = formattedMin,
            budgetMax = formattedMax,
            area = area,
            instructions = instructions,
            photos = photos,
            aiPrefilled = aiPrefilled
        )
    }
}

sealed interface ServiceDetailsUiEvent {
    data object ContinueClicked : ServiceDetailsUiEvent
    data object RetryCategories : ServiceDetailsUiEvent
    data class InitDraft(val draft: JobDraft, val isPostJob: Boolean) : ServiceDetailsUiEvent
    data class TitleChanged(val title: String) : ServiceDetailsUiEvent
    data class CategoryChanged(val category: String) : ServiceDetailsUiEvent
    data class ServiceChanged(val service: String) : ServiceDetailsUiEvent
    data class TagAdded(val tag: String) : ServiceDetailsUiEvent
    data class TagRemoved(val tag: String) : ServiceDetailsUiEvent
    data class DescriptionChanged(val description: String) : ServiceDetailsUiEvent
    data class DateChanged(val date: String) : ServiceDetailsUiEvent
    data class TimeWindowChanged(val timeWindow: String) : ServiceDetailsUiEvent
    data class UrgencyChanged(val urgency: String) : ServiceDetailsUiEvent
    data class BudgetMinChanged(val budgetMin: String) : ServiceDetailsUiEvent
    data class BudgetMaxChanged(val budgetMax: String) : ServiceDetailsUiEvent
    data class AreaChanged(val area: String) : ServiceDetailsUiEvent
    data class ExactLocationChanged(val address: String) : ServiceDetailsUiEvent
    data class MapsLinkChanged(val link: String) : ServiceDetailsUiEvent
    data class MapsOpenResult(val opened: Boolean) : ServiceDetailsUiEvent
    data class InstructionsChanged(val instructions: String) : ServiceDetailsUiEvent
    data class PhotoAdded(val photo: JobPhoto) : ServiceDetailsUiEvent
    data class PhotoRemoved(val photoId: Int) : ServiceDetailsUiEvent
    data class SetDatePickerVisible(val visible: Boolean) : ServiceDetailsUiEvent
    data class SetTimePickerVisible(val visible: Boolean) : ServiceDetailsUiEvent
    data class SetAreaPickerVisible(val visible: Boolean) : ServiceDetailsUiEvent
    data object ChangeAreaClicked : ServiceDetailsUiEvent
    data object FindProvidersClicked : ServiceDetailsUiEvent
    data object PostJobClicked : ServiceDetailsUiEvent
    data object BackClicked : ServiceDetailsUiEvent
}
