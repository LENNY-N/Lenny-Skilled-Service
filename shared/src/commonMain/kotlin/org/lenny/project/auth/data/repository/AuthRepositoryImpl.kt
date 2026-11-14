package org.lenny.project.auth.data.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.dto.LoginRequest
import org.lenny.project.auth.data.dto.LoginResponse
import org.lenny.project.auth.data.dto.RegistrationProblem
import org.lenny.project.auth.data.dto.SignUpRequest
import org.lenny.project.auth.data.dto.SignUpResponse
import org.lenny.project.auth.data.remote.AuthApi
import org.lenny.project.auth.data.remote.AuthService
import org.lenny.project.auth.data.remote.RegistrationResponse
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.model.User
import org.lenny.project.auth.domain.repository.AuthRepository


internal class AuthRepositoryImpl(
    private val authService: AuthService
) : AuthRepository {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    override suspend fun signUpCustomer(
        email: String,
        password: String
    ): SignUpResult = register {
        authService.registerCustomer(
            SignUpRequest(email, password)
        )
    }

    override suspend fun signUpServiceProvider(
        email: String,
        password: String
    ): SignUpResult = register {
        authService.registerServiceProvider(
            SignUpRequest(email, password)
        )
    }

    override suspend fun login(
        email: String,
        password: String
    ): LoginResult = try {
        val response = authService.login(
            LoginRequest(email, password)
        )

        if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
            response.body<LoginResponse>().toLoginSuccess()
        } else {
            response.toLoginFailure()
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: ContentConvertException) {
        LoginResult.Failure.UNEXPECTED_ERROR
    } catch (exception: IOException) {
        println("LOGIN NETWORK ERROR: ${exception.message}")
        exception.printStackTrace()
        LoginResult.Failure.NETWORK_FAILURE
    } catch (_: Exception) {
        LoginResult.Failure.UNEXPECTED_ERROR
    }

    private suspend fun register(
        request: suspend () -> HttpResponse
    ): SignUpResult = try {

        val response = request()

        if (response.status == HttpStatusCode.Created) {
            response.body<SignUpResponse>().toSuccess()
        } else {
            response.toFailure()
        }

    } catch (exception: CancellationException) {
        throw exception
    } catch (_: ContentConvertException) {
        SignUpResult.Failure.UNEXPECTED_ERROR
    }catch (exception: IOException) {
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

    private fun SignUpResponse.toSuccess(): SignUpResult.Success =
        SignUpResult.Success(
            user = User(
                id = user.id,
                email = user.email,
                status = AccountStatus.valueOf(user.status),
                roles = user.roles.map(AccountRole::valueOf).toSet()
            ),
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
            user = User(
                id = user.id,
                email = user.email,
                status = AccountStatus.valueOf(user.status),
                roles = user.roles.map(AccountRole::valueOf).toSet()
            ),
            session = AuthSession(
                tokenType = tokenType,
                accessToken = accessToken,
                accessTokenExpiresAt = accessTokenExpiresAt,
                refreshToken = refreshToken,
                refreshTokenExpiresAt = refreshTokenExpiresAt
            )
        )
}
