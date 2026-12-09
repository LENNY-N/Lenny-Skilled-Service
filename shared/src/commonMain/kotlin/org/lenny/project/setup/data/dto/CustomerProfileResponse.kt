package org.lenny.project.setup.data.dto

import kotlinx.serialization.SerialName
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
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val profilePhotoUrl: ProfileImageData? = null,
    val profilePhoto: ProfileImageData? = null,
    val profilePhotoBytes: ProfileImageData? = null,
    val profileImage: ProfileImageData? = null,
    val profilePicture: ProfileImageData? = null,
    val photo: ProfileImageData? = null,
    val image: ProfileImageData? = null,
    val avatar: ProfileImageData? = null,
    val picture: ProfileImageData? = null,
    @SerialName("profile_photo_url") val profilePhotoUrlSnake: ProfileImageData? = null,
    @SerialName("profile_photo") val profilePhotoSnake: ProfileImageData? = null,
    @SerialName("profile_photo_bytes") val profilePhotoBytesSnake: ProfileImageData? = null,
    @SerialName("profile_image") val profileImageSnake: ProfileImageData? = null,
    @SerialName("profile_picture") val profilePictureSnake: ProfileImageData? = null,
    @SerialName("avatar_url") val avatarUrlSnake: ProfileImageData? = null,
    val setupComplete: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = ""
) {
    fun resolvePhotoBytes(): ByteArray? =
        profilePhoto?.bytes
            ?: profilePhotoBytes?.bytes
            ?: profileImage?.bytes
            ?: photo?.bytes
            ?: image?.bytes
            ?: avatar?.bytes
            ?: profilePicture?.bytes
            ?: picture?.bytes
            ?: profilePhotoSnake?.bytes
            ?: profilePhotoBytesSnake?.bytes
            ?: profileImageSnake?.bytes
            ?: profilePictureSnake?.bytes
            ?: profilePhotoUrl?.bytes
            ?: profilePhotoUrlSnake?.bytes
            ?: avatarUrlSnake?.bytes

    fun resolvePhotoUrl(): String? =
        profilePhotoUrl?.url
            ?: profilePhoto?.url
            ?: profileImage?.url
            ?: photo?.url
            ?: image?.url
            ?: avatar?.url
            ?: profilePhotoUrlSnake?.url
            ?: profilePhotoSnake?.url
            ?: profileImageSnake?.url
            ?: avatarUrlSnake?.url
}
