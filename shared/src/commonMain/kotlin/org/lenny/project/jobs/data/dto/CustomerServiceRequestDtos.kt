package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class CreateServiceRequestRequest(
    val type: String,
    val categoryId: String,
    val description: String,
    val exactLocation: String?,
    val generalArea: String,
    val preferredDate: String,
    val providerId: String? = null,
    val preferredStartTime: String? = null,
    val preferredEndTime: String? = null,
    val budgetMin: Double? = null,
    val budgetMax: Double? = null,
    val urgency: String? = null,
    val specialInstructions: String? = null,
    val title: String? = null,
    val locationUrl: String? = null
)

@Serializable
internal data class RequestAttachmentResponse(
    val id: String,
    val originalFilename: String,
    val contentType: String,
    val sizeBytes: Long,
    val downloadPath: String,
    val uploadedAt: String
)

@Serializable
internal data class CustomerServiceRequestResponse(
    val id: String,
    val type: String,
    val status: String,
    val categoryId: String,
    val description: String? = null,
    val exactLocation: String? = null,
    val generalArea: String,
    val preferredDate: String,
    val published: Boolean,
    val postingFeeRequired: Boolean,
    val attachments: List<RequestAttachmentResponse> = emptyList(),
    val providerId: String? = null,
    val preferredStartTime: String? = null,
    val preferredEndTime: String? = null,
    val budgetMin: Double? = null,
    val budgetMax: Double? = null,
    val urgency: String? = null,
    val specialInstructions: String? = null,
    val invitationStatus: String? = null,
    val createdAt: String,
    val updatedAt: String,
    val cancelledAt: String? = null,
    val title: String? = null,
    val locationUrl: String? = null
)

@Serializable
internal data class PageResponseCustomerServiceRequestResponse(
    val items: List<CustomerServiceRequestResponse> = emptyList(),
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int,
    val hasNext: Boolean
)
