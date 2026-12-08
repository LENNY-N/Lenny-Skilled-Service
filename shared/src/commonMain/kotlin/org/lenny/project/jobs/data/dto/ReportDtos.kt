package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class CreateReportRequest(
    val reportedAccountId: String,
    val category: String,
    val description: String,
    val relatedEntityType: String? = null,
    val relatedEntityId: String? = null
)

@Serializable
internal data class ReportResponse(
    val id: String,
    val reporterAccountId: String,
    val reportedAccountId: String,
    val category: String,
    val description: String,
    val relatedEntityType: String? = null,
    val relatedEntityId: String? = null,
    val status: String,
    val moderationNote: String? = null,
    val createdAt: String,
    val reviewedAt: String? = null
)
