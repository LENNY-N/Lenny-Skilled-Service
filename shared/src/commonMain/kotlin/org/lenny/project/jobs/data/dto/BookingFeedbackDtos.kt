package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class BookingFeedbackRequest(
    val rating: Int,
    val comment: String? = null
)
