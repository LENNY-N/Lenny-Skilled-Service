package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CustomerProfileResponse(
    val accountId: String,
    val fullName: String? = null,
    val email: String? = null,
    val emailVerified: Boolean = false,
    val phone: String? = null,
    val phoneVerified: Boolean = false,
    val serviceAreaId: String? = null,
    val serviceAreaName: String? = null,
    val preferredLanguage: String? = null,
    val profilePhotoUrl: String? = null,
    val setupComplete: Boolean,
    val createdAt: String,
    val updatedAt: String
)