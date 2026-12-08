package org.lenny.project.notifications.domain

import kotlin.time.Instant
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

enum class NotificationDay { TODAY, YESTERDAY, EARLIER }

enum class NotificationCategory {
    INVITATION,
    PROPOSAL,
    BOOKING_CONFIRMED,
    BOOKING_CANCELLED,
    BOOKING_RESCHEDULED,
    SERVICE_COMPLETED,
    VERIFICATION_STATUS,
    MESSAGE,
    SUPPORT_CASE,
    POSTING_FEE_STATUS,
    GENERAL
}

data class InboxNotification(
    val id: String,
    val type: String,
    val title: String,
    val message: String,
    val createdAt: Instant,
    val readAt: Instant? = null,
    val relatedEntityId: String? = null,
    val relatedEntityType: String? = null
) {
    val isRead: Boolean get() = readAt != null
    val category: NotificationCategory get() = resolveNotificationCategory(type, relatedEntityType)
}

fun resolveNotificationCategory(type: String, relatedEntityType: String? = null): NotificationCategory {
    val normalizedType = type.trim().uppercase()
    val normalizedEntity = relatedEntityType?.trim()?.uppercase().orEmpty()
    return when {
        "INVIT" in normalizedType -> NotificationCategory.INVITATION
        "PROPOSAL" in normalizedType -> NotificationCategory.PROPOSAL
        "POSTING_FEE" in normalizedType || "FEE" in normalizedType -> NotificationCategory.POSTING_FEE_STATUS
        "CANCEL" in normalizedType -> NotificationCategory.BOOKING_CANCELLED
        "RESCHEDUL" in normalizedType -> NotificationCategory.BOOKING_RESCHEDULED
        "COMPLET" in normalizedType -> NotificationCategory.SERVICE_COMPLETED
        "CONFIRM" in normalizedType || "BOOKING" in normalizedType -> NotificationCategory.BOOKING_CONFIRMED
        "VERIF" in normalizedType || "KYC" in normalizedType -> NotificationCategory.VERIFICATION_STATUS
        "MESSAGE" in normalizedType || "CHAT" in normalizedType -> NotificationCategory.MESSAGE
        "SUPPORT" in normalizedType || "CASE" in normalizedType || "TICKET" in normalizedType -> NotificationCategory.SUPPORT_CASE
        "INVIT" in normalizedEntity -> NotificationCategory.INVITATION
        "PROPOSAL" in normalizedEntity -> NotificationCategory.PROPOSAL
        "POSTING_FEE" in normalizedEntity -> NotificationCategory.POSTING_FEE_STATUS
        "BOOKING" in normalizedEntity -> NotificationCategory.BOOKING_CONFIRMED
        "VERIF" in normalizedEntity || "KYC" in normalizedEntity -> NotificationCategory.VERIFICATION_STATUS
        normalizedEntity in setOf("CONVERSATION", "MESSAGE", "CHAT") -> NotificationCategory.MESSAGE
        "SUPPORT" in normalizedEntity || "CASE" in normalizedEntity -> NotificationCategory.SUPPORT_CASE
        else -> NotificationCategory.GENERAL
    }
}

/** Uses the Addis Ababa day boundary, matching the existing date display utilities. */
fun notificationDay(createdAt: Instant, now: Instant): NotificationDay {
    val date = (createdAt + 3.hours).toString().take(10)
    return when (date) {
        (now + 3.hours).toString().take(10) -> NotificationDay.TODAY
        (now - 1.days + 3.hours).toString().take(10) -> NotificationDay.YESTERDAY
        else -> NotificationDay.EARLIER
    }
}

enum class NotificationsFailure { NETWORK, UNAUTHENTICATED, FORBIDDEN, SERVER, INVALID_RESPONSE }

sealed interface NotificationsResult<out T> {
    data class Success<T>(val value: T) : NotificationsResult<T>
    data class Failure(val reason: NotificationsFailure) : NotificationsResult<Nothing>
}

interface NotificationsRepository {
    suspend fun load(unreadOnly: Boolean = false): NotificationsResult<List<InboxNotification>>
    suspend fun markRead(id: String): NotificationsResult<InboxNotification>
    suspend fun markAllRead(): NotificationsResult<Unit>
}
