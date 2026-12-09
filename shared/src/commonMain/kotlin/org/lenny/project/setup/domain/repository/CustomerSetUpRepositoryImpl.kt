package org.lenny.project.setup.domain.repository

import io.ktor.client.call.body
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import org.lenny.project.utils.compressImageIfNeeded
import org.lenny.project.setup.data.dto.DistrictResponse
import org.lenny.project.setup.data.dto.EvidenceDescriptorRequest
import org.lenny.project.setup.data.dto.VerificationSubmissionRequest
import org.lenny.project.setup.data.dto.VerificationResponse
import org.lenny.project.setup.domain.model.CustomerVerificationException
import org.lenny.project.setup.domain.model.CustomerVerificationException.Reason
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.setup.data.dto.CreateCustomerProfileRequest
import org.lenny.project.setup.data.dto.CustomerProfileResponse
import org.lenny.project.setup.data.dto.OnboardingResponse
import org.lenny.project.setup.data.dto.UpdateCustomerProfileRequest
import org.lenny.project.core.db.DistrictDao
import org.lenny.project.core.db.DistrictEntity
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileCreate
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.setup.domain.model.CustomerVerificationSubmission
import org.lenny.project.setup.domain.model.OnboardingStatus

internal class CustomerSetupRepositoryImpl(
    private val service: Service,
    private val districtDao: DistrictDao? = null
) : CustomerSetupRepository {
    override suspend fun getDistricts(): List<ServiceArea> {
        val cached = districtDao?.getAll()
        if (!cached.isNullOrEmpty()) {
            return cached.map { ServiceArea(it.id, it.name) }
        }
        val response = service.getDistricts()
        response.requireSuccess()
        val list = response.body<List<DistrictResponse>>()
        districtDao?.upsertAll(list.map { DistrictEntity(it.id, it.name) })
        return list.map { ServiceArea(it.id, it.name) }
    }

    override suspend fun getProfile(): CustomerProfile {
        val response = service.getCustomerProfile()
        response.requireSuccess()
        val dto = response.body<CustomerProfileResponse>()
        println(">>> [BACKEND CUSTOMER SETUP PROFILE]: accountId=${dto.accountId}, fullName=${dto.fullName}, email=${dto.email}, phone=${dto.phone}, serviceAreaName=${dto.serviceAreaName}")
        return dto.toDomain().let { profile ->
            if (profile.profilePhotoBytes != null || !profile.profilePhotoUrl.isNullOrBlank()) profile
            else profile.copy(profilePhotoBytes = loadStoredPhoto())
        }
    }

    override suspend fun getOnboarding(): OnboardingStatus {
        val response = service.getOnboarding()
        response.requireSuccess()

        val dto = response.body<OnboardingResponse>()

        return OnboardingStatus(
            setupComplete = dto.setupComplete,
            marketplaceEligible = dto.marketplaceEligible,
            requiredContactVerified =
                dto.requirements.requiredContactVerified,
            verificationStatus = dto.verificationStatus,
            fullNameProvided = dto.requirements.fullNameProvided,
            serviceAreaSelected = dto.requirements.serviceAreaSelected,
            preferredLanguageSelected = dto.requirements.preferredLanguageSelected,
            dateOfBirthProvided = dto.requirements.dateOfBirthProvided,
            genderProvided = dto.requirements.genderProvided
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
                serviceAreaId = profile.serviceAreaId,
                dateOfBirth = profile.dateOfBirth,
                gender = profile.gender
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
                serviceAreaId = profile.serviceAreaId,
                dateOfBirth = profile.dateOfBirth,
                gender = profile.gender
            )
        )
        response.requireSuccess()
        return response.body<CustomerProfileResponse>()
            .toDomain()
    }

    override suspend fun uploadProfilePhoto(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ) {
        val response = service.uploadProfilePhoto(bytes, fileName, mimeType)
        response.requireSuccess()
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
            (mimeType == "application/pdf" && submission.document.size() !in 1..5L * 1024 * 1024) ||
            submission.document.size() <= 0
        ) throw CustomerVerificationException(Reason.INVALID_DOCUMENT)

        val rawBytes = submission.document.readBytes()
        val (bytes, finalFileName, finalMimeType) = if (mimeType == "application/pdf") {
            Triple(rawBytes, "identity-document.$extension", mimeType)
        } else {
            val compressed = try {
                compressImageIfNeeded(rawBytes, "identity-document.$extension", mimeType)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                throw CustomerVerificationException(Reason.INVALID_DOCUMENT)
            }
            Triple(compressed.bytes, compressed.fileName, compressed.mimeType)
        }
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
            fileName = finalFileName,
            mimeType = finalMimeType
        )
        println("CustomerVerification: upload_http=${response.status.value}")
        if (response.status.value !in 200..299) {
            val errorBody = try { response.bodyAsText() } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) { "" }
            val problem = org.lenny.project.setup.data.dto.parseSetupApiProblem(response.status.value, errorBody)
            throw CustomerVerificationException(when (response.status.value) {
                400, 413, 422 -> Reason.VALIDATION
                404, 405, 415, 501, 502, 503, 504 -> Reason.UNAVAILABLE
                else -> Reason.SERVER_FAILURE
            }, problem)
        }
        val confirmation = response.body<VerificationResponse>()
        if (confirmation.id.isBlank() || confirmation.submissions.none { item ->
            item.id.isNotBlank() && item.submittedAt.isNotBlank() &&
                item.evidence.any { it.id.isNotBlank() && it.identifier == identifier }
        }) throw CustomerVerificationException(Reason.INVALID_RESPONSE)
        println("CustomerVerification: confirmation_validated")
    }

    private suspend fun loadStoredPhoto(): ByteArray? {
        val response = service.downloadProfilePhoto()
        if (response.status.value == 404) return null
        response.requireSuccess()
        val type = response.headers["Content-Type"].orEmpty().substringBefore(';')
        return if (type.startsWith("image/") || type == "application/octet-stream") {
            response.body<ByteArray>().takeIf { it.isNotEmpty() }
        } else null
    }

    private suspend fun HttpResponse.requireSuccess(): HttpResponse {
        if (status.value !in 200..299) {
            val errorBody = try { bodyAsText() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { "" }
            println(">>> [CustomerSetup HTTP Error]: status=${status.value}, body=$errorBody")
            throw org.lenny.project.setup.data.dto.parseSetupApiProblem(status.value, errorBody)
        }
        return this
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
            dateOfBirth = dateOfBirth,
            gender = gender,
            profilePhotoUrl = resolvePhotoUrl(),
            profilePhotoBytes = resolvePhotoBytes()
        )
}
