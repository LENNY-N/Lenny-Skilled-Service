package org.lenny.project.setup.domain.repository

import io.ktor.client.call.body
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import org.lenny.project.setup.data.dto.DistrictResponse
import org.lenny.project.setup.data.dto.EvidenceDescriptorRequest
import org.lenny.project.setup.data.dto.VerificationSubmissionRequest
import org.lenny.project.setup.data.dto.VerificationResponse
import org.lenny.project.setup.domain.model.CustomerVerificationException
import org.lenny.project.setup.domain.model.CustomerVerificationException.Reason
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
    override suspend fun getDistricts(): List<ServiceArea> {
        val response = service.getDistricts()
        response.requireSuccess()
        return response.body<List<DistrictResponse>>().map { ServiceArea(it.id, it.name) }
    }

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
        val extension = submission.document.name.substringAfterLast('.', "").lowercase()
        val mimeType = when (extension) {
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            else -> throw CustomerVerificationException(Reason.INVALID_DOCUMENT)
        }
        if (submission.documentType.trim().length !in 2..100 ||
            submission.document.size() !in 1..5L * 1024 * 1024
        ) throw CustomerVerificationException(Reason.INVALID_DOCUMENT)

        val bytes = submission.document.readBytes()
        if (bytes.size !in 1..5 * 1024 * 1024) {
            throw CustomerVerificationException(Reason.INVALID_DOCUMENT)
        }
        // This is a descriptor label, not a previously uploaded evidence ID.
        val identifier = "identity-front"
        println("CustomerVerification: upload_started")
        val response = service.submitCustomerVerification(
            metadata = VerificationSubmissionRequest(listOf(
                EvidenceDescriptorRequest(submission.documentType.trim(), identifier)
            )),
            bytes = bytes,
            fileName = "identity-document.$extension",
            mimeType = mimeType
        )
        println("CustomerVerification: upload_http=${response.status.value}")
        when (response.status.value) {
            in 200..299 -> Unit
            400, 409, 413, 422 -> throw CustomerVerificationException(Reason.VALIDATION)
            404, 405, 415, 501, 502, 503, 504 -> throw CustomerVerificationException(Reason.UNAVAILABLE)
            else -> throw CustomerVerificationException(Reason.SERVER_FAILURE)
        }
        val confirmation = response.body<VerificationResponse>()
        if (confirmation.id.isBlank() || confirmation.submissions.none { item ->
            item.id.isNotBlank() && item.submittedAt.isNotBlank() &&
                item.evidence.any { it.id.isNotBlank() && it.identifier == identifier }
        }) throw CustomerVerificationException(Reason.INVALID_RESPONSE)
        println("CustomerVerification: confirmation_validated")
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
