package org.lenny.project.providers.data.dto

import kotlinx.serialization.Serializable
import org.lenny.project.home.data.dto.CategoryResponse

@Serializable
internal data class PublicAvailabilityRangeResponse(
    val dayOfWeek: String,
    val startTime: String,
    val endTime: String
)

@Serializable
internal data class PublicProviderResponse(
    val providerId: String,
    val professionalDescription: String,
    val pricingSummary: String,
    val serviceArea: String,
    val experienceYears: Int,
    val available: Boolean,
    val verificationApproved: Boolean,
    val ratingCount: Long,
    val profileUpdatedAt: String,
    val profilePhotoAvailable: Boolean,
    val averageRating: Double? = null,
    val portfolioSummary: String? = null,
    val profilePhotoUrl: String? = null,
    val skills: List<String> = emptyList(),
    val categories: List<CategoryResponse> = emptyList(),
    val availability: List<PublicAvailabilityRangeResponse> = emptyList()
)

@Serializable
internal data class PageResponsePublicProviderResponse(
    val items: List<PublicProviderResponse> = emptyList(),
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int,
    val hasNext: Boolean
)
