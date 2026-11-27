package org.lenny.project.notifications.domain

import kotlin.time.Instant
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

enum class NotificationDay { TODAY, YESTERDAY, EARLIER }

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
