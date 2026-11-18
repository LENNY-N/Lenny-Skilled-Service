package org.lenny.project.auth.presentation.login

import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.validation.isValidEmail

data class LoginState(
    val email: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val isPhoneAuthRunning: Boolean = false,
    val isGoogleSignInRunning: Boolean = false,
    val googleError: org.lenny.project.auth.presentation.google.GoogleSignInError? = null,
    val showValidationErrors: Boolean = false,
    val failure: LoginResult.Failure? = null,
    val navigation: LoginNavigation? = null
) {
    val isFormValid: Boolean get() = isValidEmail(email) && password.isNotBlank()
    val isInteractionLocked: Boolean get() = isGoogleSignInRunning || isPhoneAuthRunning || isSubmitting || navigation != null
}

sealed interface LoginNavigation {
    data object CreateAccount : LoginNavigation
    data object ForgotPassword : LoginNavigation
    data class Success(val result: LoginResult.Success) : LoginNavigation
}
