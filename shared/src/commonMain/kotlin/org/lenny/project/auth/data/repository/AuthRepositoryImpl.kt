package org.lenny.project.auth.data.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.flow.first
import org.lenny.project.auth.core.session.SessionState
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.dto.LoginResponse
import org.lenny.project.auth.data.dto.RegistrationProblem
import org.lenny.project.auth.data.dto.SignUpRequest
import org.lenny.project.auth.data.dto.SignUpResponse
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.remote.toDomain
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.LoginResult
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
        val response = service.login(
            LoginRequest(email, password)
        )

        println("LOGIN HTTP STATUS: ${response.status.value}")
        if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
            response.body<LoginResponse>()
                .toLoginSuccess()
                .also { result ->
                    println("LOGIN: response decoded; saving session")
                    sessionManager.saveSession(
                        user = result.user,
                        session = result.session
                    )
                }
        } else {
            response.toLoginFailure()
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: ContentConvertException) {
        // Do not log exception messages: conversion errors can contain response tokens.
        println("LOGIN FAILURE: response conversion (${exception::class.simpleName})")
        LoginResult.Failure.UNEXPECTED_ERROR
    } catch (exception: IOException) {
        println("LOGIN NETWORK ERROR: ${exception.message}")
        exception.printStackTrace()
        LoginResult.Failure.NETWORK_FAILURE
    } catch (exception: Exception) {
        println("LOGIN FAILURE: ${exception::class.simpleName}")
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
                stage = "user_mapping"
                val result = decoded.toLoginSuccess()
                if (result.user.status != org.lenny.project.auth.domain.model.AccountStatus.ACTIVE) {
                    googleAuthDiagnostic("GoogleAuth: account_restricted")
                    LoginResult.Failure.INVALID_CREDENTIALS
                } else {
                    stage = "session_save"
                    sessionManager.saveSession(result.user, result.session)
                    googleAuthDiagnostic("GoogleAuth: session_saved")
                    result
                }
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
                googleAuthDiagnostic("GoogleAuth: backend_rejected" +
                    (requestId?.let { "; requestId=$it" } ?: ""))
                when {
                    response.status == HttpStatusCode.Unauthorized || response.status == HttpStatusCode.NotFound ->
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
                .also { result ->
                sessionManager.saveSession(
                    user = result.user,
                    session = result.session
                )
            }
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
            status == HttpStatusCode.Unauthorized || status == HttpStatusCode.NotFound ->
                LoginResult.Failure.INVALID_CREDENTIALS

            status == HttpStatusCode.BadRequest &&
                    problem?.code == "request.validation_failed" ->
                LoginResult.Failure.INVALID_INPUT

            else ->
                LoginResult.Failure.UNEXPECTED_ERROR
        }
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
