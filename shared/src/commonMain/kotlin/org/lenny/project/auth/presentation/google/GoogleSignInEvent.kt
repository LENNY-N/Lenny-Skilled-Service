package org.lenny.project.auth.presentation.google

import org.lenny.project.auth.domain.model.AccountRole

sealed interface GoogleSignInEvent {
    data object Clicked : GoogleSignInEvent
    class IdTokenReceived(val idToken: String, val requestedRole: AccountRole? = null) : GoogleSignInEvent
    data object Cancelled : GoogleSignInEvent
    data class Failed(val error: GoogleSignInError) : GoogleSignInEvent
    data object ErrorDismissed : GoogleSignInEvent
}
