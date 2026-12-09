package org.lenny.project.messaging.data

import kotlinx.serialization.Serializable
import org.lenny.project.messaging.domain.BlockReasonCategory
import org.lenny.project.messaging.domain.ChatMessage
import org.lenny.project.messaging.domain.Conversation
import org.lenny.project.messaging.domain.ConversationState
import org.lenny.project.messaging.domain.UserBlock
import org.lenny.project.utils.parseIsoTimestampOrNull
import kotlin.time.Instant

@Serializable
internal data class ConversationResponse(
    val id: String,
    val customerId: String,
    val providerId: String,
    val requestId: String? = null,
    val bookingId: String? = null,
    val state: String,
    val isBlocked: Boolean = false,
    val createdAt: String,
    val lastActivityAt: String
) {
    fun toDomain(): Conversation = Conversation(
        id = id.also { require(it.isNotBlank()) },
        customerId = customerId,
        providerId = providerId,
        requestId = requestId,
        bookingId = bookingId,
        state = if (state.equals("CLOSED", ignoreCase = true)) {
            ConversationState.CLOSED
        } else {
            ConversationState.ACTIVE
        },
        isBlocked = isBlocked,
        createdAt = parseIsoTimestampOrNull(createdAt) ?: Instant.DISTANT_PAST,
        lastActivityAt = parseIsoTimestampOrNull(lastActivityAt) ?: Instant.DISTANT_PAST
    )
}

@Serializable
internal data class PageResponseConversationResponse(
    val items: List<ConversationResponse>,
    val hasNext: Boolean,
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int
)

@Serializable
internal data class CreateConversationRequest(
    val bookingId: String? = null,
    val counterpartAccountId: String? = null,
    val proposalId: String? = null,
    val requestId: String? = null
)

@Serializable
internal data class MessageResponse(
    val id: String,
    val conversationId: String,
    val senderAccountId: String,
    val body: String,
    val sentAt: String,
    val readAt: String? = null
) {
    fun toDomain(): ChatMessage = ChatMessage(
        id = id.also { require(it.isNotBlank()) },
        conversationId = conversationId,
        senderAccountId = senderAccountId,
        body = body,
        sentAt = parseIsoTimestampOrNull(sentAt) ?: Instant.DISTANT_PAST,
        readAt = readAt?.let(::parseIsoTimestampOrNull)
    )
}

@Serializable
internal data class PageResponseMessageResponse(
    val items: List<MessageResponse>,
    val hasNext: Boolean,
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int
)

@Serializable
internal data class SendMessageRequest(
    val body: String,
    val clientMessageId: String? = null
)

@Serializable
internal data class BlockUserRequest(
    val blockedAccountId: String,
    val reasonCategory: String? = null
)

@Serializable
internal data class UserBlockResponse(
    val blockedAccountId: String,
    val reasonCategory: String = "OTHER",
    val createdAt: String,
    val blockedAccountName: String? = null,
    val name: String? = null
) {
    fun toDomain(): UserBlock = UserBlock(
        blockedAccountId = blockedAccountId,
        reasonCategory = BlockReasonCategory.entries.firstOrNull {
            it.name.equals(reasonCategory, ignoreCase = true)
        } ?: BlockReasonCategory.OTHER,
        createdAt = parseIsoTimestampOrNull(createdAt) ?: Instant.DISTANT_PAST,
        blockedAccountName = (blockedAccountName ?: name)?.trim()?.takeIf { it.isNotEmpty() }
    )
}

@Serializable
internal data class MessagingErrorBody(
    val code: String? = null,
    val errorCode: String? = null,
    val message: String? = null
) {
    val resolvedCode: String?
        get() = (code ?: errorCode)?.trim()?.uppercase()
}
