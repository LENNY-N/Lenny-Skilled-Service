package org.lenny.project.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.setup.domain.repository.ProviderSetupRepository
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.PhoneAuthenticationResult
import org.lenny.project.auth.domain.model.PhoneCodeResult
import org.lenny.project.auth.domain.model.PhoneVerificationResult
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.presentation.login.LoginViewModel
import org.lenny.project.auth.presentation.signup.SignUpViewModel

@Composable
internal fun CatalogSignUpPreview(content: @Composable () -> Unit) {
    val context = remember {
        koinApplication {
            modules(module {
                single<AuthRepository> { CatalogAuthRepository }
                single<SessionManager> { CatalogProviderSessionManager() }
                single<ProviderSetupRepository> { CatalogProviderSetupRepository(ProviderSetupStep.PROFILE) }
                viewModelOf(::ProviderSetupViewModel)
                viewModelOf(::SignUpViewModel)
                viewModelOf(::LoginViewModel)
            })
        }
    }
    DisposableEffect(context) {
        onDispose { context.close() }
    }
    KoinIsolatedContext(context = context, content = content)
}

private object CatalogAuthRepository : AuthRepository {
    override suspend fun loginWithGoogle(idToken: String, requestedRole: AccountRole?): LoginResult =
        LoginResult.Failure.UNEXPECTED_ERROR

    override suspend fun requestPhoneCode(
        phone: String,
        isSignUp: Boolean,
        requestedRole: AccountRole?
    ): PhoneCodeResult {
        TODO("Not yet implemented")
    }

    override suspend fun verifyPhoneCode(
        challengeId: String,
        code: String
    ): PhoneVerificationResult {
        TODO("Not yet implemented")
    }

    override suspend fun registerWithVerifiedPhone(
        verificationToken: String,
        role: AccountRole
    ): LoginResult {
        TODO("Not yet implemented")
    }

    override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult {
        TODO("Not yet implemented")
    }

    override suspend fun authenticateWithPhone(
        challengeId: String,
        code: String
    ): PhoneAuthenticationResult {
        TODO("Not yet implemented")
    }

    override suspend fun signUpCustomer(email: String, password: String): SignUpResult =
        previewRegistration(email, AccountRole.CUSTOMER)
    override suspend fun restoreSession(): User? = null
    override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult =
        previewRegistration(email, AccountRole.SERVICE_PROVIDER)

    override suspend fun login(email: String, password: String): LoginResult =
        LoginResult.Success(
            user = User("catalog-preview", email, AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER)),
            session = AuthSession(
                tokenType = "Bearer",
                accessToken = "",
                accessTokenExpiresAt = "",
                refreshToken = "",
                refreshTokenExpiresAt = ""
            )
        )

    private fun previewRegistration(email: String, role: AccountRole): SignUpResult.Success =
        SignUpResult.Success(
            user = User("catalog-preview", email, AccountStatus.ACTIVE, setOf(role)),
            session = AuthSession(
                tokenType = "Bearer",
                accessToken = "",
                accessTokenExpiresAt = "",
                refreshToken = "",
                refreshTokenExpiresAt = ""
            )
        )
}
