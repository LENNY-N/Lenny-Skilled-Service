package org.lenny.project.setup.domain.model

import org.lenny.project.auth.core.preferences.ServiceArea

data class CustomerProfile(
    val accountId: String,
    val fullName: String?,
    val email: String?,
    val phone: String?,
    val emailVerified: Boolean,
    val phoneVerified: Boolean,
    val serviceArea: ServiceArea?,
    val preferredLanguage: String?,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val profilePhotoUrl: String? = null,
    val profilePhotoBytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as CustomerProfile
        if (accountId != other.accountId) return false
        if (fullName != other.fullName) return false
        if (email != other.email) return false
        if (phone != other.phone) return false
        if (emailVerified != other.emailVerified) return false
        if (phoneVerified != other.phoneVerified) return false
        if (serviceArea != other.serviceArea) return false
        if (preferredLanguage != other.preferredLanguage) return false
        if (dateOfBirth != other.dateOfBirth) return false
        if (gender != other.gender) return false
        if (profilePhotoUrl != other.profilePhotoUrl) return false
        if (profilePhotoBytes != null) {
            if (other.profilePhotoBytes == null) return false
            if (!profilePhotoBytes.contentEquals(other.profilePhotoBytes)) return false
        } else if (other.profilePhotoBytes != null) return false
        return true
    }

    override fun hashCode(): Int {
        var result = accountId.hashCode()
        result = 31 * result + (fullName?.hashCode() ?: 0)
        result = 31 * result + (email?.hashCode() ?: 0)
        result = 31 * result + (phone?.hashCode() ?: 0)
        result = 31 * result + emailVerified.hashCode()
        result = 31 * result + phoneVerified.hashCode()
        result = 31 * result + (serviceArea?.hashCode() ?: 0)
        result = 31 * result + (preferredLanguage?.hashCode() ?: 0)
        result = 31 * result + (dateOfBirth?.hashCode() ?: 0)
        result = 31 * result + (gender?.hashCode() ?: 0)
        result = 31 * result + (profilePhotoUrl?.hashCode() ?: 0)
        result = 31 * result + (profilePhotoBytes?.contentHashCode() ?: 0)
        return result
    }
}

data class CustomerProfileUpdate(
    val fullName: String,
    val email: String? = null,
    val phone: String?,
    val preferredLanguage: String,
    val serviceAreaId: String,
    val dateOfBirth: String? = null,
    val gender: String? = null
)

data class OnboardingStatus(
    val setupComplete: Boolean,
    val marketplaceEligible: Boolean,
    val requiredContactVerified: Boolean,
    val verificationStatus: String? = null,
    val fullNameProvided: Boolean = false,
    val serviceAreaSelected: Boolean = false,
    val preferredLanguageSelected: Boolean = false,
    val dateOfBirthProvided: Boolean = false,
    val genderProvided: Boolean = false
)
data class CustomerProfileCreate(
    val fullName: String,
    val email: String? = null,
    val phone: String? = null,
    val preferredLanguage: String,
    val serviceAreaId: String,
    val dateOfBirth: String? = null,
    val gender: String? = null
)