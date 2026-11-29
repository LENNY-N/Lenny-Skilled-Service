package org.lenny.project.customers.domain

import org.lenny.project.home.ProviderReview

data class CustomerProfileTarget(val requestId: String, val invitationId: String? = null)

data class CustomerProfile(
    val id: String,
    val fullName: String,
    val generalArea: String,
    val districtName: String? = null,
    val districtNameAm: String? = null,
    val city: String? = null,
    val hasPhoto: Boolean = false,
    val profilePhotoUrl: String? = null,
    val averageRating: Double? = null,
    val reviewCount: Long = 0,
    val reviews: List<ProviderReview> = emptyList(),
    val ratingCounts: Map<Int, Int> = emptyMap()
)

interface ProviderCustomersRepository {
    suspend fun getProfile(target: CustomerProfileTarget): CustomerProfile
    suspend fun getPhoto(target: CustomerProfileTarget): ByteArray
    suspend fun getReviews(customerId: String, page: Int = 0, size: Int = 20): Result<List<ProviderReview>>
}
