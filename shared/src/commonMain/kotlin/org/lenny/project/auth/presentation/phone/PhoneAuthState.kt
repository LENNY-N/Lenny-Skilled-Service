package org.lenny.project.auth.presentation.phone

import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.PhoneAuthChallenge
import org.lenny.project.auth.domain.model.PhoneAuthError

data class PhoneAuthState(
    val phone: String = "",
    val code: String = "",
    val challenge: PhoneAuthChallenge? = null,
    val requestedRole: AccountRole? = null,
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val resendSeconds: Int = 0,
    val retryAtMillis: Long? = null,
    val isChallengeInvalid: Boolean = false,
    val isExpired: Boolean = false,
    val error: PhoneAuthError? = null
) {
    val isLocked: Boolean get() = isLoading || isAuthenticated
    val fullPhoneNumber: String get() = "+251$phone"
    val canResend: Boolean get() = challenge != null && resendSeconds == 0 && !isLocked
}

sealed interface PhoneAuthEvent {
    data class PhoneChanged(val phone: String) : PhoneAuthEvent
    data class CodeChanged(val code: String) : PhoneAuthEvent
    data class SendCode(val role: AccountRole? = null) : PhoneAuthEvent
    data object Verify : PhoneAuthEvent
    data object Resend : PhoneAuthEvent
    data object ChangeNumber : PhoneAuthEvent
}
