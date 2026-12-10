package org.lenny.project.kyc.data.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.kyc.domain.model.KycDocumentType
import org.lenny.project.kyc.domain.model.KycSubmissionStatus
import org.lenny.project.kyc.domain.model.KycVerificationRecord
import org.lenny.project.kyc.domain.repository.KycRepository
import org.lenny.project.profile.domain.ProfileRole
import org.lenny.project.setup.data.dto.VerificationResponse
import org.lenny.project.setup.data.dto.parseSetupApiProblem
import org.lenny.project.setup.domain.model.ProviderEvidence

internal class KycRepositoryImpl(
    private val service: Service
) : KycRepository {

    override suspend fun getVerificationStatus(role: ProfileRole): KycVerificationRecord {
        val response = service.getProfileVerification(role == ProfileRole.PROVIDER)
        if (response.status == HttpStatusCode.NotFound) {
            return KycVerificationRecord(status = KycSubmissionStatus.NOT_SUBMITTED)
        }
        if (!response.status.isSuccess()) {
            val errorBody = runCatching { response.bodyAsText() }.getOrDefault("")
            throw parseSetupApiProblem(response.status.value, errorBody)
        }
        return response.body<VerificationResponse>().toRecord()
    }

    override suspend fun submitKycVerification(
        role: ProfileRole,
        documentType: KycDocumentType,
        frontBytes: ByteArray,
        backBytes: ByteArray?,
        selfieBytes: ByteArray,
        extraProviderEvidence: List<ProviderEvidence>
    ): KycVerificationRecord {
        require(frontBytes.isNotEmpty() && selfieBytes.isNotEmpty()) { "Front ID and selfie are required" }
        if (documentType.requiresBack) {
            require(backBytes != null && backBytes.isNotEmpty()) { "Back ID is required for ${documentType.name}" }
        }
        require(extraProviderEvidence.isEmpty() || role == ProfileRole.PROVIDER) { "Supporting documents require a provider account" }
        require(extraProviderEvidence.all {
            it.type in setOf("CV", "QUALIFICATION", "CERTIFICATE", "REFERENCE", "OTHER") &&
                it.bytes.size in 1..5 * 1024 * 1024 &&
                it.mimeType in setOf("application/pdf", "image/jpeg", "image/png") &&
                it.identifier !in setOf("identity-front", "identity-back", "selfie") &&
                Regex("^[A-Za-z0-9_-]{1,100}$").matches(it.identifier)
        }) { "Invalid supporting verification document" }

        val kycEvidence = buildList {
            add(
                ProviderEvidence(
                    type = documentType.backendType,
                    identifier = "identity-front",
                    fileName = "identity-front.jpg",
                    mimeType = "image/jpeg",
                    bytes = frontBytes
                )
            )
            if (backBytes != null && backBytes.isNotEmpty()) {
                add(
                    ProviderEvidence(
                        type = documentType.backendType,
                        identifier = "identity-back",
                        fileName = "identity-back.jpg",
                        mimeType = "image/jpeg",
                        bytes = backBytes
                    )
                )
            }
            add(
                ProviderEvidence(
                    type = "SELFIE",
                    identifier = "selfie",
                    fileName = "selfie.jpg",
                    mimeType = "image/jpeg",
                    bytes = selfieBytes
                )
            )
            if (role == ProfileRole.PROVIDER) {
                addAll(extraProviderEvidence)
            }
        }

        require(kycEvidence.size <= 10 && kycEvidence.map { it.identifier }.distinct().size == kycEvidence.size) {
            "Verification allows at most ten files with unique identifiers"
        }

        val response: HttpResponse = if (role == ProfileRole.PROVIDER) {
            service.submitProviderVerification(kycEvidence)
        } else {
            service.submitCustomerVerification(kycEvidence)
        }

        if (!response.status.isSuccess()) {
            val errorBody = runCatching { response.bodyAsText() }.getOrDefault("")
            throw parseSetupApiProblem(response.status.value, errorBody)
        }

        val body = response.body<VerificationResponse>()
        val returnedIdentifiers = body.currentEvidence().map { it.identifier }.toSet()
        check(kycEvidence.all { it.identifier in returnedIdentifiers }) {
            "Missing verification evidence confirmation"
        }
        return body.toRecord()
    }

    private fun VerificationResponse.toRecord(): KycVerificationRecord {
        val reason = rejectionReason?.takeIf { it.isNotBlank() }
            ?: decisionReason?.takeIf { it.isNotBlank() }
            ?: decisions.maxByOrNull { it.decidedAt }?.reason?.takeIf { it.isNotBlank() }
        val effectiveSubmittedAt = submittedAt?.takeIf { it.isNotBlank() }
            ?: submissions.maxByOrNull { it.submittedAt }?.submittedAt?.takeIf { it.isNotBlank() }
        val currentEvidence = currentEvidence()
        val evidenceCount = currentEvidence.size
        return KycVerificationRecord(
            status = KycSubmissionStatus.fromBackend(status, effectiveSubmittedAt),
            decisionReason = reason,
            submittedAt = effectiveSubmittedAt,
            reviewedAt = reviewedAt ?: decisions.maxByOrNull { it.decidedAt }?.decidedAt,
            evidenceCount = evidenceCount,
            evidenceIdentifiers = currentEvidence.map { it.identifier }.toSet()
        )
    }

    private fun VerificationResponse.currentEvidence() =
        (if (currentSubmissionId != null) submissions.firstOrNull { it.id == currentSubmissionId }
        else submissions.maxByOrNull { it.submittedAt })?.evidence.orEmpty()
}
