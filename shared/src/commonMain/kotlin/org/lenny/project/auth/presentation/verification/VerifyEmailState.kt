package org.lenny.project.auth.presentation.verification

import org.lenny.project.auth.domain.model.EmailVerificationError

data class VerifyEmailUiState(
    val email: String,
    val code: String = "",
    val secondsRemaining: Int = 0,
    val operation: VerifyEmailOperation? = null,
    val error: EmailVerificationError? = null,
    val verificationRateLimited: Boolean = false,
    val codeRequested: Boolean = false,
    val showSuccessDialog: Boolean = false,
    val sessionSaveFailed: Boolean = false
) {
    val isLoading: Boolean get() = operation != null
    val canResend: Boolean get() = secondsRemaining == 0 && !isLoading && !showSuccessDialog
    val canVerify: Boolean get() = code.length == 6 && !isLoading && !showSuccessDialog &&
        (!verificationRateLimited || secondsRemaining == 0)
}

enum class VerifyEmailOperation { VERIFYING, RESENDING, SAVING_SESSION }

sealed interface VerifyEmailUiEvent {
    data class CodeChanged(val code: String) : VerifyEmailUiEvent
    data object ResendCode : VerifyEmailUiEvent
    data object Verify : VerifyEmailUiEvent
    data object Continue : VerifyEmailUiEvent
    data object Cancel : VerifyEmailUiEvent
}
