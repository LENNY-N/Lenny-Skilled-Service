package org.lenny.project.customers.data

import kotlinx.serialization.Serializable

@Serializable
internal data class ProviderCustomerProfileDto(
    val customerId: String,
    val fullName: String,
    val generalArea: String,
    val profilePhotoUrl: String? = null,
    val averageRating: Double? = null,
    val reviewCount: Long = 0,
    val district: CustomerDistrictDto? = null
)

@Serializable
internal data class CustomerDistrictDto(
    val name: String,
    val nameAm: String? = null,
    val city: String? = null
)
