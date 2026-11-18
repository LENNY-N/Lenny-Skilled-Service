package org.lenny.project.auth.domain.repository

import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.PhoneCodeResult
import org.lenny.project.auth.domain.model.PhoneAuthenticationResult
import org.lenny.project.auth.domain.model.PhoneAuthError
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.model.User

interface AuthRepository {
    // The deployed API only exposes authenticated contact verification. Keep phone
    // authentication unavailable until public sign-up/login endpoints are supplied.
    suspend fun requestPhoneCode(
        phone: String,
        isSignUp: Boolean,
        requestedRole: AccountRole?
    ): PhoneCodeResult =
        PhoneCodeResult.Failed(
            PhoneAuthError.UNAVAILABLE
        )

    suspend fun authenticateWithPhone(
        challengeId: String,
        code: String
    ): PhoneAuthenticationResult =
        PhoneAuthenticationResult.Failed(
            PhoneAuthError.UNAVAILABLE
        )

    suspend fun signUpCustomer(email: String, password: String): SignUpResult

    suspend fun signUpServiceProvider(email: String, password: String): SignUpResult

    suspend fun login(email: String, password: String): LoginResult
    suspend fun loginWithGoogle(
        idToken: String,
        requestedRole: AccountRole? = null
    ): LoginResult
    suspend fun restoreSession(): User?
}
