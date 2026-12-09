package org.lenny.project.setup.data.dto


import kotlinx.serialization.Serializable

@Serializable
data class ProviderOnboardingRequirementsDto(
    val fullNameProvided: Boolean = false,
    val professionalProfileProvided: Boolean = false,
    val requiredContactVerified: Boolean = false,
    val dateOfBirthProvided: Boolean = false,
    val genderProvided: Boolean = false
)

@Serializable
data class ProviderOnboardingStatusResponse(
    val accountStatus: String,
    val role: String,
    val setupComplete: Boolean,
    val verificationStatus: String?,
    val verificationSubmittedAt: String? = null,
    val marketplaceEligible: Boolean,
    val requirements: ProviderOnboardingRequirementsDto? = null
)