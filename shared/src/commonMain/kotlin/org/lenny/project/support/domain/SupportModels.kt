package org.lenny.project.support.domain

import kotlin.time.Instant

enum class SupportRequestType {
    GENERAL,
    BOOKING
}

enum class SupportRequestStatus {
    OPEN,
    IN_REVIEW,
    NEEDS_INFO,
    RESOLVED,
    CLOSED
}

enum class SupportCategory {
    ACCOUNT,
    BILLING_PAYMENTS,
    BOOKING_ISSUE,
    PROVIDER_CONDUCT,
    TECHNICAL,
    OTHER
}

enum class SupportMessageSender {
    USER,
    ADMIN,
    SYSTEM
}

data class SupportAttachment(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val url: String? = null
)

data class SupportAttachmentDraft(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SupportAttachmentDraft) return false
        return id == other.id &&
            fileName == other.fileName &&
            mimeType == other.mimeType &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

data class SupportMessage(
    val id: String,
    val sender: SupportMessageSender,
    val senderName: String? = null,
    val body: String,
    val createdAt: Instant,
    val attachments: List<SupportAttachment> = emptyList()
)

data class SupportBookingSummary(
    val bookingId: String,
    val title: String,
    val counterpartyName: String,
    val scheduledDate: String,
    val status: String
)

data class SupportRequestSummary(
    val id: String,
    val referenceCode: String,
    val type: SupportRequestType,
    val category: SupportCategory,
    val subject: String,
    val descriptionPreview: String,
    val status: SupportRequestStatus,
    val bookingId: String? = null,
    val bookingTitle: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
    val hasAdminResponse: Boolean = false,
    val needsUserAction: Boolean = false
)

data class SupportRequestDetail(
    val id: String,
    val referenceCode: String,
    val type: SupportRequestType,
    val category: SupportCategory,
    val subject: String,
    val description: String,
    val status: SupportRequestStatus,
    val booking: SupportBookingSummary? = null,
    val attachments: List<SupportAttachment> = emptyList(),
    val messages: List<SupportMessage> = emptyList(),
    val resolutionSummary: String? = null,
    val resolvedAt: Instant? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

enum class SupportFailure {
    NETWORK,
    UNAUTHENTICATED,
    FORBIDDEN,
    NOT_FOUND,
    SERVER,
    INVALID_RESPONSE,
    VALIDATION
}

sealed interface SupportResult<out T> {
    data class Success<T>(val value: T) : SupportResult<T>
    data class Failure(val reason: SupportFailure) : SupportResult<Nothing>
}

interface SupportRepository {
    suspend fun listRequests(): SupportResult<List<SupportRequestSummary>>
    suspend fun getRequestDetail(requestId: String): SupportResult<SupportRequestDetail>
    suspend fun createRequest(
        type: SupportRequestType,
        category: SupportCategory,
        subject: String,
        description: String,
        bookingId: String?,
        attachments: List<SupportAttachmentDraft>
    ): SupportResult<SupportRequestDetail>

    suspend fun submitAdditionalInfo(
        requestId: String,
        message: String,
        attachments: List<SupportAttachmentDraft>
    ): SupportResult<SupportRequestDetail>

    suspend fun loadUserBookings(): List<SupportBookingSummary>
}
