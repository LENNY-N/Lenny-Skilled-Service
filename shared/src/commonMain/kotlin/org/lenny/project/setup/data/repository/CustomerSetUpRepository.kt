package org.lenny.project.setup.data.repository

import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.setup.domain.model.OnboardingStatus

interface CustomerSetupRepository {

    suspend fun getProfile(): CustomerProfile

    suspend fun getOnboarding(): OnboardingStatus

    suspend fun saveProfile(
        profile: CustomerProfileUpdate
    ): CustomerProfile
}