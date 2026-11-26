package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class ProviderInvitationResponse(
    val invitationId: String,
    val requestId: String,
    val categoryId: String,
    val description: String? = null,
    val generalArea: String,
    val preferredDate: String,
    val invitationStatus: String,
    val createdAt: String,
    val attachments: List<RequestAttachmentResponse> = emptyList(),
    val preferredStartTime: String? = null,
    val preferredEndTime: String? = null,
    val budgetMin: Double? = null,
    val budgetMax: Double? = null,
    val urgency: String? = null,
    val specialInstructions: String? = null,
    val customerId: String = "",
    val customerName: String? = null,
    val title: String? = null,
    val myProposal: ProviderProposalSummaryResponse? = null
)

@Serializable
internal data class PageResponseProviderInvitationResponse(
    val items: List<ProviderInvitationResponse> = emptyList(),
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int,
    val hasNext: Boolean
)

@Serializable
internal data class InvitationStateResponse(
    val invitationId: String,
    val requestId: String,
    val status: String,
    val updatedAt: String
)
