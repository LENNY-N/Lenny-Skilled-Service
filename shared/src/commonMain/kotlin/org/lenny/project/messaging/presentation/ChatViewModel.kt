package org.lenny.project.messaging.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.messaging.domain.BlockReasonCategory
import org.lenny.project.messaging.domain.ChatMessage
import org.lenny.project.messaging.domain.ChatStreamSignal
import org.lenny.project.messaging.domain.Conversation
import org.lenny.project.messaging.domain.ConversationState
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.messaging.domain.OpenConversationParams
import kotlin.random.Random
import kotlin.time.Instant

enum class MessageDeliveryStatus {
    SENDING,
    SENT,
    FAILED
}

data class ChatMessageUi(
    val id: String,
    val body: String,
    val isMine: Boolean,
    val formattedTime: String,
    val isRead: Boolean,
    val deliveryStatus: MessageDeliveryStatus = MessageDeliveryStatus.SENT,
    val clientMessageId: String? = null
)

data class ChatUiState(
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isMutatingConversation: Boolean = false,
    val hasMore: Boolean = false,
    val conversationId: String? = null,
    val counterpartAccountId: String? = null,
    val title: String? = null,
    val conversationState: ConversationState = ConversationState.ACTIVE,
    val isBlocked: Boolean = false,
    val isBlockedByMe: Boolean = false,
    val isPreBooking: Boolean = false,
    val sendForbidden: Boolean = false,
    val messages: List<ChatMessageUi> = emptyList(),
    val draftText: String = "",
    val error: MessagingError? = null
)

sealed interface ChatUiEvent {
    data class DraftChanged(val text: String) : ChatUiEvent
    data object SendMessage : ChatUiEvent
    data class RetryFailedMessage(val localId: String) : ChatUiEvent
    data object LoadOlderMessages : ChatUiEvent
    data object Retry : ChatUiEvent
    data class BlockUser(val reason: BlockReasonCategory = BlockReasonCategory.OTHER) : ChatUiEvent
    data object UnblockUser : ChatUiEvent
    data object CloseConversation : ChatUiEvent
}

sealed interface ChatEffect {
    data object SendFailed : ChatEffect
    data object ContactInfoRejected : ChatEffect
    data object ActionFailed : ChatEffect
    data object ScrollToBottom : ChatEffect
}

data class ChatLaunchArgs(
    val conversationId: String? = null,
    val bookingId: String? = null,
    val requestId: String? = null,
    val proposalId: String? = null,
    val counterpartAccountId: String? = null,
    val counterpartName: String? = null
)

