package org.lenny.project.setup.data.dto


import kotlinx.serialization.Serializable

@Serializable
data class ProviderOnboardingStatusResponse(
    val accountStatus: String,
    val role: String,
    val setupComplete: Boolean,
    val verificationStatus: String?,
    val verificationSubmittedAt: String? = null,
    val marketplaceEligible: Boolean
)