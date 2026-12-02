package org.lenny.project.auth.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class ForgotPasswordRequest(val email: String)

@Serializable
internal data class ResetPasswordRequest(val email: String, val code: String, val newPassword: String)
