package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal data class ProviderBookingResponse(
    val id: String,
    val requestId: String,
    val status: String,
    val title: String,
    val customerId: String,
    val customerName: String? = null,
    val categoryId: String = "",
    val description: String,
    val generalArea: String,
    val exactLocation: String? = null,
    val scheduledStart: String,
    val scheduledEnd: String,
    val scheduledLocalStart: String? = null,
    val scheduledTimeZone: String = "Africa/Addis_Ababa",
    val agreedPrice: Double,
    val currency: String = "ETB",
    val customerPhone: String? = null,
    val locationUrl: String? = null,
    val availableActions: List<JsonElement> = emptyList(),
    val canProposeReschedule: Boolean = false,
    val reschedule: BookingRescheduleResponse? = null,
    val sessions: List<BookingSessionResponse> = emptyList(),
    val cancelledAt: String? = null,
    val cancellationReason: String? = null,
    val statusHistory: List<BookingStatusHistoryResponse> = emptyList()
)
