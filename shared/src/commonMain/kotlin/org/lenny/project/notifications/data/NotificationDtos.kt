package org.lenny.project.notifications.data

import kotlinx.serialization.Serializable
import org.lenny.project.notifications.domain.InboxNotification
import kotlin.time.Instant

@Serializable
internal data class NotificationResponse(
    val id: String,
    val type: String,
    val title: String,
    val message: String,
    val createdAt: String,
    val readAt: String? = null,
    val relatedEntityId: String? = null,
    val relatedEntityType: String? = null
) {
    fun toDomain(): InboxNotification = InboxNotification(
        id = id.also { require(it.isNotBlank()) },
        type = type,
        title = title,
        message = message,
        createdAt = Instant.parse(createdAt),
        readAt = readAt?.let(Instant::parse),
        relatedEntityId = relatedEntityId,
        relatedEntityType = relatedEntityType
    )
}

@Serializable
internal data class NotificationPageResponse(
    val items: List<NotificationResponse>,
    val hasNext: Boolean,
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int
)
