package org.lenny.project.auth.presentation.verification

sealed interface VerifyCodeEvent {
    data class CodeChanged(val code: String) : VerifyCodeEvent
    data object Verify : VerifyCodeEvent
    data object Resend : VerifyCodeEvent
}
