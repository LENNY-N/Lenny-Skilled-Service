package org.lenny.project.auth.presentation.verification

data class VerifyCodeState(
    val code: String = "",
    val secondsRemaining: Int = 45,
    val showError: Boolean = false
) {
    val canResend: Boolean get() = secondsRemaining == 0
}
