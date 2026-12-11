package org.lenny.project.auth.data.repository

import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpHeaders
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.flow.first
import org.lenny.project.auth.core.session.SessionState
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.dto.LoginResponse
import org.lenny.project.auth.data.dto.PhoneAuthVerifiedResponse
import org.lenny.project.auth.data.dto.PhoneOtpRequestedResponse
import org.lenny.project.auth.data.dto.PhoneVerificationTokenRequest
import org.lenny.project.auth.data.dto.RegistrationProblem
import org.lenny.project.auth.data.dto.RequestPhoneOtpRequest
import org.lenny.project.auth.data.dto.SignUpRequest
import org.lenny.project.auth.data.dto.SignUpResponse
import org.lenny.project.auth.data.dto.VerifyEmailRequest
import org.lenny.project.auth.data.dto.ResendEmailVerificationRequest
import org.lenny.project.auth.data.dto.ContactVerificationResponse
import org.lenny.project.auth.data.dto.VerifyPhoneOtpRequest
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.remote.toDomain
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.auth.domain.model.EmailVerificationError
import org.lenny.project.auth.domain.model.EmailVerificationResult
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.PhoneAuthChallenge
import org.lenny.project.auth.domain.model.PhoneAuthError
import org.lenny.project.auth.domain.model.PhoneAuthenticationResult
import org.lenny.project.auth.domain.model.PhoneCodeResult
import org.lenny.project.auth.domain.model.PhoneVerificationResult
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.domain.repository.AuthRepository


