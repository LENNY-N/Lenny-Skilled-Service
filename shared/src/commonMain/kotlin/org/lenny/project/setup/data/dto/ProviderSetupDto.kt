package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable
import org.lenny.project.setup.domain.model.ProviderWeekday

// Identity fields are the agreed frontend contract for the pending backend update.
@Serializable
internal data class ProviderProfileRequest(
    val fullName: String,
    val email: String,
    val phone: String?,
    val experienceYears: Int,
    val skills: List<String>,
    val serviceArea: String,
    val pricingSummary: String,
    val professionalDescription: String,
    val portfolioSummary: String? = null
)

@Serializable
internal data class ProviderProfileResponse(
    val accountId: String,
    val fullName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val experienceYears: Int,
    val skills: List<String>,
    val serviceArea: String,
    val pricingSummary: String,
    val professionalDescription: String,
    val portfolioSummary: String? = null,
    val profilePhotoUrl: String? = null
)

@Serializable
internal data class ProviderCategoriesRequest(val categoryIds: List<String>)

@Serializable
internal data class ProviderAvailabilityDto(val available: Boolean, val ranges: List<ProviderRangeDto>)

@Serializable
internal data class ProviderRangeDto(val dayOfWeek: ProviderWeekday, val startTime: String, val endTime: String)
