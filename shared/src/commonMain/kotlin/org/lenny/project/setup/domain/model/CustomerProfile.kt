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
    val profilePhotoUrl: String?
)

data class CustomerProfileUpdate(
    val fullName: String,
    val email: String,
    val phone: String?,
    val preferredLanguage: String,
    val serviceAreaId: String
)

data class OnboardingStatus(
    val setupComplete: Boolean,
    val marketplaceEligible: Boolean,
    val requiredContactVerified: Boolean
)
data class CustomerProfileCreate(
    val fullName: String,
    val email: String,
    val phone: String? = null,
    val preferredLanguage: String,
    val serviceAreaId: String
)