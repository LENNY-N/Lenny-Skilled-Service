package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class VerificationSubmissionRequest(val evidence: List<EvidenceDescriptorRequest>)

@Serializable
data class EvidenceDescriptorRequest(val type: String, val identifier: String)

@Serializable
internal data class VerificationResponse(
    val id: String,
    val subjectUserId: String,
    val status: String,
    val rejectionReason: String? = null,
    val decisionReason: String? = null,
    val reviewedAt: String? = null,
    val reviewerAdminId: String? = null,
    val submittedAt: String? = null,
    val decisions: List<VerificationDecisionResponse> = emptyList(),
    val submissions: List<VerificationSubmissionResponse> = emptyList(),
    val currentSubmissionId: String? = null
)

@Serializable
internal data class VerificationDecisionResponse(
    val decidedAt: String,
    val reason: String,
    val resultingStatus: String,
    val reviewerAdminId: String? = null
)

@Serializable
internal data class VerificationSubmissionResponse(
    val id: String,
    val submittedAt: String,
    val evidence: List<VerificationEvidenceResponse>
)

@Serializable
internal data class VerificationEvidenceResponse(
    val id: String,
    val identifier: String,
    val type: String? = null,
    val originalFilename: String? = null
)
