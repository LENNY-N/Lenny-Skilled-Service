package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateCustomerProfileRequest(
    val fullName: String,
    val email: String? = null,
    val phone: String?,
    val preferredLanguage: String,
    val serviceAreaId: String,
    val dateOfBirth: String? = null,
    val gender: String? = null
)