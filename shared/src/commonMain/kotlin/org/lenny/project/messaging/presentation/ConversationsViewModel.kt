package org.lenny.project.messaging.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val lastActivityAt: String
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

    init {
        load(isRefresh = false)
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
        viewModelScope.launch {
            _uiState.update { state ->
                if (isRefresh) state.copy(isRefreshing = true, error = null)
                else state.copy(isLoading = true, error = null)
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
        val providerBookings = runCatching { jobsRepository?.getProviderBookings().orEmpty() }.getOrDefault(emptyList())
        val customerBookings = runCatching { jobsRepository?.getCustomerBookings().orEmpty() }.getOrDefault(emptyList())
        val providerBookingsById = providerBookings.associateBy { it.id }
        val customerBookingsById = customerBookings.associateBy { it.id }

        return conversations.map { conv ->
            val isCustomer = conv.customerId == currentUserId
            val counterpartId = if (isCustomer) conv.providerId else conv.customerId
            val resolvedName = conv.counterpartName
                ?: if (isCustomer) {
                    conv.bookingId?.let { customerBookingsById[it]?.title }?.takeIf { it.isNotBlank() }
                } else {
                    conv.bookingId?.let { providerBookingsById[it]?.customerName }?.takeIf { it.isNotBlank() }
                }

            ConversationItemUi(
                id = conv.id,
                counterpartAccountId = counterpartId,
                counterpartName = resolvedName,
                counterpartPhotoUrl = conv.counterpartPhotoUrl,
                state = conv.state,
                lastActivityAt = conv.lastActivityAt.toString()
            )
        }
    }
}
