@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
internal data class ProviderProposalSummaryResponse(
    val id: String,
    val status: String
)

@Serializable
internal data class ProviderJobResponse(
    @JsonNames("requestId") val id: String,
    val description: String? = null,
    val generalArea: String,
    val preferredDate: String,
    val status: String = "OPEN",
    val categoryId: String = "",
    val preferredStartTime: String? = null,
    val preferredEndTime: String? = null,
    val budgetMin: Double? = null,
    val budgetMax: Double? = null,
    val specialInstructions: String? = null,
    val customerId: String = "",
    val customerName: String? = null,
    val title: String? = null,
    val attachments: List<RequestAttachmentResponse> = emptyList(),
    val publishedAt: String? = null,
    val myProposal: ProviderProposalSummaryResponse? = null
)

@Serializable
internal data class PostingFeeResponse(
    val amount: Double,
    val currency: String = "ETB",
    @JsonNames("transactionStatus") val status: String? = null,
    @JsonNames("reason", "message", "errorMessage", "detail") val failureReason: String? = null
)

@Serializable
internal data class PaymentNextActionResponse(
    val type: String? = null,
    val url: String? = null,
    val instructions: String? = null
)

@Serializable
internal data class SubmitCbePaymentRequest(val bankAccount: String, val transactionReference: String)

@Serializable
internal data class PostingPaymentResponse(
    val status: String = "",
    val published: Boolean = false,
    val verifiedAt: String? = null,
    @JsonNames("paymentUrl", "redirectUrl") val checkoutUrl: String? = null,
    val nextAction: PaymentNextActionResponse? = null,
    @JsonNames("reason", "message", "errorMessage", "detail") val failureReason: String? = null
)

@Serializable
internal data class CustomerProposalResponse(
    val proposal: ProposalResponse
)

@Serializable
internal data class ProposalResponse(
    @JsonNames("proposalId") val id: String,
    val requestId: String = "",
    val providerId: String,
    val proposedPrice: Double,
    val expectedTimeline: String,
    val providerMessage: String,
    val conditions: String? = null,
    val status: String = "PENDING",
    val weeklyOccurrences: Int = 1,
    val createdAt: String = "",
    val updatedAt: String = "",
    val withdrawnAt: String? = null,
    val rejectedAt: String? = null
)

@Serializable
internal data class ProposalRequest(
    val proposedPrice: Double,
    val expectedTimeline: String,
    val providerMessage: String,
    val weeklyOccurrences: Int? = null
)

@Serializable
internal data class AcceptProposalRequest(
    val scheduledStart: String,
    val scheduledEnd: String? = null
)

@Serializable
internal data class AcceptProposalBookingResponse(
    val scheduledStart: String = "",
    val scheduledEnd: String? = null
)
