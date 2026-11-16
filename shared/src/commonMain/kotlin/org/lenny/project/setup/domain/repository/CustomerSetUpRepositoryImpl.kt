package org.lenny.project.setup.domain.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.setup.data.dto.CreateCustomerProfileRequest
import org.lenny.project.setup.data.dto.CustomerProfileResponse
import org.lenny.project.setup.data.dto.OnboardingResponse
import org.lenny.project.setup.data.dto.UpdateCustomerProfileRequest
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileCreate
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.setup.domain.model.CustomerVerificationSubmission
import org.lenny.project.setup.domain.model.OnboardingStatus

internal class CustomerSetupRepositoryImpl(
    private val service: Service
) : CustomerSetupRepository {

    override suspend fun getProfile(): CustomerProfile {
        val response = service.getCustomerProfile()
        response.requireSuccess()

        return response.body<CustomerProfileResponse>()
            .toDomain()
    }

    override suspend fun getOnboarding(): OnboardingStatus {
        val response = service.getOnboarding()
        response.requireSuccess()

        val dto = response.body<OnboardingResponse>()

        return OnboardingStatus(
            setupComplete = dto.setupComplete,
            marketplaceEligible = dto.marketplaceEligible,
            requiredContactVerified =
                dto.requirements.requiredContactVerified
        )
    }


    override suspend fun saveProfile(
        profile: CustomerProfileUpdate
    ): CustomerProfile {

        val response = service.updateCustomerProfile(
            UpdateCustomerProfileRequest(
                fullName = profile.fullName,
                email = profile.email,
                phone = profile.phone,
                preferredLanguage = profile.preferredLanguage,
                serviceAreaId = profile.serviceAreaId
            )
        )

        response.requireSuccess()

        return response.body<CustomerProfileResponse>()
            .toDomain()
    }
    override suspend fun createProfile(
        profile: CustomerProfileCreate
    ): CustomerProfile {

        val response = service.createCustomerProfile(
            CreateCustomerProfileRequest(
                fullName = profile.fullName,
                email = profile.email,
                phone = profile.phone,
                preferredLanguage = profile.preferredLanguage,
                serviceAreaId = profile.serviceAreaId
            )
        )

        response.requireSuccess()

        return response.body<CustomerProfileResponse>()
            .toDomain()
    }

    override suspend fun submitVerification(submission: CustomerVerificationSubmission) {
        TODO("Not yet implemented")
    }

    private fun HttpResponse.requireSuccess() {
        check(status.value in 200..299) {
            "Customer setup request failed: ${status.value}"
        }
    }
    private fun CustomerProfileResponse.toDomain(): CustomerProfile =
        CustomerProfile(
            accountId = accountId,
            fullName = fullName,
            email = email,
            phone = phone,
            emailVerified = emailVerified,
            phoneVerified = phoneVerified,
            serviceArea = serviceAreaId?.let { id ->
                ServiceArea(
                    id = id,
                    name = serviceAreaName ?: id
                )
            },
            preferredLanguage = preferredLanguage,
            profilePhotoUrl = profilePhotoUrl
        )
}