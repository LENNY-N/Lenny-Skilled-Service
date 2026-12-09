package org.lenny.project.messaging.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.messaging.domain.ChatStreamSignal
import org.lenny.project.messaging.domain.Conversation
import org.lenny.project.messaging.domain.ConversationState
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult

data class ConversationItemUi(
    val id: String,
    val counterpartAccountId: String,
    val counterpartName: String?,
    val counterpartPhotoUrl: String?,
    val state: ConversationState,
    val lastActivityAt: String,
    val counterpartPhotoPath: String? = null,
    val isBlocked: Boolean = false
)

data class ConversationsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val conversations: List<ConversationItemUi> = emptyList(),
    val error: MessagingError? = null
)

sealed interface ConversationsUiEvent {
    data object Refresh : ConversationsUiEvent
    data object Retry : ConversationsUiEvent
    data class OpenConversation(val item: ConversationItemUi) : ConversationsUiEvent
}

sealed interface ConversationsEffect {
    data class NavigateToChat(
        val conversationId: String,
        val counterpartName: String?,
        val counterpartPhotoUrl: String?
    ) : ConversationsEffect
}

class ConversationsViewModel(
    private val repository: MessagingRepository,
    private val sessionManager: SessionManager,
    private val jobsRepository: JobsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationsUiState())
    val uiState: StateFlow<ConversationsUiState> = _uiState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ConversationsUiState()
    )

    private val _effects = Channel<ConversationsEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeChatStream().collect { signal ->
                when (signal) {
                    is ChatStreamSignal.MessageCreated,
                    is ChatStreamSignal.ConversationClosed,
                    is ChatStreamSignal.UserBlocked,
                    is ChatStreamSignal.UserUnblocked -> load(isRefresh = true)
                    ChatStreamSignal.Connected -> Unit
                }
            }
        }
    }

    fun onEvent(event: ConversationsUiEvent) {
        when (event) {
            ConversationsUiEvent.Refresh -> load(isRefresh = true)
            ConversationsUiEvent.Retry -> load(isRefresh = false)
            is ConversationsUiEvent.OpenConversation -> {
                viewModelScope.launch {
                    _effects.send(
                        ConversationsEffect.NavigateToChat(
                            conversationId = event.item.id,
                            counterpartName = event.item.counterpartName,
                            counterpartPhotoUrl = event.item.counterpartPhotoUrl
                        )
                    )
                }
            }
        }
    }

    private fun load(isRefresh: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { state ->
                val showRefreshIndicator = isRefresh && !state.isLoading
                state.copy(
                    isLoading = !showRefreshIndicator,
                    isRefreshing = showRefreshIndicator,
                    error = null
                )
            }
            when (val result = repository.loadConversations()) {
                is MessagingResult.Success -> {
                    val items = mapToUi(result.data)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            conversations = items,
                            error = null
                        )
                    }
                }
                is MessagingResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = result.error
                        )
                    }
                }
            }
        }
    }

    private suspend fun mapToUi(conversations: List<Conversation>): List<ConversationItemUi> {
        val currentUserId = sessionManager.currentUser.value?.id.orEmpty()
        val providerBookings = if (conversations.any { it.providerId == currentUserId && it.counterpartName.isNullOrBlank() }) {
            try {
                jobsRepository?.getProviderBookings().orEmpty()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                emptyList()
            }
        } else emptyList()

        val providerBookingsById = providerBookings.associateBy { it.bookingId ?: it.id }

        return conversations.map { conv ->
            val isCustomer = conv.customerId == currentUserId
            val counterpartId = if (isCustomer) conv.providerId else conv.customerId
            val resolvedName = conv.counterpartName?.takeIf { it.isNotBlank() }
                ?: if (isCustomer) {
                    null
                } else {
                    conv.bookingId?.let { providerBookingsById[it]?.customerName }?.takeIf { it.isNotBlank() }
                }

            ConversationItemUi(
                id = conv.id,
                counterpartAccountId = counterpartId,
                counterpartName = resolvedName,
                counterpartPhotoUrl = conv.counterpartPhotoUrl,
                state = conv.state,
                lastActivityAt = conv.lastActivityAt.toString(),
                counterpartPhotoPath = conv.counterpartPhotoPath,
                isBlocked = conv.isBlocked
            )
        }
    }
}
