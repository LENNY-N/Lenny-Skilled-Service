package org.lenny.project.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.content.TextContent
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.test.*
import org.lenny.project.auth.core.session.*
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.repository.AuthRepositoryImpl
import org.lenny.project.auth.domain.model.*
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.presentation.google.GoogleSignInError
import org.lenny.project.auth.presentation.login.LoginViewModel
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class GoogleAuthTest {
    private val response = """{"tokenType":"Bearer","accessToken":"lenny-access","accessTokenExpiresAt":"2030-01-01T00:00:00Z","refreshToken":"lenny-refresh","refreshTokenExpiresAt":"2031-01-01T00:00:00Z","user":{"id":"account","email":"a@example.com","roles":["CUSTOMER"],"status":"ACTIVE"}}"""

    @Test fun exchangesTokenWithoutBearerOrOptionalFieldsAndPersistsLennySession() = runTest {
        val storage = GoogleMemoryStorage()
        val session = SessionManagerImpl(storage)
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/auth/google", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
            val body = (request.body as TextContent).text
            assertTrue(body.contains("google-token"))
            assertFalse(body.contains("phone"))
            assertFalse(body.contains("requestedRole"))
            respond(response, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } }
        try {
            val result = AuthRepositoryImpl(Service(client, session), session).loginWithGoogle("google-token", null)
            assertIs<LoginResult.Success>(result)
            assertEquals("lenny-access", storage.savedSession?.accessToken)
            assertEquals("lenny-refresh", storage.savedSession?.refreshToken)
            assertEquals("a@example.com", session.currentUser.value?.email)
            assertNull(session.currentUser.value?.fullName)
        } finally { client.close() }
    }

    @Test fun blankTokenDoesNotReachBackendAndFailedPersistenceDoesNotSucceed() = runTest {
        var calls = 0
        val storage = GoogleMemoryStorage().apply { fail = true }
        val session = SessionManagerImpl(storage)
        val client = HttpClient(MockEngine {
            calls++
            respond(response, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } }
        try {
            val repo = AuthRepositoryImpl(Service(client, session), session)
            assertEquals(LoginResult.Failure.INVALID_INPUT, repo.loginWithGoogle(" ", null))
            assertEquals(0, calls)
            assertEquals(LoginResult.Failure.UNEXPECTED_ERROR, repo.loginWithGoogle("google-token", AccountRole.CUSTOMER))
            assertNull(session.currentUser.value)
        } finally { client.close() }
    }

    @Test fun diagnosticsDistinguishFailuresWithoutLoggingResponseSecrets() = runTest {
        for ((body, expectedStage) in listOf(
            """{"accessToken":"sensitive-response-token"}""" to "response_decode",
            response.replace("ACTIVE", "UNKNOWN_STATUS") to "user_mapping",
            response to "session_save"
        )) {
            val logs = mutableListOf<String>()
            val session = SessionManagerImpl(GoogleMemoryStorage().apply { fail = true })
            val client = HttpClient(MockEngine {
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }) { install(ContentNegotiation) { json() } }
            try {
                val repo = AuthRepositoryImpl(Service(client, session), session, logs::add)
                assertEquals(LoginResult.Failure.UNEXPECTED_ERROR, repo.loginWithGoogle("sensitive-google-token", null))
                assertTrue(logs.any { "stage=$expectedStage" in it })
                assertTrue(logs.none { "sensitive" in it || "a@example.com" in it || "lenny-access" in it })
            } finally { client.close() }
        }
    }

    @Test fun backendRejectionReportsStatusAndUuidWithoutRawErrorBody() = runTest {
        val logs = mutableListOf<String>()
        val session = SessionManagerImpl(GoogleMemoryStorage())
        val client = HttpClient(MockEngine {
            respond("""{"code":"sensitive-google-token","detail":"a@example.com","requestId":"12345678-1234-1234-1234-123456789abc"}""",
                HttpStatusCode.InternalServerError, headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } }
        try {
            val repo = AuthRepositoryImpl(Service(client, session), session, logs::add)
            assertEquals(LoginResult.Failure.UNEXPECTED_ERROR, repo.loginWithGoogle("sensitive-google-token", null))
            assertTrue(logs.any { "HTTP 500" in it })
            assertTrue(logs.any { "requestId=12345678-1234-1234-1234-123456789abc" in it })
            assertTrue(logs.none { "sensitive" in it || "a@example.com" in it })
            assertNull(session.currentUser.value)
        } finally { client.close() }
    }

    @Test fun cancellationUnlocksPickerAndDuplicateTokenCallbacksAreIgnored() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var calls = 0
        val gate = CompletableDeferred<LoginResult>()
        val repo = object : AuthRepository {
            override suspend fun loginWithGoogle(idToken: String, requestedRole: AccountRole?): LoginResult { calls++; return gate.await() }
            override suspend fun login(email: String, password: String): LoginResult = error("unused")
            override suspend fun signUpCustomer(email: String, password: String): SignUpResult = error("unused")
            override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult = error("unused")
            override suspend fun restoreSession(): User? = null
            override suspend fun requestPhoneCode(phone: String, isSignUp: Boolean, requestedRole: AccountRole?): PhoneCodeResult = error("unused")
            override suspend fun verifyPhoneCode(challengeId: String, code: String): PhoneVerificationResult = error("unused")
            override suspend fun registerWithVerifiedPhone(verificationToken: String, role: AccountRole): LoginResult = error("unused")
            override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult = error("unused")
            override suspend fun authenticateWithPhone(challengeId: String, code: String): PhoneAuthenticationResult = error("unused")
        }
        val vm = LoginViewModel(repo)
        try {
            assertTrue(vm.beginGoogleSignIn())
            assertFalse(vm.beginGoogleSignIn())
            vm.cancelGoogleSignIn()
            assertFalse(vm.state.value.isInteractionLocked)
            assertNull(vm.state.value.googleError)
            assertTrue(vm.beginGoogleSignIn())
            vm.loginWithGoogle("token")
            vm.loginWithGoogle("token")
            runCurrent()
            assertEquals(1, calls)
            gate.complete(LoginResult.Failure.NETWORK_FAILURE)
            advanceUntilIdle()
            assertFalse(vm.state.value.isInteractionLocked)
            assertNotNull(vm.state.value.googleError)
        } finally { vm.viewModelScope.cancel(); Dispatchers.resetMain() }
    }

    @Test fun conflictMapsToAccountExistsWithDifferentCredential() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(GoogleMemoryStorage())
        val client = HttpClient(MockEngine {
            respond(
                """{"code":"auth.email_already_registered","detail":"Email already registered"}""",
                HttpStatusCode.Conflict,
                headersOf(HttpHeaders.ContentType, "application/json")
            )
        }) { install(ContentNegotiation) { json() } }
        val repo = AuthRepositoryImpl(Service(client, session), session)
        val fakeRepo = object : AuthRepository {
            override suspend fun loginWithGoogle(idToken: String, requestedRole: AccountRole?): LoginResult =
                LoginResult.Failure.CONTACT_ALREADY_REGISTERED
            override suspend fun login(email: String, password: String): LoginResult = error("unused")
            override suspend fun signUpCustomer(email: String, password: String): SignUpResult = error("unused")
            override suspend fun signUpServiceProvider(email: String, password: String): SignUpResult = error("unused")
            override suspend fun restoreSession(): User? = null
            override suspend fun requestPhoneCode(phone: String, isSignUp: Boolean, requestedRole: AccountRole?): PhoneCodeResult = error("unused")
            override suspend fun verifyPhoneCode(challengeId: String, code: String): PhoneVerificationResult = error("unused")
            override suspend fun registerWithVerifiedPhone(verificationToken: String, role: AccountRole): LoginResult = error("unused")
            override suspend fun loginWithVerifiedPhone(verificationToken: String): LoginResult = error("unused")
            override suspend fun authenticateWithPhone(challengeId: String, code: String): PhoneAuthenticationResult = error("unused")
        }
        val loginVm = LoginViewModel(fakeRepo)
        val signUpVm = SignUpViewModel(fakeRepo)
        try {
            assertEquals(LoginResult.Failure.CONTACT_ALREADY_REGISTERED, repo.loginWithGoogle("google-token", null))

            assertTrue(loginVm.beginGoogleSignIn())
            loginVm.loginWithGoogle("google-token")
            advanceUntilIdle()
            assertEquals(GoogleSignInError.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL, loginVm.state.value.googleError)

            assertTrue(signUpVm.beginGoogleSignIn())
            signUpVm.loginWithGoogle("google-token", AccountRole.CUSTOMER)
            advanceUntilIdle()
            assertEquals(GoogleSignInError.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL, signUpVm.state.value.googleError)
        } finally {
            loginVm.viewModelScope.cancel()
            signUpVm.viewModelScope.cancel()
            Dispatchers.resetMain()
            client.close()
        }
    }

    @Test fun notFoundMapsToAccountNotFoundAndUnauthorizedMapsToBackend() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = SessionManagerImpl(GoogleMemoryStorage())
        var nextStatus = HttpStatusCode.NotFound
        var nextCode = "auth.account_not_found"
        val client = HttpClient(MockEngine {
            respond(
                """{"code":"$nextCode","detail":"Error"}""",
                nextStatus,
                headersOf(HttpHeaders.ContentType, "application/json")
            )
        }) { install(ContentNegotiation) { json() } }
        val repo = AuthRepositoryImpl(Service(client, session), session)
        val loginVm = LoginViewModel(repo)
        try {
            assertEquals(LoginResult.Failure.ACCOUNT_NOT_FOUND, repo.loginWithGoogle("google-token", null))

            assertTrue(loginVm.beginGoogleSignIn())
            loginVm.loginWithGoogle("google-token")
            advanceUntilIdle()
            assertEquals(GoogleSignInError.ACCOUNT_NOT_FOUND, loginVm.state.value.googleError)

            nextStatus = HttpStatusCode.Unauthorized
            nextCode = "auth.invalid_credentials"
            assertEquals(LoginResult.Failure.INVALID_CREDENTIALS, repo.loginWithGoogle("google-token", null))
            assertTrue(loginVm.beginGoogleSignIn())
            loginVm.loginWithGoogle("google-token")
            advanceUntilIdle()
            assertEquals(GoogleSignInError.BACKEND, loginVm.state.value.googleError)
        } finally {
            loginVm.viewModelScope.cancel()
            Dispatchers.resetMain()
            client.close()
        }
    }
}

private class GoogleMemoryStorage : SecureTokenStorage {
    var savedSession: AuthSession? = null
    var savedUser: User? = null
    var fail = false
    override suspend fun saveSession(session: AuthSession, user: User) {
        check(!fail)
        this.savedSession = session
        this.savedUser = user
    }
    override suspend fun getSession(): AuthSession? = savedSession
    override suspend fun getUser(): User? = savedUser
    override suspend fun clearSession() { savedSession = null; savedUser = null }
}
