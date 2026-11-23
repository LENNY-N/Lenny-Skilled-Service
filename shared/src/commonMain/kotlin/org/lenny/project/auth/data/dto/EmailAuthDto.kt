package org.lenny.project.auth.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class VerifyEmailRequest(
    val email: String? = null,
    val code: String? = null,
    val token: String? = null
)

@Serializable
data class ResendEmailVerificationRequest(
    val email: String
)

@Serializable
data class ContactVerificationResponse(
    val emailVerified: Boolean,
    val phoneVerified: Boolean
)
