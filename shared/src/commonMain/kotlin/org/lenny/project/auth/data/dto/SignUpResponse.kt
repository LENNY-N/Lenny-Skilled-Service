package org.lenny.project.auth.data.dto

import kotlinx.serialization.Serializable


import org.lenny.project.setup.data.dto.ProfileImageData

@Serializable
data class SignUpResponse(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String,
    val user: UserDto
)

@Serializable
data class UserDto(
    val id: String,
    val email: String? = null,
    val status: String,
    val roles: List<String>,
    val phone: String? = null,
    val fullName: String? = null,
    val profilePhotoUrl: ProfileImageData? = null,
    val profilePhoto: ProfileImageData? = null,
    val profilePhotoBytes: ProfileImageData? = null,
    val avatar: ProfileImageData? = null,
    val contactVerification: ContactVerificationDto? = null,
    val marketplaceMode: String? = null,
    val canSwitchMarketplaceMode: Boolean? = null
) {
    fun resolvePhotoBytes(): ByteArray? =
        profilePhoto?.bytes ?: profilePhotoBytes?.bytes ?: avatar?.bytes ?: profilePhotoUrl?.bytes

    fun resolvePhotoUrl(): String? =
        profilePhotoUrl?.url ?: profilePhoto?.url ?: avatar?.url
}
@Serializable
data class ContactVerificationDto(
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false
)

@Serializable
data class RegistrationProblem(
    val code: String? = null,
    val requestId: String? = null
)
