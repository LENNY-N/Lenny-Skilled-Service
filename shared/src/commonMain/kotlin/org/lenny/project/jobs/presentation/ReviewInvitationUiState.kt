package org.lenny.project.jobs.presentation

import org.lenny.project.home.JobDraft

data class ReviewInvitationUiState(
    val message: String = "",
    val isSubmitting: Boolean = false,
    val error: InvitationError? = null
)

enum class InvitationError { INVALID_REQUEST, SEND_FAILED, PHOTO_UPLOAD_FAILED, CUSTOMER_NOT_ELIGIBLE }

sealed interface ReviewInvitationUiEvent {
    data class Initialize(val message: String) : ReviewInvitationUiEvent
    data class MessageChanged(val message: String) : ReviewInvitationUiEvent
    data object DismissEligibilityDialog : ReviewInvitationUiEvent
    data class SubmitInvitation(val providerId: String, val draft: JobDraft) : ReviewInvitationUiEvent
}

data class InvitationSentEffect(val requestId: String, val message: String)