internal class AuthRepositoryImpl(
    private val service: Service,
    private val sessionManager: SessionManager,
    private val googleAuthDiagnostic: (String) -> Unit = { println(it) }
) : AuthRepository {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    override suspend fun signUpCustomer(
        email: String,
        password: String
    ): SignUpResult = register {
        service.registerCustomer(
            SignUpRequest(email, password)
        )
    }

    override suspend fun signUpServiceProvider(
        email: String,
        password: String
    ): SignUpResult = register {
        service.registerServiceProvider(
            SignUpRequest(email, password)
        )
    }

    override suspend fun login(
        email: String,
        password: String
    ): LoginResult = try {
        println("======================= [LOGIN ATTEMPT] =======================")
        println(">>> [1/3] Sending login request to server for email: $email")

        val response = service.login(
            LoginRequest(email, password)
        )

        println(">>> [2/3] Server responded with HTTP status: ${response.status.value} ${response.status.description}")
        if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
            val body = response.body<LoginResponse>()
            println(">>> [3/3] Response body parsed successfully:")
            println("    - Raw accountId: ${body.user.id}")
            println("    - Full Name:     ${body.user.fullName}")
            println("    - Email:         ${body.user.email}")
            println("    - Roles:         ${body.user.email}")
            println("    - Access Token:  ${if (!body.accessToken.isNullOrBlank()) "PRESENT (${body.accessToken.take(15)}...)" else "MISSING"}")
            establishSession(body)
        } else {
            val errorBody = try { response.bodyAsText() } catch (_: Exception) { "<unable to read body>" }
            println(">>> [3/3] Login REJECTED by server: ${response.status.value} - $errorBody")
            response.toLoginFailure()
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: ContentConvertException) {
        // Do not log exception messages: conversion errors can contain response tokens.
        println(">>> [LOGIN ERROR] Response conversion failed (${exception::class.simpleName})")
        LoginResult.Failure.UNEXPECTED_ERROR
    } catch (exception: IOException) {
        println(">>> [LOGIN NETWORK ERROR]: ${exception.message}")
        exception.printStackTrace()
        LoginResult.Failure.NETWORK_FAILURE
    } catch (exception: Exception) {
        println(">>> [LOGIN FAILURE]: ${exception::class.simpleName} - ${exception.message}")
        LoginResult.Failure.UNEXPECTED_ERROR
    }


    override suspend fun loginWithGoogle(
        idToken: String,
        requestedRole: org.lenny.project.auth.domain.model.AccountRole?
    ): LoginResult {
        if (idToken.isBlank() || idToken.length > 8192 ||
            requestedRole == org.lenny.project.auth.domain.model.AccountRole.ADMIN
        ) return LoginResult.Failure.INVALID_INPUT
        var stage = "backend_request"
        return try {
            val response = service.authenticateWithGoogle(
                org.lenny.project.auth.data.dto.GoogleAuthRequest(
                    idToken = idToken,
                    requestedRole = requestedRole?.name
                )
            )
            googleAuthDiagnostic("GoogleAuth: HTTP ${response.status.value}")
            if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
                stage = "response_decode"
                val decoded = response.body<LoginResponse>()
                stage = "session_save"
                val result = establishSession(decoded)
                if (result is LoginResult.Success) {
                    googleAuthDiagnostic("GoogleAuth: session_saved")
                } else {
                    googleAuthDiagnostic("GoogleAuth: account_restricted")
                }
                result
            } else {
                stage = "backend_error_response"
                // Never log response bodies, token claims, user fields, or exception messages.
                // A UUID request ID can be correlated with server logs without exposing credentials.
                val problem = try {
                    json.decodeFromString<RegistrationProblem>(response.bodyAsText())
                } catch (_: SerializationException) {
                    null
                }
                val requestId = problem?.requestId?.takeIf {
                    it.matches(Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}"))
                }
                googleAuthDiagnostic(
                    "GoogleAuth: backend_rejected" +
                        (requestId?.let { "; requestId=$it" } ?: ""))
                when {
                    response.status == HttpStatusCode.Conflict ->
                        LoginResult.Failure.CONTACT_ALREADY_REGISTERED

                    response.status == HttpStatusCode.NotFound ||
                        problem?.code in setOf(
                            "auth.account_not_found",
                            "auth.user_not_found",
                            "auth.role_required"
                        ) ->
                        LoginResult.Failure.ACCOUNT_NOT_FOUND

                    response.status == HttpStatusCode.Unauthorized ->
                        LoginResult.Failure.INVALID_CREDENTIALS

                    response.status == HttpStatusCode.BadRequest && problem?.code == "request.validation_failed" ->
                        LoginResult.Failure.INVALID_INPUT

                    else -> LoginResult.Failure.UNEXPECTED_ERROR
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: IOException) {
            googleAuthDiagnostic("GoogleAuth: failed stage=$stage; type=${exception::class.simpleName}")
            LoginResult.Failure.NETWORK_FAILURE
        } catch (exception: Exception) {
            googleAuthDiagnostic("GoogleAuth: failed stage=$stage; type=${exception::class.simpleName}")
            LoginResult.Failure.UNEXPECTED_ERROR
        }
    }

    private suspend fun register(
        request: suspend () -> HttpResponse
    ): SignUpResult = try {

        val response = request()

        if (response.status == HttpStatusCode.Created) {
            response.body<SignUpResponse>()
                .toSuccess()
        } else {
            response.toFailure()
        }

    } catch (exception: CancellationException) {
        throw exception
    } catch (_: ContentConvertException) {
        SignUpResult.Failure.UNEXPECTED_ERROR
    } catch (exception: IOException) {
        println("SIGN UP NETWORK ERROR: ${exception.message}")
        exception.printStackTrace()

        SignUpResult.Failure.NETWORK_FAILURE
    } catch (_: Exception) {
        SignUpResult.Failure.UNEXPECTED_ERROR
    }

    private suspend fun HttpResponse.toFailure(): SignUpResult.Failure {
        val responseBody = bodyAsText()

        val problem = try {
            json.decodeFromString<RegistrationProblem>(
                responseBody
            )
        } catch (_: SerializationException) {
            null
        }

        return when {
            status == HttpStatusCode.Conflict ->
                SignUpResult.Failure.CONTACT_ALREADY_REGISTERED

            status == HttpStatusCode.BadRequest &&
                    problem?.code == "request.validation_failed" ->
                SignUpResult.Failure.INVALID_INPUT

            else ->
                SignUpResult.Failure.UNEXPECTED_ERROR
        }
    }

    override suspend fun restoreSession(): User? =
        (sessionManager.sessionState.first { it != SessionState.Loading } as? SessionState.Authenticated)?.user

    override suspend fun saveVerifiedSession(user: User, session: AuthSession) {
        check(user.contactVerification.emailVerified)
        sessionManager.saveSession(user, session)
    }

    override suspend fun verifyEmailCode(email: String, code: String): EmailVerificationResult<ContactVerification> =
        emailVerificationRequest {
            val response = service.verifyEmail(VerifyEmailRequest(email = email, code = code))
            when (response.status) {
                HttpStatusCode.OK -> {
                    val result = response.body<ContactVerificationResponse>()
                    if (result.emailVerified) {
                        EmailVerificationResult.Success(ContactVerification(result.emailVerified, result.phoneVerified))
                    } else EmailVerificationResult.Failure(EmailVerificationError.INVALID_CODE)
                }
                HttpStatusCode.BadRequest, HttpStatusCode.Gone, HttpStatusCode.UnprocessableEntity ->
                    EmailVerificationResult.Failure(EmailVerificationError.INVALID_CODE)
                else -> response.emailVerificationFailure()
            }
        }

    override suspend fun resendEmailCode(email: String): EmailVerificationResult<Unit> =
        emailVerificationRequest {
            val response = service.resendEmailVerification(ResendEmailVerificationRequest(email))
            if (response.status == HttpStatusCode.Accepted) EmailVerificationResult.Success(Unit)
            else response.emailVerificationFailure()
        }

    private suspend fun <T> emailVerificationRequest(
        request: suspend () -> EmailVerificationResult<T>
    ): EmailVerificationResult<T> = try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val error = if (e is IOException || e is HttpRequestTimeoutException) EmailVerificationError.NETWORK
        else EmailVerificationError.UNAVAILABLE
        EmailVerificationResult.Failure(error)
    }

    private fun HttpResponse.emailVerificationFailure() =
        if (status == HttpStatusCode.TooManyRequests) {
            EmailVerificationResult.Failure(
                EmailVerificationError.RATE_LIMITED,
                headers[HttpHeaders.RetryAfter]?.toIntOrNull()?.takeIf { it > 0 }
            )
        } else EmailVerificationResult.Failure(EmailVerificationError.UNAVAILABLE)

    private fun SignUpResponse.toSuccess(): SignUpResult.Success =
        SignUpResult.Success(
            user = user.toDomain(),
            session = AuthSession(
                tokenType = tokenType,
                accessToken = accessToken,
                accessTokenExpiresAt = accessTokenExpiresAt,
                refreshToken = refreshToken,
                refreshTokenExpiresAt = refreshTokenExpiresAt
            )
        )

    private suspend fun establishSession(
        response: LoginResponse
    ): LoginResult {
        val result = response.toLoginSuccess()
        if (result.user.status != AccountStatus.ACTIVE) {
            return LoginResult.Failure.INVALID_CREDENTIALS
        }
        println(">>> [BACKEND USER ESTABLISHED]: id=${result.user.id}, email=${result.user.email}, phone=${result.user.phone}, roles=${result.user.roles}")
        sessionManager.saveSession(
            user = result.user,
            session = result.session
        )
        return result
    }

    override suspend fun requestPhoneCode(
        phone: String,
        isSignUp: Boolean,
        requestedRole: AccountRole?
    ): PhoneCodeResult = try {
        println(">>> [REQUEST PHONE OTP]: Sending code request for phone=$phone")
        val response = service.requestPhoneOtp(RequestPhoneOtpRequest(phone))
        println(">>> [REQUEST PHONE OTP STATUS]: HTTP ${response.status.value}")
        if (response.status == HttpStatusCode.Accepted || response.status == HttpStatusCode.OK) {
            val body = response.body<PhoneOtpRequestedResponse>()
            println(">>> [REQUEST PHONE OTP SUCCESS]: challengeId=${body.challengeId}, expiresAt=${body.expiresAt}, resendAt=${body.resendAvailableAt}")
            val now = Clock.System.now().toEpochMilliseconds()
            val expiresAtMillis = parseIsoDateOrNull(body.expiresAt) ?: (now + 300_000)
            val resendAtMillis = parseIsoDateOrNull(body.resendAvailableAt) ?: (now + 60_000)
            PhoneCodeResult.Sent(
                PhoneAuthChallenge(
                    id = body.challengeId,
                    expiresAtMillis = expiresAtMillis,
                    resendAvailableAtMillis = resendAtMillis
                )
            )
        } else {
            val responseBody = try { response.bodyAsText() } catch (_: Exception) { "" }
            println(">>> [REQUEST PHONE OTP REJECTED]: ${response.status.value} - $responseBody")
            val problem = try {
                json.decodeFromString<RegistrationProblem>(responseBody)
            } catch (_: Exception) {
                null
            }
            when (response.status) {
                HttpStatusCode.TooManyRequests -> PhoneCodeResult.Failed(PhoneAuthError.TOO_MANY_ATTEMPTS)
                HttpStatusCode.BadRequest -> PhoneCodeResult.Failed(PhoneAuthError.INVALID_PHONE)
                HttpStatusCode.ServiceUnavailable, HttpStatusCode.BadGateway, HttpStatusCode.GatewayTimeout ->
                    PhoneCodeResult.Failed(PhoneAuthError.UNAVAILABLE)
                else -> PhoneCodeResult.Failed(PhoneAuthError.UNEXPECTED)
            }
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: IOException) {
        println(">>> [REQUEST PHONE OTP NETWORK ERROR]: ${exception::class.simpleName} - ${exception.message}")
        PhoneCodeResult.Failed(PhoneAuthError.NETWORK)
    } catch (exception: Exception) {
        println(">>> [REQUEST PHONE OTP EXCEPTION]: ${exception::class.simpleName} - ${exception.message}")
        PhoneCodeResult.Failed(PhoneAuthError.UNEXPECTED)
    }

    override suspend fun verifyPhoneCode(
        challengeId: String,
        code: String
    ): PhoneVerificationResult = try {
        println(">>> [VERIFY PHONE OTP]: challengeId=$challengeId, code=$code")
        val response = service.verifyPhoneOtp(VerifyPhoneOtpRequest(challengeId, code))
        println(">>> [VERIFY PHONE OTP STATUS]: HTTP ${response.status.value}")
        if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Accepted) {
            val body = response.body<PhoneAuthVerifiedResponse>()
            PhoneVerificationResult.Verified(body.verificationToken)
        } else {
            val responseBody = try { response.bodyAsText() } catch (_: Exception) { "" }
            println(">>> [VERIFY PHONE OTP REJECTED]: ${response.status.value} - $responseBody")
            val problem = try {
                json.decodeFromString<RegistrationProblem>(responseBody)
            } catch (_: Exception) {
                null
            }
            val error = when {
                response.status == HttpStatusCode.TooManyRequests -> PhoneAuthError.TOO_MANY_ATTEMPTS
                response.status == HttpStatusCode.BadRequest && problem?.code == "auth.otp_expired" -> PhoneAuthError.EXPIRED_CODE
                response.status == HttpStatusCode.BadRequest -> PhoneAuthError.INVALID_CODE
                response.status == HttpStatusCode.NotFound -> PhoneAuthError.EXPIRED_CODE
                else -> PhoneAuthError.UNEXPECTED
            }
            PhoneVerificationResult.Failed(error)
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: IOException) {
        println(">>> [VERIFY PHONE OTP NETWORK ERROR]: ${exception::class.simpleName} - ${exception.message}")
        PhoneVerificationResult.Failed(PhoneAuthError.NETWORK)
    } catch (exception: Exception) {
        println(">>> [VERIFY PHONE OTP EXCEPTION]: ${exception::class.simpleName} - ${exception.message}")
        PhoneVerificationResult.Failed(PhoneAuthError.UNEXPECTED)
    }

    override suspend fun registerWithVerifiedPhone(
        verificationToken: String,
        role: AccountRole
    ): LoginResult = try {
        println(">>> [REGISTER PHONE]: role=$role")
        val request = PhoneVerificationTokenRequest(verificationToken)
        val response = when (role) {
            AccountRole.CUSTOMER -> service.registerPhoneCustomer(request)
            AccountRole.SERVICE_PROVIDER -> service.registerPhoneProvider(request)
            AccountRole.ADMIN -> return LoginResult.Failure.INVALID_INPUT
        }
        println(">>> [REGISTER PHONE STATUS]: HTTP ${response.status.value}")
        if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
            establishSession(response.body<LoginResponse>())
        } else {
            response.toLoginFailure()
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: IOException) {
        println(">>> [REGISTER PHONE NETWORK ERROR]: ${exception::class.simpleName} - ${exception.message}")
        LoginResult.Failure.NETWORK_FAILURE
    } catch (exception: Exception) {
        println(">>> [REGISTER PHONE EXCEPTION]: ${exception::class.simpleName} - ${exception.message}")
        LoginResult.Failure.UNEXPECTED_ERROR
    }

    override suspend fun loginWithVerifiedPhone(
        verificationToken: String
    ): LoginResult = try {
        println(">>> [LOGIN PHONE]: Sending token")
        val response = service.loginPhone(PhoneVerificationTokenRequest(verificationToken))
        println(">>> [LOGIN PHONE STATUS]: HTTP ${response.status.value}")
        if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
            establishSession(response.body<LoginResponse>())
        } else {
            response.toLoginFailure()
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: IOException) {
        println(">>> [LOGIN PHONE NETWORK ERROR]: ${exception::class.simpleName} - ${exception.message}")
        LoginResult.Failure.NETWORK_FAILURE
    } catch (exception: Exception) {
        println(">>> [LOGIN PHONE EXCEPTION]: ${exception::class.simpleName} - ${exception.message}")
        LoginResult.Failure.UNEXPECTED_ERROR
    }

    override suspend fun authenticateWithPhone(
        challengeId: String,
        code: String
    ): PhoneAuthenticationResult {
        return when (val verifyResult = verifyPhoneCode(challengeId, code)) {
            is PhoneVerificationResult.Verified -> {
                when (val loginResult = loginWithVerifiedPhone(verifyResult.verificationToken)) {
                    is LoginResult.Success -> PhoneAuthenticationResult.Authenticated(loginResult)
                    is LoginResult.Failure -> {
                        val error = when (loginResult) {
                            LoginResult.Failure.NETWORK_FAILURE -> PhoneAuthError.NETWORK
                            LoginResult.Failure.INVALID_CREDENTIALS -> PhoneAuthError.ACCOUNT_NOT_FOUND
                            LoginResult.Failure.CONTACT_ALREADY_REGISTERED -> PhoneAuthError.CONTACT_ALREADY_REGISTERED
                            else -> PhoneAuthError.UNEXPECTED
                        }
                        PhoneAuthenticationResult.Failed(error)
                    }
                }
            }

            is PhoneVerificationResult.Failed -> PhoneAuthenticationResult.Failed(verifyResult.error)
        }
    }

    private suspend fun HttpResponse.toLoginFailure(): LoginResult.Failure {
        val responseBody = bodyAsText()

        val problem = try {
            json.decodeFromString<RegistrationProblem>(
                responseBody
            )
        } catch (_: SerializationException) {
            null
        }

        return when {
            status == HttpStatusCode.Conflict ->
                LoginResult.Failure.CONTACT_ALREADY_REGISTERED

            status == HttpStatusCode.Unauthorized || status == HttpStatusCode.NotFound ->
                LoginResult.Failure.INVALID_CREDENTIALS

            status == HttpStatusCode.BadRequest &&
                    problem?.code == "request.validation_failed" ->
                LoginResult.Failure.INVALID_INPUT

            else ->
                LoginResult.Failure.UNEXPECTED_ERROR
        }
    }

    private fun parseIsoDateOrNull(value: String): Long? = try {
        val normalized = if (!value.endsWith("Z") && !value.contains("+") && !Regex("-\\d{2}:?\\d{2}$").containsMatchIn(value)) {
            value + "Z"
        } else {
            value
        }
        Instant.parse(normalized).toEpochMilliseconds()
    } catch (_: Exception) {
        null
    }

    private fun LoginResponse.toLoginSuccess(): LoginResult.Success =
        LoginResult.Success(
            user = user.toDomain(),
            session = AuthSession(
                tokenType = tokenType,
                accessToken = accessToken,
                accessTokenExpiresAt = accessTokenExpiresAt,
                refreshToken = refreshToken,
                refreshTokenExpiresAt = refreshTokenExpiresAt
            )
        )
}
