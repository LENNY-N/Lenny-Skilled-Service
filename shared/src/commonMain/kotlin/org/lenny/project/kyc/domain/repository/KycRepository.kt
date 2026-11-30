package org.lenny.project.kyc.domain.repository

import org.lenny.project.kyc.domain.model.KycDocumentType
import org.lenny.project.kyc.domain.model.KycVerificationRecord
import org.lenny.project.profile.domain.ProfileRole
import org.lenny.project.setup.domain.model.ProviderEvidence

interface KycRepository {
    suspend fun getVerificationStatus(role: ProfileRole): KycVerificationRecord

    suspend fun submitKycVerification(
        role: ProfileRole,
        documentType: KycDocumentType,
        frontBytes: ByteArray,
        backBytes: ByteArray?,
        selfieBytes: ByteArray,
        extraProviderEvidence: List<ProviderEvidence> = emptyList()
    ): KycVerificationRecord
}
