package org.lenny.project.providers.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.setup.data.dto.ProviderQualificationDto
import org.lenny.project.setup.data.dto.ProviderWorkSampleDto

@Serializable
internal data class PublicAvailabilityRangeResponse(
    val dayOfWeek: String,
    val startTime: String,
    val endTime: String
)

@Serializable
internal data class ProviderReliabilitySignalsResponse(
    val completedBookings: Long = 0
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
    val availability: List<PublicAvailabilityRangeResponse> = emptyList(),
    val displayName: String? = null,
    val fullName: String? = null,
    val name: String? = null,
    val gender: String? = null,
    val districtName: String? = null,
    val locationName: String? = null,
    val qualifications: List<ProviderQualificationDto>? = null,
    val previousWork: List<ProviderWorkSampleDto>? = null,
    val reliability: ProviderReliabilitySignalsResponse = ProviderReliabilitySignalsResponse()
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

@Serializable
internal data class ReviewAuthorResponse(
    val id: String? = null,
    val name: String? = null,
    val fullName: String? = null,
    @SerialName("full_name") val fullNameSnake: String? = null,
    val displayName: String? = null,
    @SerialName("display_name") val displayNameSnake: String? = null,
    val profilePhotoUrl: String? = null,
    @SerialName("profile_photo_url") val profilePhotoUrlSnake: String? = null,
    val photoUrl: String? = null,
    @SerialName("photo_url") val photoUrlSnake: String? = null,
    val avatarUrl: String? = null,
    @SerialName("avatar_url") val avatarUrlSnake: String? = null
)

@Serializable
internal data class ProviderReviewResponse(
    val id: String = "",
    val bookingId: String? = null,
    val customerId: String? = null,
    val providerId: String? = null,
    @SerialName("provider_id") val providerIdSnake: String? = null,
    val customerName: String? = null,
    @SerialName("customer_name") val customerNameSnake: String? = null,
    val customerFullName: String? = null,
    @SerialName("customer_full_name") val customerFullNameSnake: String? = null,
    val providerName: String? = null,
    @SerialName("provider_name") val providerNameSnake: String? = null,
    val providerFullName: String? = null,
    @SerialName("provider_full_name") val providerFullNameSnake: String? = null,
    val reviewerName: String? = null,
    @SerialName("reviewer_name") val reviewerNameSnake: String? = null,
    val reviewerFullName: String? = null,
    @SerialName("reviewer_full_name") val reviewerFullNameSnake: String? = null,
    val reviewerLabel: String? = null,
    @SerialName("reviewer_label") val reviewerLabelSnake: String? = null,
    val authorName: String? = null,
    @SerialName("author_name") val authorNameSnake: String? = null,
    val fullName: String? = null,
    @SerialName("full_name") val fullNameSnake: String? = null,
    val displayName: String? = null,
    @SerialName("display_name") val displayNameSnake: String? = null,
    val name: String? = null,
    val customerPhotoUrl: String? = null,
    @SerialName("customer_photo_url") val customerPhotoUrlSnake: String? = null,
    val customerProfilePhotoUrl: String? = null,
    @SerialName("customer_profile_photo_url") val customerProfilePhotoUrlSnake: String? = null,
    val providerPhotoUrl: String? = null,
    @SerialName("provider_photo_url") val providerPhotoUrlSnake: String? = null,
    val providerProfilePhotoUrl: String? = null,
    @SerialName("provider_profile_photo_url") val providerProfilePhotoUrlSnake: String? = null,
    val reviewerPhotoUrl: String? = null,
    @SerialName("reviewer_photo_url") val reviewerPhotoUrlSnake: String? = null,
    val reviewerProfilePhotoUrl: String? = null,
    @SerialName("reviewer_profile_photo_url") val reviewerProfilePhotoUrlSnake: String? = null,
    val profilePhotoUrl: String? = null,
    @SerialName("profile_photo_url") val profilePhotoUrlSnake: String? = null,
    val photoUrl: String? = null,
    @SerialName("photo_url") val photoUrlSnake: String? = null,
    val avatarUrl: String? = null,
    @SerialName("avatar_url") val avatarUrlSnake: String? = null,
    val customer: ReviewAuthorResponse? = null,
    val provider: ReviewAuthorResponse? = null,
    val reviewer: ReviewAuthorResponse? = null,
    val author: ReviewAuthorResponse? = null,
    val rating: Int = 0,
    val comment: String? = null,
    val createdAt: String? = null,
    @SerialName("created_at") val createdAtSnake: String? = null
)

@Serializable
internal data class PageResponseProviderReviewResponse(
    val items: List<ProviderReviewResponse> = emptyList(),
    val page: Int = 0,
    val size: Int = 20,
    val totalItems: Long = 0,
    val totalPages: Int = 0,
    val hasNext: Boolean = false
)
