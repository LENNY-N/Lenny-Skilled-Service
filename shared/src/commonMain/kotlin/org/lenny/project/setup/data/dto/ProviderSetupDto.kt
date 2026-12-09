package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable
import org.lenny.project.setup.domain.model.ProviderWeekday
import org.lenny.project.setup.domain.model.ProviderPreviousWork
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile
import org.lenny.project.setup.domain.model.ProviderQualification

// Identity fields are the agreed frontend contract for the pending backend update.
@Serializable
internal data class ProviderProfileRequest(
    val fullName: String,
    val email: String?,
    val phone: String?,
    val experienceYears: Int,
    val skills: List<String>,
    val serviceArea: String,
    val pricingSummary: String,
    val professionalDescription: String,
    val portfolioSummary: String? = null,
    val qualifications: List<ProviderQualificationDto>? = null,
    val previousWork: List<ProviderWorkSampleDto>? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null
)

@Serializable
internal data class ProviderProfileResponse(
    val accountId: String,
    val fullName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val experienceYears: Int,
    val skills: List<String>,
    val serviceArea: String,
    val pricingSummary: String,
    val professionalDescription: String,
    val portfolioSummary: String? = null,
    val profilePhotoUrl: ProfileImageData? = null,
    val profilePhoto: ProfileImageData? = null,
    val profilePhotoBytes: ProfileImageData? = null,
    val profileImage: ProfileImageData? = null,
    val profilePicture: ProfileImageData? = null,
    val photo: ProfileImageData? = null,
    val image: ProfileImageData? = null,
    val avatar: ProfileImageData? = null,
    val picture: ProfileImageData? = null,
    @kotlinx.serialization.SerialName("profile_photo_url") val profilePhotoUrlSnake: ProfileImageData? = null,
    @kotlinx.serialization.SerialName("profile_photo") val profilePhotoSnake: ProfileImageData? = null,
    @kotlinx.serialization.SerialName("profile_photo_bytes") val profilePhotoBytesSnake: ProfileImageData? = null,
    @kotlinx.serialization.SerialName("profile_image") val profileImageSnake: ProfileImageData? = null,
    @kotlinx.serialization.SerialName("profile_picture") val profilePictureSnake: ProfileImageData? = null,
    @kotlinx.serialization.SerialName("avatar_url") val avatarUrlSnake: ProfileImageData? = null,
    val profilePhotoAvailable: Boolean? = null,
    val qualifications: List<ProviderQualificationDto>? = null,
    val previousWork: List<ProviderWorkSampleDto>? = null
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

@Serializable
internal data class ProviderQualificationDto(
    val title: String,
    val issuer: String? = null,
    val awardedYear: Int? = null
) {
    fun toDomain() = ProviderQualification(title, issuer.orEmpty(), awardedYear)
}

@Serializable
internal data class ProviderWorkSampleDto(
    val title: String,
    val description: String,
    val imageUrl: String? = null
) {
    fun toDomain() = ProviderPreviousWork(title, description, imageUrl)
}

internal fun ProviderProfessionalProfile.toProfileRequest() = ProviderProfileRequest(
    fullName = fullName,
    email = email,
    phone = phone,
    experienceYears = experienceYears,
    skills = skills,
    serviceArea = serviceArea,
    pricingSummary = pricingSummary,
    professionalDescription = professionalDescription,
    portfolioSummary = portfolioSummary,
    qualifications = qualifications?.map {
        ProviderQualificationDto(it.title, it.issuer.ifBlank { null }, it.awardedYear)
    },
    previousWork = previousWork?.map {
        ProviderWorkSampleDto(it.title, it.description, it.imageUrl)
    },
    dateOfBirth = dateOfBirth,
    gender = gender
)

@Serializable
internal data class ProviderCategoriesRequest(val categoryIds: List<String>)

@Serializable
internal data class ProviderAvailabilityDto(val available: Boolean, val ranges: List<ProviderRangeDto>)

@Serializable
internal data class ProviderRangeDto(val dayOfWeek: ProviderWeekday, val startTime: String, val endTime: String)
