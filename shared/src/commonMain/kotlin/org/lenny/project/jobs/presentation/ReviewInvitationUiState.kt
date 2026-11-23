package org.lenny.project.jobs.presentation

import org.lenny.project.home.JobDraft
import org.lenny.project.home.Provider

data class ReviewInvitationUiState(
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successRequestId: String? = null
)

sealed interface ReviewInvitationUiEvent {
    data class SubmitInvitation(
        val provider: Provider,
        val draft: JobDraft,
        val message: String
    ) : ReviewInvitationUiEvent
    data object ClearError : ReviewInvitationUiEvent
}
