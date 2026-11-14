package org.lenny.project.auth.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginResponse(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String,
    val user: UserDto
)
