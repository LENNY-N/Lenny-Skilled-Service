package org.lenny.project.auth.data.repository

import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import org.lenny.project.auth.data.dto.ForgotPasswordRequest
import org.lenny.project.auth.data.dto.ResetPasswordRequest
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.PasswordResetError
import org.lenny.project.auth.domain.model.PasswordResetResult
import org.lenny.project.auth.domain.repository.PasswordResetRepository

internal class PasswordResetRepositoryImpl(private val service: Service) : PasswordResetRepository {
    override suspend fun requestCode(email: String): PasswordResetResult = execute(HttpStatusCode.Accepted) {
        service.requestPasswordReset(ForgotPasswordRequest(email))
    }

    override suspend fun resetPassword(email: String, code: String, newPassword: String): PasswordResetResult =
        execute(HttpStatusCode.NoContent, resetting = true) {
            service.resetPassword(ResetPasswordRequest(email, code, newPassword))
        }

    private suspend fun execute(
        expected: HttpStatusCode,
        resetting: Boolean = false,
        request: suspend () -> HttpResponse
    ): PasswordResetResult = try {
        val response = request()
        if (response.status == expected) PasswordResetResult.Success
        else PasswordResetResult.Failure(
            when (response.status.value) {
                429 -> PasswordResetError.RATE_LIMITED
                400, 401, 403, 404, 410, 422 ->
                    if (resetting) PasswordResetError.INVALID_CODE else PasswordResetError.INVALID_INPUT
                else -> PasswordResetError.UNAVAILABLE
            }
        )
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: HttpRequestTimeoutException) {
        PasswordResetResult.Failure(PasswordResetError.NETWORK)
    } catch (_: IOException) {
        PasswordResetResult.Failure(PasswordResetError.NETWORK)
    } catch (_: Exception) {
        PasswordResetResult.Failure(PasswordResetError.UNAVAILABLE)
    }
}
