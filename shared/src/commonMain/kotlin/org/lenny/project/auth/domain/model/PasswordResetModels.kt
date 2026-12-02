package org.lenny.project.auth.domain.model

sealed interface PasswordResetResult {
    data object Success : PasswordResetResult
    data class Failure(val error: PasswordResetError) : PasswordResetResult
}

enum class PasswordResetError {
    INVALID_INPUT, INVALID_CODE, RATE_LIMITED, NETWORK, UNAVAILABLE
}
