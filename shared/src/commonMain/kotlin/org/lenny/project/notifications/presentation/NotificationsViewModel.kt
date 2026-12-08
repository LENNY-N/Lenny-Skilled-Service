package org.lenny.project.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.notifications.domain.InboxNotification
import org.lenny.project.notifications.domain.NotificationsRepository
import org.lenny.project.notifications.domain.NotificationsFailure
import org.lenny.project.notifications.domain.NotificationsResult
import kotlin.time.Clock

enum class NotificationFilter { ALL, UNREAD }

data class NotificationsUiState(
    val notifications: List<InboxNotification> = emptyList(),
    val filter: NotificationFilter = NotificationFilter.ALL,
    val isLoading: Boolean = true,
    val isUpdating: Boolean = false,
    val loadFailure: NotificationsFailure? = null,
    val updateFailure: NotificationsFailure? = null
) {
    val loadFailed: Boolean get() = loadFailure != null
    val updateFailed: Boolean get() = updateFailure != null
    val unreadCount: Int get() = notifications.count { !it.isRead }
    val visibleNotifications: List<InboxNotification> get() = notifications
        .filter { filter == NotificationFilter.ALL || !it.isRead }
        .sortedByDescending { it.createdAt }
}

sealed interface NotificationsUiEvent {
    data class SelectFilter(val filter: NotificationFilter) : NotificationsUiEvent
    data class OpenNotification(val id: String) : NotificationsUiEvent
    data object MarkAllRead : NotificationsUiEvent
    data object Retry : NotificationsUiEvent
    data object Refresh : NotificationsUiEvent
}

sealed interface NotificationsEffect {
    data class Navigate(val notification: InboxNotification) : NotificationsEffect
}

class NotificationsViewModel(private val repository: NotificationsRepository) : ViewModel() {
    private val state = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = state.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationsUiState()
    )
    private val _effects = Channel<NotificationsEffect>(Channel.BUFFERED)
    val effects: Flow<NotificationsEffect> = _effects.receiveAsFlow()
    private var operation: Job? = null
    private var loadVersion = 0

    init { load() }

    fun onEvent(event: NotificationsUiEvent) {
        when (event) {
            is NotificationsUiEvent.SelectFilter -> {
                if (!state.value.isUpdating && state.value.filter != event.filter) {
                    state.update { it.copy(filter = event.filter) }
                    load()
                }
            }
            NotificationsUiEvent.Retry -> load()
            NotificationsUiEvent.Refresh -> if (!state.value.isLoading) load()
            NotificationsUiEvent.MarkAllRead -> markAllRead()
            is NotificationsUiEvent.OpenNotification -> {
                val notification = state.value.notifications.firstOrNull { it.id == event.id } ?: return
                if (!notification.isRead) {
                    markRead(event.id, navigateOnSuccess = true)
                } else if (!state.value.isLoading && !state.value.isUpdating) {
                    _effects.trySend(NotificationsEffect.Navigate(notification))
                }
            }
        }
    }

    private fun load() {
        if (state.value.isUpdating) return
        operation?.cancel()
        val filter = state.value.filter
        val version = ++loadVersion
        state.update { it.copy(isLoading = true, loadFailure = null, updateFailure = null) }
        operation = viewModelScope.launch {
            val result = repository.load(unreadOnly = filter == NotificationFilter.UNREAD)
            if (version != loadVersion) return@launch
            when (result) {
                is NotificationsResult.Success -> state.update {
                    it.copy(notifications = result.value, isLoading = false)
                }
                is NotificationsResult.Failure -> state.update {
                    it.copy(isLoading = false, loadFailure = result.reason)
                }
            }
        }
    }

    private fun markRead(id: String, navigateOnSuccess: Boolean = false) {
        if (state.value.isLoading || state.value.isUpdating) return
        state.update { it.copy(isUpdating = true, updateFailure = null) }
        operation = viewModelScope.launch {
            when (val result = repository.markRead(id)) {
                is NotificationsResult.Success -> {
                    state.update { current ->
                        current.copy(
                            notifications = current.notifications.map { if (it.id == id) result.value else it },
                            isUpdating = false
                        )
                    }
                    if (navigateOnSuccess) {
                        _effects.trySend(NotificationsEffect.Navigate(result.value))
                    }
                }
                is NotificationsResult.Failure -> state.update {
                    it.copy(isUpdating = false, updateFailure = result.reason)
                }
            }
        }
    }

    private fun markAllRead() {
        if (state.value.isLoading || state.value.isUpdating || state.value.unreadCount == 0) return
        state.update { it.copy(isUpdating = true, updateFailure = null) }
        operation = viewModelScope.launch {
            when (val result = repository.markAllRead()) {
                is NotificationsResult.Success -> {
                    val confirmedAt = Clock.System.now()
                    state.update { current ->
                        current.copy(
                            notifications = current.notifications.map { notification ->
                                if (notification.isRead) notification else notification.copy(readAt = confirmedAt)
                            },
                            isUpdating = false
                        )
                    }
                }
                is NotificationsResult.Failure -> state.update {
                    it.copy(isUpdating = false, updateFailure = result.reason)
                }
            }
        }
    }
}
