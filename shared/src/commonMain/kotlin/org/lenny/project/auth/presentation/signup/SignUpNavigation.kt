package org.lenny.project.auth.presentation.signup

import androidx.compose.runtime.staticCompositionLocalOf
import org.lenny.project.auth.domain.model.SignUpResult

sealed interface SignUpNavigation {
    data object Login : SignUpNavigation
    data class Registered(val result: SignUpResult.Success) : SignUpNavigation
}

internal val LocalSignUpNavigator = staticCompositionLocalOf<(SignUpNavigation) -> Unit> {
    error("SignUpScreen requires a signup navigator")
}
