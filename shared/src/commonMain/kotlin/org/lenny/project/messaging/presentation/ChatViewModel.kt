package org.lenny.project.messaging.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.messaging.domain.ChatMessage
import org.lenny.project.messaging.domain.ChatStreamSignal
import org.lenny.project.messaging.domain.ConversationState
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.messaging.domain.OpenConversationParams
import kotlin.time.Instant

data class ChatMessageUi(
    val id: String,
    val body: String,
    val isMine: Boolean,
    val formattedTime: String,
    val isRead: Boolean
)

data class ChatUiState(
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val conversationId: String? = null,
    val title: String? = null,
    val conversationState: ConversationState = ConversationState.ACTIVE,
    val messages: List<ChatMessageUi> = emptyList(),
    val draftText: String = "",
    val error: MessagingError? = null
)

sealed interface ChatUiEvent {
    data class DraftChanged(val text: String) : ChatUiEvent
    data object SendMessage : ChatUiEvent
    data object LoadOlderMessages : ChatUiEvent
    data object Retry : ChatUiEvent
}

sealed interface ChatEffect {
    data object SendFailed : ChatEffect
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
            ChatUiEvent.LoadOlderMessages -> loadOlderMessages()
            ChatUiEvent.Retry -> initializeChat()
        }
    }

    private fun initializeChat() {
        streamJob?.cancel()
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
                        _uiState.update {
                            it.copy(
                                conversationId = opened.data.id,
                                conversationState = opened.data.state,
                                title = opened.data.counterpartName ?: it.title
                            )
                        }
                        opened.data.id
                    }
                    is MessagingResult.Failure -> {
                        _uiState.update { it.copy(isLoading = false, error = opened.error) }
                        return@launch
                    }
                }
            }

            if (args.conversationId != null) {
                when (val conv = repository.getConversation(conversationId)) {
                    is MessagingResult.Success -> {
                        _uiState.update { it.copy(
                            conversationState = conv.data.state,
                            title = conv.data.counterpartName ?: it.title
                        ) }
                    }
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
                    _uiState.update { it.copy(isLoading = false, error = pageResult.error) }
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
        if (body.isEmpty() || state.isSending || state.conversationState == ConversationState.CLOSED) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true) }
            when (val result = repository.sendMessage(convId, body)) {
                is MessagingResult.Success -> {
                    val sent = toUi(result.data)
                    _uiState.update { current ->
                        val updated = if (current.messages.any { it.id == sent.id }) {
                            current.messages
                        } else {
                            current.messages + sent
                        }
                        current.copy(
                            isSending = false,
                            draftText = "",
                            messages = updated
                        )
                    }
                    _effects.send(ChatEffect.ScrollToBottom)
                }
                is MessagingResult.Failure -> {
                    _uiState.update { it.copy(isSending = false) }
                    _effects.send(ChatEffect.SendFailed)
                }
            }
        }
    }

    private fun startChatStream(conversationId: String) {
        streamJob?.cancel()
        var isInitialConnect = true
        streamJob = viewModelScope.launch {
            repository.observeChatStream().collect { signal ->
                when (signal) {
                    ChatStreamSignal.Connected -> {
                        if (isInitialConnect) {
                            isInitialConnect = false
                        } else {
                            syncLatestMessages(conversationId)
                        }
                    }
                    is ChatStreamSignal.MessageCreated -> {
                        if (signal.conversationId == conversationId) {
                            syncLatestMessages(conversationId)
                        }
                    }
                }
            }
        }
    }

    private suspend fun syncLatestMessages(conversationId: String) {
        when (val result = repository.loadMessages(conversationId, page = 0, size = PAGE_SIZE)) {
            is MessagingResult.Success -> {
                val incoming = result.data.items.sortedBy { it.sentAt }.map(::toUi)
                val previousCount = _uiState.value.messages.size
                var addedNew = false
                _uiState.update { state ->
                    val byId = state.messages.associateBy { it.id }.toMutableMap()
                    incoming.forEach { msg ->
                        if (msg.id !in byId) addedNew = true
                        byId[msg.id] = msg
                    }
                    if (byId.size == previousCount && !addedNew) state
                    else state.copy(messages = byId.values.toList())
                }
                if (addedNew) {
                    _effects.send(ChatEffect.ScrollToBottom)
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
        super.onCleared()
    }
}

internal fun formatMessageClockTime(instant: Instant): String =
    if (instant == Instant.DISTANT_PAST) "" else formatLocalMessageTime(instant)

private const val PAGE_SIZE = 50
private const val MAX_MESSAGE_LENGTH = 4_000