class ChatViewModel(
    private val args: ChatLaunchArgs,
    private val repository: MessagingRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ChatUiState(
            conversationId = args.conversationId,
            counterpartAccountId = args.counterpartAccountId?.takeIf { it.isNotBlank() },
            title = args.counterpartName?.takeIf { it.isNotBlank() }
        )
    )
    val uiState: StateFlow<ChatUiState> = _uiState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = _uiState.value
    )

    private val _effects = Channel<ChatEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var currentPage = 0
    private var streamJob: Job? = null
    private var syncJob: Job? = null
    private val syncMutex = Mutex()
    private var syncPending = false
    private var localMessageSequence = 0L

    init {
        initializeChat()
    }

    fun onEvent(event: ChatUiEvent) {
        when (event) {
            is ChatUiEvent.DraftChanged -> {
                if (event.text.length <= MAX_MESSAGE_LENGTH) {
                    _uiState.update { it.copy(draftText = event.text) }
                }
            }
            ChatUiEvent.SendMessage -> sendMessage()
            is ChatUiEvent.RetryFailedMessage -> retryFailedMessage(event.localId)
            ChatUiEvent.LoadOlderMessages -> loadOlderMessages()
            ChatUiEvent.Retry -> initializeChat()
            is ChatUiEvent.BlockUser -> blockCounterpart(event.reason)
            ChatUiEvent.UnblockUser -> unblockCounterpart()
            ChatUiEvent.CloseConversation -> closeActiveConversation()
        }
    }

    fun onForegroundResumed() {
        val state = _uiState.value
        val convId = state.conversationId
        if (convId.isNullOrBlank()) {
            if (!state.isLoading) initializeChat()
            return
        }
        startChatStream(convId)
        viewModelScope.launch {
            refreshConversationAndBlockState(convId)
            requestSync(convId)
        }
    }

    private fun initializeChat() {
        streamJob?.cancel()
        syncJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val conversationId = args.conversationId?.takeIf { it.isNotBlank() } ?: run {
                when (
                    val opened = repository.openOrGetConversation(
                        OpenConversationParams(
                            bookingId = args.bookingId,
                            counterpartAccountId = args.counterpartAccountId,
                            proposalId = args.proposalId,
                            requestId = args.requestId
                        )
                    )
                ) {
                    is MessagingResult.Success -> {
                        applyConversationMetadata(opened.data)
                        opened.data.id
                    }
                    is MessagingResult.Failure -> {
                        println("[ChatViewModel] openOrGetConversation failed: ${opened.error} (args=$args)")
                        _uiState.update { it.copy(isLoading = false, error = opened.error) }
                        return@launch
                    }
                }
            }

            if (args.conversationId != null) {
                when (val conv = repository.getConversation(conversationId)) {
                    is MessagingResult.Success -> applyConversationMetadata(conv.data)
                    is MessagingResult.Failure -> Unit
                }
            }

            when (val pageResult = repository.loadMessages(conversationId, page = 0, size = PAGE_SIZE)) {
                is MessagingResult.Success -> {
                    currentPage = pageResult.data.page
                    val sorted = pageResult.data.items.sortedBy { it.sentAt }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasMore = pageResult.data.hasNext,
                            messages = sorted.map(::toUi),
                            error = null
                        )
                    }
                    _effects.send(ChatEffect.ScrollToBottom)
                    markAsRead(conversationId)
                    startChatStream(conversationId)
                }
                is MessagingResult.Failure -> {
                    println("[ChatViewModel] loadMessages failed for conversationId=$conversationId: ${pageResult.error}")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = if (it.isBlocked) null else pageResult.error
                        )
                    }
                }
            }
        }
    }

    private fun loadOlderMessages() {
        val convId = _uiState.value.conversationId ?: return
        if (_uiState.value.isLoadingMore || !_uiState.value.hasMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val nextPage = currentPage + 1
            when (val result = repository.loadMessages(convId, page = nextPage, size = PAGE_SIZE)) {
                is MessagingResult.Success -> {
                    currentPage = result.data.page
                    val older = result.data.items.sortedBy { it.sentAt }.map(::toUi)
                    _uiState.update { state ->
                        val existingIds = state.messages.map { it.id }.toSet()
                        val uniqueOlder = older.filterNot { it.id in existingIds }
                        state.copy(
                            isLoadingMore = false,
                            hasMore = result.data.hasNext,
                            messages = uniqueOlder + state.messages
                        )
                    }
                }
                is MessagingResult.Failure -> {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
            }
        }
    }

    private fun sendMessage() {
        val state = _uiState.value
        val convId = state.conversationId ?: return
        val body = state.draftText.trim()
        if (
            body.isEmpty() ||
            state.isSending ||
            state.conversationState == ConversationState.CLOSED ||
            state.isBlocked ||
            state.sendForbidden
        ) return

        val sequence = ++localMessageSequence
        val localId = "$LOCAL_MESSAGE_PREFIX$sequence"
        val clientMessageId = generateUuidV4()
        val pending = ChatMessageUi(
            id = localId,
            body = body,
            isMine = true,
            formattedTime = "",
            isRead = false,
            deliveryStatus = MessageDeliveryStatus.SENDING,
            clientMessageId = clientMessageId
        )
        _uiState.update { current ->
            current.copy(
                isSending = true,
                draftText = "",
                messages = current.messages + pending
            )
        }
        viewModelScope.launch {
            _effects.send(ChatEffect.ScrollToBottom)
            deliverMessage(convId, localId, body, clientMessageId)
        }
    }

    private fun retryFailedMessage(localId: String) {
        val state = _uiState.value
        val convId = state.conversationId ?: return
        if (
            state.isSending ||
            state.conversationState == ConversationState.CLOSED ||
            state.isBlocked ||
            state.sendForbidden
        ) return
        val target = state.messages.firstOrNull {
            it.id == localId && it.deliveryStatus == MessageDeliveryStatus.FAILED
        } ?: return

        _uiState.update { current ->
            current.copy(
                isSending = true,
                messages = current.messages.map { msg ->
                    if (msg.id == localId) msg.copy(deliveryStatus = MessageDeliveryStatus.SENDING) else msg
                }
            )
        }
        viewModelScope.launch {
            deliverMessage(convId, localId, target.body, target.clientMessageId)
        }
    }

    private suspend fun deliverMessage(
        conversationId: String,
        localId: String,
        body: String,
        clientMessageId: String?
    ) {
        when (val result = repository.sendMessage(conversationId, body, clientMessageId)) {
            is MessagingResult.Success -> {
                val sent = toUi(result.data)
                _uiState.update { current ->
                    val alreadySynced = current.messages.any { it.id == sent.id }
                    val updated = current.messages.mapNotNull { msg ->
                        when {
                            msg.id == localId && alreadySynced -> null
                            msg.id == localId -> sent
                            else -> msg
                        }
                    }.let { list ->
                        if (list.any { it.id == sent.id }) list else list + sent
                    }
                    current.copy(
                        isSending = false,
                        messages = updated
                    )
                }
                _effects.send(ChatEffect.ScrollToBottom)
            }
            is MessagingResult.Failure -> {
                when (result.error) {
                    MessagingError.ContactInfoNotAllowed -> {
                        _uiState.update { current ->
                            current.copy(
                                isSending = false,
                                draftText = current.draftText.ifBlank { body },
                                messages = current.messages.filterNot { it.id == localId }
                            )
                        }
                        _effects.send(ChatEffect.ContactInfoRejected)
                    }
                    MessagingError.UserBlocked -> {
                        _uiState.update { current ->
                            current.copy(
                                isSending = false,
                                isBlocked = true,
                                isBlockedByMe = false,
                                messages = current.messages.map { msg ->
                                    if (msg.id == localId) msg.copy(deliveryStatus = MessageDeliveryStatus.FAILED) else msg
                                }
                            )
                        }
                    }
                    MessagingError.Forbidden -> {
                        _uiState.update { current ->
                            current.copy(
                                isSending = false,
                                sendForbidden = true,
                                messages = current.messages.map { msg ->
                                    if (msg.id == localId) msg.copy(deliveryStatus = MessageDeliveryStatus.FAILED) else msg
                                }
                            )
                        }
                    }
                    else -> {
                        _uiState.update { current ->
                            current.copy(
                                isSending = false,
                                messages = current.messages.map { msg ->
                                    if (msg.id == localId) msg.copy(deliveryStatus = MessageDeliveryStatus.FAILED) else msg
                                }
                            )
                        }
                        _effects.send(ChatEffect.SendFailed)
                    }
                }
            }
        }
    }

    private fun startChatStream(conversationId: String) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            repository.observeChatStream().collect { signal ->
                when (signal) {
                    ChatStreamSignal.Connected -> {
                        refreshConversationAndBlockState(conversationId)
                        requestSync(conversationId)
                    }
                    is ChatStreamSignal.MessageCreated -> {
                        if (signal.conversationId == conversationId) {
                            requestSync(conversationId)
                        }
                    }
                    is ChatStreamSignal.ConversationClosed -> {
                        if (signal.conversationId == conversationId) {
                            _uiState.update { it.copy(conversationState = ConversationState.CLOSED) }
                        }
                    }
                    is ChatStreamSignal.UserBlocked -> {
                        val counterpartId = _uiState.value.counterpartAccountId
                        val matches = signal.conversationId == conversationId ||
                            (signal.accountId != null && signal.accountId == counterpartId) ||
                            (signal.conversationId == null && signal.accountId == null)
                        if (matches) {
                            _uiState.update { it.copy(isBlocked = true) }
                            refreshConversationAndBlockState(conversationId)
                        }
                    }
                    is ChatStreamSignal.UserUnblocked -> {
                        val counterpartId = _uiState.value.counterpartAccountId
                        val matches = signal.conversationId == conversationId ||
                            (signal.accountId != null && signal.accountId == counterpartId) ||
                            (signal.conversationId == null && signal.accountId == null)
                        if (matches) {
                            refreshConversationAndBlockState(conversationId)
                        }
                    }
                }
            }
        }
    }

    private suspend fun applyConversationMetadata(conversation: Conversation) {
        val currentUserId = sessionManager.currentUser.value?.id
        val counterpartId = when {
            currentUserId == conversation.customerId -> conversation.providerId
            currentUserId == conversation.providerId -> conversation.customerId
            else -> _uiState.value.counterpartAccountId
        }
        val blockedByMe = if (conversation.isBlocked && !counterpartId.isNullOrBlank()) {
            when (val blocks = repository.getBlockedUsers()) {
                is MessagingResult.Success -> blocks.data.any { it.blockedAccountId == counterpartId }
                is MessagingResult.Failure -> _uiState.value.isBlockedByMe
            }
        } else {
            false
        }
        _uiState.update {
            it.copy(
                conversationId = conversation.id,
                counterpartAccountId = counterpartId ?: it.counterpartAccountId,
                conversationState = conversation.state,
                isBlocked = conversation.isBlocked,
                isBlockedByMe = blockedByMe,
                isPreBooking = conversation.bookingId.isNullOrBlank(),
                title = conversation.counterpartName ?: it.title
            )
        }
    }

    private suspend fun refreshConversationAndBlockState(conversationId: String) {
        when (val conv = repository.getConversation(conversationId)) {
            is MessagingResult.Success -> applyConversationMetadata(conv.data)
            is MessagingResult.Failure -> Unit
        }
    }

    private fun blockCounterpart(reason: BlockReasonCategory) {
        val state = _uiState.value
        val counterpartId = state.counterpartAccountId ?: return
        if (state.isMutatingConversation) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingConversation = true) }
            when (repository.blockUser(counterpartId, reason)) {
                is MessagingResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingConversation = false,
                            isBlocked = true,
                            isBlockedByMe = true
                        )
                    }
                }
                is MessagingResult.Failure -> {
                    _uiState.update { it.copy(isMutatingConversation = false) }
                    _effects.send(ChatEffect.ActionFailed)
                }
            }
        }
    }

    private fun unblockCounterpart() {
        val state = _uiState.value
        val counterpartId = state.counterpartAccountId ?: return
        val conversationId = state.conversationId ?: return
        if (state.isMutatingConversation) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingConversation = true) }
            when (repository.unblockUser(counterpartId)) {
                is MessagingResult.Success -> {
                    _uiState.update { it.copy(isMutatingConversation = false, isBlockedByMe = false) }
                    refreshConversationAndBlockState(conversationId)
                }
                is MessagingResult.Failure -> {
                    _uiState.update { it.copy(isMutatingConversation = false) }
                    _effects.send(ChatEffect.ActionFailed)
                }
            }
        }
    }

    private fun closeActiveConversation() {
        val state = _uiState.value
        val conversationId = state.conversationId ?: return
        if (state.isMutatingConversation || state.conversationState == ConversationState.CLOSED) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingConversation = true) }
            when (repository.closeConversation(conversationId)) {
                is MessagingResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingConversation = false,
                            conversationState = ConversationState.CLOSED
                        )
                    }
                }
                is MessagingResult.Failure -> {
                    _uiState.update { it.copy(isMutatingConversation = false) }
                    _effects.send(ChatEffect.ActionFailed)
                }
            }
        }
    }

    // The screen owns this coroutine through repeatOnLifecycle; leaving/backgrounding cancels it.
    suspend fun pollMessagesWhileVisible() {
        while (currentCoroutineContext().isActive) {
            delay(2_000)
            val state = _uiState.value
            val conversationId = state.conversationId ?: continue
            if (state.isLoading || syncJob?.isActive == true || !syncMutex.tryLock()) continue
            try {
                syncLatestMessages(conversationId, scrollToBottom = false)
            } finally {
                syncMutex.unlock()
            }
        }
    }

    private fun requestSync(conversationId: String) {
        val currentJob = syncJob
        if (currentJob?.isActive == true) {
            syncPending = true
            return
        }
        syncPending = false
        syncJob = viewModelScope.launch {
            syncMutex.withLock {
                do {
                    syncPending = false
                    syncLatestMessages(conversationId)
                } while (syncPending)
            }
        }
    }

    private suspend fun syncLatestMessages(conversationId: String, scrollToBottom: Boolean = true) {
        when (val result = repository.loadMessages(conversationId, page = 0, size = PAGE_SIZE)) {
            is MessagingResult.Success -> {
                val incoming = result.data.items.sortedBy { it.sentAt }.map(::toUi)
                val existingIdsBefore = _uiState.value.messages
                    .asSequence()
                    .filterNot { it.id.startsWith(LOCAL_MESSAGE_PREFIX) }
                    .map { it.id }
                    .toSet()
                val addedNew = incoming.any { it.id !in existingIdsBefore }
                _uiState.update { state ->
                    val localPending = state.messages.filter { it.id.startsWith(LOCAL_MESSAGE_PREFIX) }
                    val byId = state.messages
                        .filterNot { it.id.startsWith(LOCAL_MESSAGE_PREFIX) }
                        .associateBy { it.id }
                        .toMutableMap()
                    incoming.forEach { msg ->
                        byId[msg.id] = msg
                    }
                    val merged = byId.values.toList() + localPending
                    if (merged == state.messages) state else state.copy(messages = merged)
                }
                if (addedNew) {
                    if (scrollToBottom) _effects.send(ChatEffect.ScrollToBottom)
                    markAsRead(conversationId)
                }
            }
            is MessagingResult.Failure -> Unit
        }
    }

    private fun markAsRead(conversationId: String) {
        viewModelScope.launch {
            repository.markConversationRead(conversationId)
        }
    }

    private fun toUi(message: ChatMessage): ChatMessageUi {
        val currentUserId = sessionManager.currentUser.value?.id
        return ChatMessageUi(
            id = message.id,
            body = message.body,
            isMine = currentUserId != null && message.senderAccountId == currentUserId,
            formattedTime = formatMessageClockTime(message.sentAt),
            isRead = message.readAt != null
        )
    }

    override fun onCleared() {
        streamJob?.cancel()
        syncJob?.cancel()
        super.onCleared()
    }
}

private fun generateUuidV4(): String {
    val bytes = Random.nextBytes(16)
    bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x40).toByte()
    bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
    val hex = "0123456789abcdef"
    return buildString(36) {
        bytes.forEachIndexed { index, byte ->
            if (index == 4 || index == 6||  index == 8 || index == 10) append('-')
            val value = byte.toInt() and 0xFF
            append(hex[value ushr 4])
            append(hex[value and 0x0F])
        }
    }
}
internal fun formatMessageClockTime(instant: Instant): String =
    if (instant == Instant.DISTANT_PAST) "" else formatLocalMessageTime(instant)

private const val PAGE_SIZE = 50
private const val MAX_MESSAGE_LENGTH = 4_000
private const val LOCAL_MESSAGE_PREFIX = "local-"
