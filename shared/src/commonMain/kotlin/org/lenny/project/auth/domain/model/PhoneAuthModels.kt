package org.lenny.project.auth.domain.model

/** Absolute server deadlines, in milliseconds since the Unix epoch. */
data class PhoneAuthChallenge(
    val id: String,
    val expiresAtMillis: Long,
    val resendAvailableAtMillis: Long
)

enum class PhoneAuthError {
    INVALID_PHONE, INVALID_CODE, EXPIRED_CODE, TOO_MANY_ATTEMPTS,
    CONTACT_ALREADY_REGISTERED, ACCOUNT_NOT_FOUND, ACCOUNT_RESTRICTED,
    NETWORK, UNAVAILABLE, UNEXPECTED, MISSING_ROLE
}

sealed interface PhoneCodeResult {
    data class Sent(val challenge: PhoneAuthChallenge) : PhoneCodeResult
    data class Failed(val error: PhoneAuthError, val retryAtMillis: Long? = null) : PhoneCodeResult
}

sealed interface PhoneAuthenticationResult {
    /** The repository must persist the Lenny session before returning this result. */
    data class Authenticated(val result: LoginResult.Success) : PhoneAuthenticationResult
    data class Failed(val error: PhoneAuthError) : PhoneAuthenticationResult
}

sealed interface PhoneVerificationResult {
    data class Verified(val verificationToken: String) : PhoneVerificationResult
    data class Failed(val error: PhoneAuthError) : PhoneVerificationResult
}
