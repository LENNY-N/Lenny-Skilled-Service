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
    val submissions: List<VerificationSubmissionResponse>
)

@Serializable
internal data class VerificationSubmissionResponse(
    val id: String,
    val submittedAt: String,
    val evidence: List<VerificationEvidenceResponse>
)

@Serializable
internal data class VerificationEvidenceResponse(val id: String, val identifier: String)
