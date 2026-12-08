package org.lenny.project.auth.presentation.passwordreset

import org.lenny.project.auth.domain.model.PasswordResetError
import org.lenny.project.auth.domain.validation.isValidPasswordResetEmail
import org.lenny.project.auth.domain.validation.isValidResetPassword

enum class PasswordResetStep { EMAIL, OTP, RESET, SUCCESS }
enum class PasswordResetOperation { IDLE, SENDING, RESETTING }

data class ForgotPasswordUiState(
    val step: PasswordResetStep = PasswordResetStep.EMAIL,
    val email: String = "",
    val code: String = "",
    val password: String = "",
    val confirmation: String = "",
    val operation: PasswordResetOperation = PasswordResetOperation.IDLE,
    val showValidationErrors: Boolean = false,
    val error: PasswordResetError? = null,
    val resendSeconds: Int = 0
) {
    val isLoading: Boolean get() = operation != PasswordResetOperation.IDLE
    val emailValid: Boolean get() = isValidPasswordResetEmail(email)
    val codeValid: Boolean get() = code.matches(Regex("[0-9]{6}"))
    val passwordValid: Boolean get() = isValidResetPassword(password)
    val confirmationValid: Boolean get() = confirmation == password && confirmation.isNotEmpty()
    val canResend: Boolean get() = step == PasswordResetStep.OTP && !isLoading && resendSeconds == 0
}

sealed interface ForgotPasswordUiEvent {
    data class EmailChanged(val value: String) : ForgotPasswordUiEvent
    data class CodeChanged(val value: String) : ForgotPasswordUiEvent
    data class PasswordChanged(val value: String) : ForgotPasswordUiEvent
    data class ConfirmationChanged(val value: String) : ForgotPasswordUiEvent
    data object SendCode : ForgotPasswordUiEvent
    data object ResendCode : ForgotPasswordUiEvent
    data object ContinueWithCode : ForgotPasswordUiEvent
    data object ResetPassword : ForgotPasswordUiEvent
    data object ChangeEmail : ForgotPasswordUiEvent
    data object Back : ForgotPasswordUiEvent
    data object ReturnToLogin : ForgotPasswordUiEvent
}

sealed interface ForgotPasswordEffect {
    data object ReturnToLogin : ForgotPasswordEffect
}
