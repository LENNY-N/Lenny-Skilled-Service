package org.lenny.project.auth.presentation.signup

import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.validation.isValidEmail
import org.lenny.project.auth.domain.validation.isValidSignUpPassword
import org.lenny.project.auth.presentation.verification.VerifyEmailUiState

data class SignUpState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val showErrors: Boolean = false,
    val isSubmitting: Boolean = false,
    val isPhoneAuthRunning: Boolean = false,
    val isGoogleSignInRunning: Boolean = false,
    val googleError: org.lenny.project.auth.presentation.google.GoogleSignInError? = null,
    val failure: SignUpResult.Failure? = null,
    val navigation: SignUpNavigation? = null,
    val emailVerification: VerifyEmailUiState? = null
) {
    val isEmailValid: Boolean get() = isValidEmail(email)
    val isPasswordValid: Boolean get() = isValidSignUpPassword(password)
    val passwordsMatch: Boolean get() = password == confirmPassword
    internal val isFormValid: Boolean get() = isEmailValid && isPasswordValid && passwordsMatch
    internal val isInteractionLocked: Boolean get() = isGoogleSignInRunning || isPhoneAuthRunning || isSubmitting || navigation != null
}
