package org.lenny.project.support.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.support.domain.SupportAttachmentDraft
import org.lenny.project.support.domain.SupportFailure
import org.lenny.project.support.domain.SupportRepository
import org.lenny.project.support.domain.SupportRequestDetail
import org.lenny.project.support.domain.SupportRequestStatus
import org.lenny.project.support.domain.SupportResult

data class SupportRequestDetailUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val detail: SupportRequestDetail? = null,
    val failure: SupportFailure? = null,
    val replyText: String = "",
    val replyAttachments: List<SupportAttachmentDraft> = emptyList(),
    val isSendingReply: Boolean = false,
    val replyValidationError: Boolean = false,
    val replyFailure: SupportFailure? = null
) {
    val canSubmitAdditionalInfo: Boolean
        get() {
            val status = detail?.status ?: return false
            return status == SupportRequestStatus.NEEDS_INFO ||
                status == SupportRequestStatus.OPEN ||
                status == SupportRequestStatus.IN_REVIEW
        }

    val isResolvedOrClosed: Boolean
        get() {
            val status = detail?.status ?: return false
            return status == SupportRequestStatus.RESOLVED || status == SupportRequestStatus.CLOSED
        }
}

sealed interface SupportRequestDetailUiEvent {
    data object OnRefresh : SupportRequestDetailUiEvent
    data class OnReplyTextChanged(val text: String) : SupportRequestDetailUiEvent
    data class OnAddReplyAttachment(val attachment: SupportAttachmentDraft) : SupportRequestDetailUiEvent
    data class OnRemoveReplyAttachment(val attachmentId: String) : SupportRequestDetailUiEvent
    data object OnSendReply : SupportRequestDetailUiEvent
}

class SupportRequestDetailViewModel(
    private val requestId: String,
    private val repository: SupportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupportRequestDetailUiState())
    val uiState: StateFlow<SupportRequestDetailUiState> = _uiState.asStateFlow()

    init {
        load(isRefresh = false)
    }

    fun onEvent(event: SupportRequestDetailUiEvent) {
        when (event) {
            SupportRequestDetailUiEvent.OnRefresh -> load(isRefresh = true)
            is SupportRequestDetailUiEvent.OnReplyTextChanged -> {
                _uiState.update {
                    it.copy(
                        replyText = event.text.take(MAX_SUPPORT_DESCRIPTION_LENGTH),
                        replyValidationError = false,
                        replyFailure = null
                    )
                }
            }
            is SupportRequestDetailUiEvent.OnAddReplyAttachment -> {
                _uiState.update { state ->
                    if (state.replyAttachments.size >= MAX_SUPPORT_ATTACHMENTS) state
                    else state.copy(
                        replyAttachments = state.replyAttachments + event.attachment,
                        replyValidationError = false,
                        replyFailure = null
                    )
                }
            }
            is SupportRequestDetailUiEvent.OnRemoveReplyAttachment -> {
                _uiState.update { state ->
                    state.copy(replyAttachments = state.replyAttachments.filterNot { it.id == event.attachmentId })
                }
            }
            SupportRequestDetailUiEvent.OnSendReply -> sendReply()
        }
    }

    private fun load(isRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, failure = null)
                else it.copy(isLoading = true, failure = null)
            }
            when (val result = repository.getRequestDetail(requestId)) {
                is SupportResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        detail = result.value,
                        failure = null
                    )
                }
                is SupportResult.Failure -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        failure = result.reason
                    )
                }
            }
        }
    }

    private fun sendReply() {
        val state = _uiState.value
        if (state.isSendingReply) return
        if (state.replyText.isBlank() && state.replyAttachments.isEmpty()) {
            _uiState.update { it.copy(replyValidationError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingReply = true, replyValidationError = false, replyFailure = null) }
            when (val result = repository.submitAdditionalInfo(requestId, state.replyText, state.replyAttachments)) {
                is SupportResult.Success -> _uiState.update {
                    it.copy(
                        isSendingReply = false,
                        detail = result.value,
                        replyText = "",
                        replyAttachments = emptyList(),
                        replyFailure = null
                    )
                }
                is SupportResult.Failure -> _uiState.update {
                    it.copy(
                        isSendingReply = false,
                        replyFailure = result.reason
                    )
                }
            }
        }
    }
}
