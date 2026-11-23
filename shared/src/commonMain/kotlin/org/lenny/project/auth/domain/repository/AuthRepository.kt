package org.lenny.project.auth.domain.repository

import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.auth.domain.model.EmailVerificationError
import org.lenny.project.auth.domain.model.EmailVerificationResult
import org.lenny.project.auth.domain.model.PhoneCodeResult
import org.lenny.project.auth.domain.model.PhoneAuthenticationResult
import org.lenny.project.auth.domain.model.PhoneVerificationResult
import org.lenny.project.auth.domain.model.PhoneAuthError
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.model.User

interface AuthRepository {
    suspend fun requestPhoneCode(
        phone: String,
        isSignUp: Boolean,
        requestedRole: AccountRole?
    ): PhoneCodeResult

    suspend fun verifyPhoneCode(
        challengeId: String,
        code: String
    ): PhoneVerificationResult

    suspend fun registerWithVerifiedPhone(
        verificationToken: String,
        role: AccountRole
    ): LoginResult

    suspend fun loginWithVerifiedPhone(
        verificationToken: String
    ): LoginResult

    suspend fun authenticateWithPhone(
        challengeId: String,
        code: String
    ): PhoneAuthenticationResult

    suspend fun signUpCustomer(email: String, password: String): SignUpResult

    suspend fun signUpServiceProvider(email: String, password: String): SignUpResult

    suspend fun login(email: String, password: String): LoginResult
    suspend fun loginWithGoogle(
        idToken: String,
        requestedRole: AccountRole? = null
    ): LoginResult
    suspend fun restoreSession(): User?
    suspend fun saveVerifiedSession(user: User, session: AuthSession): Unit =
        error("Saving a verified email session is unavailable")

    suspend fun verifyEmailCode(email: String, code: String): EmailVerificationResult<ContactVerification> =
        EmailVerificationResult.Failure(EmailVerificationError.UNAVAILABLE)

    suspend fun resendEmailCode(email: String): EmailVerificationResult<Unit> =
        EmailVerificationResult.Failure(EmailVerificationError.UNAVAILABLE)
}
