package org.lenny.project.auth.domain.model

sealed interface EmailVerificationResult<out T> {
    data class Success<T>(val value: T) : EmailVerificationResult<T>
    data class Failure(
        val error: EmailVerificationError,
        val retryAfterSeconds: Int? = null
    ) : EmailVerificationResult<Nothing>
}

enum class EmailVerificationError { INVALID_CODE, RATE_LIMITED, NETWORK, UNAVAILABLE }
