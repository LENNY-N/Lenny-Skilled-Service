package org.lenny.project.messaging.domain

import kotlin.time.Instant

enum class ConversationState {
    ACTIVE,
    CLOSED
}

enum class BlockReasonCategory {
    HARASSMENT,
    SAFETY,
    SPAM,
    OTHER
}

data class UserBlock(
    val blockedAccountId: String,
    val reasonCategory: BlockReasonCategory,
    val createdAt: Instant,
    val blockedAccountName: String? = null
)

data class Conversation(
    val id: String,
    val customerId: String,
    val providerId: String,
    val requestId: String? = null,
    val bookingId: String? = null,
    val state: ConversationState = ConversationState.ACTIVE,
    val isBlocked: Boolean = false,
    val createdAt: Instant,
    val lastActivityAt: Instant,
    val counterpartName: String? = null,
    val counterpartPhotoUrl: String? = null,
    val counterpartPhotoPath: String? = null
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderAccountId: String,
    val body: String,
    val sentAt: Instant,
    val readAt: Instant? = null
)

data class MessagePage(
    val items: List<ChatMessage>,
    val page: Int,
    val hasNext: Boolean
)

data class OpenConversationParams(
    val bookingId: String? = null,
    val counterpartAccountId: String? = null,
    val proposalId: String? = null,
    val requestId: String? = null
)

sealed interface ChatStreamSignal {
    data object Connected : ChatStreamSignal
    data class MessageCreated(
        val conversationId: String,
        val messageId: String? = null
    ) : ChatStreamSignal
    data class ConversationClosed(
        val conversationId: String
    ) : ChatStreamSignal
    data class UserBlocked(
        val conversationId: String? = null,
        val accountId: String? = null
    ) : ChatStreamSignal
    data class UserUnblocked(
        val conversationId: String? = null,
        val accountId: String? = null
    ) : ChatStreamSignal
}

sealed interface MessagingResult<out T> {
    data class Success<T>(val data: T) : MessagingResult<T>
    data class Failure(val error: MessagingError) : MessagingResult<Nothing>
}

sealed interface MessagingError {
    data object Unauthenticated : MessagingError
    data object Forbidden : MessagingError
    data object UserBlocked : MessagingError
    data object NotFound : MessagingError
    data object ContactInfoNotAllowed : MessagingError
    data object IdempotencyConflict : MessagingError
    data object Network : MessagingError
    data class Unknown(val statusCode: Int? = null) : MessagingError
}
