package org.lenny.project.support.data

import kotlin.time.Instant
import kotlinx.serialization.Serializable
import org.lenny.project.support.domain.SupportAttachment
import org.lenny.project.support.domain.SupportBookingSummary
import org.lenny.project.support.domain.SupportCategory
import org.lenny.project.support.domain.SupportMessage
import org.lenny.project.support.domain.SupportMessageSender
import org.lenny.project.support.domain.SupportRequestDetail
import org.lenny.project.support.domain.SupportRequestStatus
import org.lenny.project.support.domain.SupportRequestSummary
import org.lenny.project.support.domain.SupportRequestType

@Serializable
internal data class SupportRequestPageDto(
    val items: List<SupportRequestSummaryDto> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = false
)

@Serializable
internal data class SupportAttachmentDto(
    val id: String,
    val fileName: String,
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
    val url: String? = null
)

@Serializable
internal data class SupportMessageDto(
    val id: String,
    val sender: String,
    val senderName: String? = null,
    val body: String,
    val createdAt: String,
    val attachments: List<SupportAttachmentDto> = emptyList()
)

@Serializable
internal data class SupportBookingSummaryDto(
    val bookingId: String,
    val title: String,
    val counterpartyName: String = "",
    val scheduledDate: String = "",
    val status: String = ""
)

@Serializable
internal data class SupportRequestSummaryDto(
    val id: String,
    val referenceCode: String = "",
    val type: String = "GENERAL",
    val category: String = "OTHER",
    val subject: String,
    val descriptionPreview: String = "",
    val status: String = "OPEN",
    val bookingId: String? = null,
    val bookingTitle: String? = null,
    val createdAt: String,
    val updatedAt: String,
    val hasAdminResponse: Boolean = false,
    val needsUserAction: Boolean = false
)

@Serializable
internal data class SupportRequestDetailDto(
    val id: String,
    val referenceCode: String = "",
    val type: String = "GENERAL",
    val category: String = "OTHER",
    val subject: String,
    val description: String,
    val status: String = "OPEN",
    val booking: SupportBookingSummaryDto? = null,
    val attachments: List<SupportAttachmentDto> = emptyList(),
    val messages: List<SupportMessageDto> = emptyList(),
    val resolutionSummary: String? = null,
    val resolvedAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)

internal fun SupportRequestSummaryDto.toDomain(): SupportRequestSummary = SupportRequestSummary(
    id = id,
    referenceCode = referenceCode.ifBlank { id.take(8).uppercase() },
    type = parseType(type),
    category = parseCategory(category),
    subject = subject,
    descriptionPreview = descriptionPreview,
    status = parseStatus(status),
    bookingId = bookingId,
    bookingTitle = bookingTitle,
    createdAt = Instant.parse(createdAt),
    updatedAt = Instant.parse(updatedAt),
    hasAdminResponse = hasAdminResponse,
    needsUserAction = needsUserAction
)

internal fun SupportRequestDetailDto.toDomain(): SupportRequestDetail = SupportRequestDetail(
    id = id,
    referenceCode = referenceCode.ifBlank { id.take(8).uppercase() },
    type = parseType(type),
    category = parseCategory(category),
    subject = subject,
    description = description,
    status = parseStatus(status),
    booking = booking?.toDomain(),
    attachments = attachments.map { it.toDomain() },
    messages = messages.map { it.toDomain() },
    resolutionSummary = resolutionSummary,
    resolvedAt = resolvedAt?.let { Instant.parse(it) },
    createdAt = Instant.parse(createdAt),
    updatedAt = Instant.parse(updatedAt)
)

internal fun SupportAttachmentDto.toDomain(): SupportAttachment = SupportAttachment(
    id = id,
    fileName = fileName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    url = url
)

internal fun SupportMessageDto.toDomain(): SupportMessage = SupportMessage(
    id = id,
    sender = parseSender(sender),
    senderName = senderName,
    body = body,
    createdAt = Instant.parse(createdAt),
    attachments = attachments.map { it.toDomain() }
)

internal fun SupportBookingSummaryDto.toDomain(): SupportBookingSummary = SupportBookingSummary(
    bookingId = bookingId,
    title = title,
    counterpartyName = counterpartyName,
    scheduledDate = scheduledDate,
    status = status
)

private fun parseType(raw: String): SupportRequestType = when (raw.trim().uppercase()) {
    "BOOKING", "BOOKING_RELATED" -> SupportRequestType.BOOKING
    else -> SupportRequestType.GENERAL
}

private fun parseStatus(raw: String): SupportRequestStatus = when (raw.trim().uppercase()) {
    "IN_REVIEW", "IN_PROGRESS", "INVESTIGATING" -> SupportRequestStatus.IN_REVIEW
    "NEEDS_INFO", "WAITING_FOR_USER", "ADDITIONAL_INFO_REQUESTED" -> SupportRequestStatus.NEEDS_INFO
    "RESOLVED" -> SupportRequestStatus.RESOLVED
    "CLOSED" -> SupportRequestStatus.CLOSED
    else -> SupportRequestStatus.OPEN
}

private fun parseCategory(raw: String): SupportCategory = when (raw.trim().uppercase()) {
    "ACCOUNT" -> SupportCategory.ACCOUNT
    "BILLING_PAYMENTS", "BILLING", "PAYMENT", "PAYMENTS" -> SupportCategory.BILLING_PAYMENTS
    "BOOKING_ISSUE", "BOOKING" -> SupportCategory.BOOKING_ISSUE
    "PROVIDER_CONDUCT", "CONDUCT" -> SupportCategory.PROVIDER_CONDUCT
    "TECHNICAL", "BUG" -> SupportCategory.TECHNICAL
    else -> SupportCategory.OTHER
}

private fun parseSender(raw: String): SupportMessageSender = when (raw.trim().uppercase()) {
    "ADMIN", "SUPPORT", "STAFF" -> SupportMessageSender.ADMIN
    "SYSTEM" -> SupportMessageSender.SYSTEM
    else -> SupportMessageSender.USER
}
