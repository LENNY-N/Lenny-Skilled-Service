package org.lenny.project.auth.presentation.phone

import androidx.compose.runtime.Composable
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.domain.model.PhoneAuthError

@Composable
internal fun phoneAuthErrorMessage(error: PhoneAuthError): String = stringResource(
    when (error) {
        PhoneAuthError.INVALID_PHONE -> Res.string.auth_please_enter_a_valid_9_digit_mobile_number_e_g_912345678
        PhoneAuthError.INVALID_CODE -> Res.string.auth_invalid_verification_code_please_try_again
        PhoneAuthError.EXPIRED_CODE -> Res.string.phone_code_expired
        PhoneAuthError.TOO_MANY_ATTEMPTS -> Res.string.phone_too_many_attempts
        PhoneAuthError.CONTACT_ALREADY_REGISTERED -> Res.string.phone_already_registered
        PhoneAuthError.ACCOUNT_NOT_FOUND -> Res.string.phone_account_not_found
        PhoneAuthError.ACCOUNT_RESTRICTED -> Res.string.phone_account_restricted
        PhoneAuthError.NETWORK -> Res.string.login_network_error
        PhoneAuthError.UNAVAILABLE -> Res.string.phone_auth_unavailable
        PhoneAuthError.UNEXPECTED -> Res.string.login_unexpected_error
        PhoneAuthError.MISSING_ROLE -> Res.string.phone_select_role
    }
)
