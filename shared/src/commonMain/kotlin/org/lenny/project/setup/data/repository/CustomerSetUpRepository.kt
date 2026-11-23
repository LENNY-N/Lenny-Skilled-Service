package org.lenny.project.setup.data.repository

import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileCreate
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.setup.domain.model.CustomerVerificationSubmission
import org.lenny.project.setup.domain.model.OnboardingStatus

interface CustomerSetupRepository {
    suspend fun getDistricts(): List<ServiceArea>

    suspend fun getProfile(): CustomerProfile

    suspend fun getOnboarding(): OnboardingStatus

    suspend fun saveProfile(
        profile: CustomerProfileUpdate
    ): CustomerProfile

    suspend fun createProfile(
        profile: CustomerProfileCreate
    ): CustomerProfile

    suspend fun uploadProfilePhoto(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    )
    suspend fun submitVerification(
        submission: CustomerVerificationSubmission
    )
}
