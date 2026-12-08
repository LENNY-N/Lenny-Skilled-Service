package org.lenny.project.messaging.domain

import kotlinx.coroutines.flow.Flow

interface MessagingRepository {
    suspend fun loadConversations(): MessagingResult<List<Conversation>>
    suspend fun openOrGetConversation(params: OpenConversationParams): MessagingResult<Conversation>
    suspend fun getConversation(conversationId: String): MessagingResult<Conversation>
    suspend fun loadMessages(conversationId: String, page: Int = 0, size: Int = 50): MessagingResult<MessagePage>
    suspend fun sendMessage(
        conversationId: String,
        body: String,
        clientMessageId: String? = null
    ): MessagingResult<ChatMessage>
    suspend fun markConversationRead(conversationId: String): MessagingResult<Unit>
    suspend fun closeConversation(conversationId: String): MessagingResult<Unit>
    suspend fun blockUser(
        blockedAccountId: String,
        reasonCategory: BlockReasonCategory = BlockReasonCategory.OTHER
    ): MessagingResult<UserBlock>
    suspend fun unblockUser(blockedAccountId: String): MessagingResult<Unit>
    suspend fun getBlockedUsers(): MessagingResult<List<UserBlock>>
    fun observeChatStream(): Flow<ChatStreamSignal>
}
