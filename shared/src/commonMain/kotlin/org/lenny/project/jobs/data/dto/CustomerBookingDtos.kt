package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class CustomerBookingResponse(
    val id: String,
    val requestId: String,
    val proposalId: String,
    val providerId: String,
    val status: String,
    val agreedPrice: Double,
    val currency: String = "ETB",
    val description: String = "",
    val generalArea: String = "",
    val exactLocation: String = "",
    val scheduledStart: String,
    val scheduledEnd: String = "",
    val confirmedAt: String = "",
    val startedAt: String? = null,
    val providerReportedCompleteAt: String? = null,
    val completedAt: String? = null,
    val cancelledAt: String? = null,
    val cancellationReason: String? = null,
    val statusHistory: List<BookingStatusHistoryResponse> = emptyList()
)

@Serializable
internal data class BookingStatusHistoryResponse(
    val actorContext: String = "",
    val fromStatus: String? = null,
    val toStatus: String = "",
    val occurredAt: String = "",
    val reason: String? = null
)
