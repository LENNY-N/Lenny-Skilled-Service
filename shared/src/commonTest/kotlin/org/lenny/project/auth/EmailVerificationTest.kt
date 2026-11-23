package org.lenny.project.auth

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.lenny.project.auth.core.session.SecureTokenStorage
import org.lenny.project.auth.core.session.SessionManagerImpl
import org.lenny.project.auth.data.remote.Routes
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.repository.AuthRepositoryImpl
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.auth.domain.model.EmailVerificationError
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import org.lenny.project.auth.presentation.verification.VerifyEmailUiEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EmailVerificationTest {
    @Test
    fun signupSavesOnlyAfterServerVerificationAndCanRetrySessionPersistence() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val email = "person@example.com"
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
        var verificationRequests = 0
        var resendRequests = 0
        var failSessionSave = true
        val storage = object : SecureTokenStorage {
            private var storedSession: AuthSession? = null
            private var storedUser: User? = null

            override suspend fun saveSession(session: AuthSession, user: User) {
                check(!failSessionSave) { "Test storage unavailable" }
                storedSession = session
                storedUser = user
            }

            override suspend fun getSession() = storedSession
            override suspend fun getUser() = storedUser
            override suspend fun clearSession() {
                storedSession = null
                storedUser = null
            }
        }
        val session = SessionManagerImpl(storage)
        val client = HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertNull(request.headers[HttpHeaders.Authorization])
            val payload = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            assertEquals(email, payload.getValue("email").jsonPrimitive.content)
            when (request.url.encodedPath) {
                "/${Routes.REGISTER_CUSTOMER}" -> respond(
                    """{"tokenType":"Bearer","accessToken":"access","accessTokenExpiresAt":"2030-01-01T00:00:00Z","refreshToken":"refresh","refreshTokenExpiresAt":"2031-01-01T00:00:00Z","user":{"id":"account","email":"$email","roles":["CUSTOMER"],"status":"ACTIVE"}}""",
                    HttpStatusCode.Created,
                    jsonHeaders
                )
                "/${Routes.AUTH_EMAIL_RESEND}" -> {
                    assertEquals(setOf("email"), payload.keys)
                    resendRequests++
                    respond("", HttpStatusCode.Accepted)
                }
                "/${Routes.AUTH_EMAIL_VERIFY}" -> {
                    assertEquals(setOf("email", "code"), payload.keys)
                    verificationRequests++
                    val isVerified = payload.getValue("code").jsonPrimitive.content == "024681"
                    respond("""{"emailVerified":$isVerified,"phoneVerified":true}""", headers = jsonHeaders)
                }
                else -> error("Unexpected authentication route")
            }
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        val model = SignUpViewModel(AuthRepositoryImpl(Service(client, session), session))
        try {
            model.onEmailChanged(email)
            model.onPasswordChanged("Example1234!")
            model.onConfirmPasswordChanged("Example1234!")
            model.onSignUpClicked(UserRole.CUSTOMER)
            model.state.first { it.emailVerification != null }
            assertNull(session.restoreUser())

            model.onEmailVerificationEvent(VerifyEmailUiEvent.CodeChanged("111111"))
            model.onEmailVerificationEvent(VerifyEmailUiEvent.Verify)
            val rejected = model.state.first { it.emailVerification?.error == EmailVerificationError.INVALID_CODE }
            assertFalse(rejected.emailVerification!!.showSuccessDialog)
            assertNull(session.restoreUser())

            advanceTimeBy(45_000)
            runCurrent()
            model.onEmailVerificationEvent(VerifyEmailUiEvent.ResendCode)
            val resent = model.state.first { it.emailVerification?.codeRequested == true }
            assertEquals(45, resent.emailVerification!!.secondsRemaining)
            assertEquals(1, resendRequests)

            model.onEmailVerificationEvent(VerifyEmailUiEvent.CodeChanged("024681"))
            model.onEmailVerificationEvent(VerifyEmailUiEvent.Verify)
            model.state.first { it.emailVerification?.showSuccessDialog == true }
            assertNull(session.restoreUser())
            model.onEmailVerificationEvent(VerifyEmailUiEvent.Continue)
            val saveFailure = model.state.first { it.emailVerification?.sessionSaveFailed == true }
            assertTrue(saveFailure.emailVerification!!.showSuccessDialog)

            failSessionSave = false
            model.onEmailVerificationEvent(VerifyEmailUiEvent.Continue)
            model.emailVerificationCompleted.first()
            assertEquals(ContactVerification(emailVerified = true, phoneVerified = true), session.restoreUser()?.contactVerification)
            assertEquals(2, verificationRequests)
        } finally {
            model.viewModelScope.cancel()
            client.close()
            Dispatchers.resetMain()
        }
    }
}
