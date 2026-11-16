package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateCustomerProfileRequest(
    val fullName: String,
    val email: String,
    val phone: String? = null,
    val preferredLanguage: String,
    val serviceAreaId: String
)