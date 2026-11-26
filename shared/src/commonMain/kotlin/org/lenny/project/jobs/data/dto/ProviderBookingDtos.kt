package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable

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
    val currency: String = "ETB"
)
