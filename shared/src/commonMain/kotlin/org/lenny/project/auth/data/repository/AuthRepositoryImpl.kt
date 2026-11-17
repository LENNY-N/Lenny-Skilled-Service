package org.lenny.project.auth.data.repository

import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.dto.LoginResponse
import org.lenny.project.auth.data.dto.RefreshRequest
import org.lenny.project.auth.data.dto.RegistrationProblem
import org.lenny.project.auth.data.dto.SignUpRequest
import org.lenny.project.auth.data.dto.SignUpResponse
import org.lenny.project.auth.data.dto.UserDto
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.remote.toDomain
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.domain.repository.AuthRepository


internal class AuthRepositoryImpl(
    private val service: Service,
    private val sessionManager: SessionManager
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
    override suspend fun restoreSession(): User? {

        val session = sessionManager.restoreSession()
            ?: return null

        // ── Fast path: access token is still valid ──────────────────────────
        // Skip the network call entirely; return the user from local storage.
        if (session.isAccessTokenValid()) {
            val cachedUser = sessionManager.restoreUser()
            if (cachedUser != null) {
                // Warm up the in-memory user so the rest of the app can read it.
                sessionManager.saveSession(cachedUser, session)
                return cachedUser
            }
            // No cached user (e.g. first install after adding this feature):
            // fall through to the network path below.
        }

        // ── Refresh path: access token expired but refresh token is still valid ─
        // Go straight to /refresh — skip the doomed /me → 401 round-trip.
        if (!session.isAccessTokenValid() && session.isRefreshTokenValid()) {
            return refreshSession(session)
        }

        // ── Full network path: refresh token also expired or unknown format ──
        // This is the original /me → (optional /refresh) path, kept as a
        // safe fallback for edge cases (e.g. unparseable expiry strings).
        val response = sessionRequest {
            service.getMe()
        }

        return when (response.status) {

            HttpStatusCode.OK -> {
                val user = response.body<UserDto>().toDomain()
                sessionManager.saveSession(user, session)
                user
            }

            HttpStatusCode.Unauthorized -> {
                refreshSession(session)
            }

            else -> {
                error(
                    "Session restoration failed: ${response.status}"
                )
            }
        }
    }

    private suspend fun refreshSession(
        session: AuthSession
    ): User? {

        val response = sessionRequest {
            service.refresh(
                RefreshRequest(
                    refreshToken = session.refreshToken
                )
            )
        }

        return when (response.status) {

            HttpStatusCode.OK -> {

                val result = response.body<LoginResponse>()

                val user = result.user.toDomain()

                val updatedSession = AuthSession(
                    tokenType = result.tokenType,
                    accessToken = result.accessToken,
                    accessTokenExpiresAt = result.accessTokenExpiresAt,
                    refreshToken = result.refreshToken,
                    refreshTokenExpiresAt = result.refreshTokenExpiresAt
                )

                sessionManager.saveSession(
                    user = user,
                    session = updatedSession
                )

                user
            }

            HttpStatusCode.Unauthorized -> {
                sessionManager.clearSession()
                null
            }

            else -> {
                error(
                    "Session refresh failed: ${response.status}"
                )
            }
        }
    }

    private suspend fun sessionRequest(
        request: suspend () -> HttpResponse
    ): HttpResponse {
        return try {
            request()
        } catch (exception: ClientRequestException) {
            if (exception.response.status == HttpStatusCode.Unauthorized) {
                exception.response
            } else {
                throw exception
            }
        }
    }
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
