package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable
import org.lenny.project.auth.data.dto.ContactVerificationDto

@Serializable
data class OnboardingResponse(
    val role: String,
    val accountStatus: String,
    val setupStatus: String,
    val setupComplete: Boolean,
    val marketplaceEligible: Boolean,
    val contactVerification: ContactVerificationDto,
    val requirements: OnboardingRequirementsDto,
    val verificationStatus: String,
    val verificationSubmittedAt: String? = null
)

@Serializable
data class OnboardingRequirementsDto(
    val fullNameProvided: Boolean,
    val serviceAreaSelected: Boolean,
    val preferredLanguageSelected: Boolean,
    val requiredContactVerified: Boolean,
    val dateOfBirthProvided: Boolean = false,
    val genderProvided: Boolean = false
)