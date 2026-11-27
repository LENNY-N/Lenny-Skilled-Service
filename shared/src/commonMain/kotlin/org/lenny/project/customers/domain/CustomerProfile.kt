package org.lenny.project.customers.domain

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
    val reviewCount: Long = 0
)

interface ProviderCustomersRepository {
    suspend fun getProfile(target: CustomerProfileTarget): CustomerProfile
    suspend fun getPhoto(target: CustomerProfileTarget): ByteArray
}
