package org.lenny.project.jobs.domain.model

internal const val MIN_SERVICE_DESCRIPTION_LENGTH = 100
internal const val MIN_WEEKLY_OCCURRENCES = 1
internal const val MAX_WEEKLY_OCCURRENCES = 12

data class ServiceRequestInput(
    val categoryId: String,
    val description: String,
    val generalArea: String,
    val exactLocation: String,
    val preferredDate: String,
    val preferredStartTime: String? = null,
    val preferredEndTime: String? = null,
    val budgetMin: Double? = null,
    val budgetMax: Double? = null,
    val urgency: String? = null,
    val specialInstructions: String? = null,
    val title: String? = null,
    val locationUrl: String? = null
)

data class PostingFee(
    val amount: Double,
    val currency: String,
    val status: String,
    val failureReason: String? = null
)
data class PostingPayment(
    val checkoutUrl: String?,
    val status: String = "",
    val published: Boolean = false,
    val verifiedAt: String? = null,
    val failureReason: String? = null
)
data class JobProposal(
    val id: String,
    val providerId: String,
    val proposedPrice: Double,
    val expectedTimeline: String,
    val providerMessage: String,
    val status: String,
    val createdAt: String,
    val requestId: String = "",
    val conditions: String? = null,
    val weeklyOccurrences: Int = 1
)

data class ProposalInput(
    val proposedPrice: Double,
    val expectedTimeline: String,
    val providerMessage: String,
    val weeklyOccurrences: Int? = null
)
data class BookingWindow(val scheduledStart: String, val scheduledEnd: String? = null)

class MarketplaceApiException(
    val status: Int,
    val code: String? = null,
    val detail: String? = null
) : Exception(detail ?: "Marketplace request failed with HTTP $status")

data class ProviderBookingHours(val day: String, val startTime: String, val endTime: String)
