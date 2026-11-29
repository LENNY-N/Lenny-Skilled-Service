package org.lenny.project.customers.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.lenny.project.providers.data.dto.ProviderReviewResponse

@Serializable
internal data class ProviderCustomerProfileDto(
    val customerId: String,
    val fullName: String,
    val generalArea: String,
    val profilePhotoUrl: String? = null,
    @SerialName("profile_photo_url") val profilePhotoUrlSnake: String? = null,
    val averageRating: Double? = null,
    val reviewCount: Long = 0,
    val district: CustomerDistrictDto? = null,
    val reviews: List<ProviderReviewResponse> = emptyList(),
    val ratingCounts: Map<String, Int> = emptyMap()
) {
    val resolvedPhotoUrl: String?
        get() = profilePhotoUrl?.trim()?.takeIf { it.isNotEmpty() }
            ?: profilePhotoUrlSnake?.trim()?.takeIf { it.isNotEmpty() }
}

@Serializable
internal data class CustomerDistrictDto(
    val name: String,
    val nameAm: String? = null,
    val city: String? = null
)
