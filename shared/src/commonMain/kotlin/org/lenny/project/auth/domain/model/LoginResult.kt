package org.lenny.project.auth.domain.model

sealed interface LoginResult {
    data class Success(val user: User, val session: AuthSession) : LoginResult

    enum class Failure : LoginResult {
        INVALID_INPUT,
        INVALID_CREDENTIALS,
        ACCOUNT_NOT_FOUND,
        CONTACT_ALREADY_REGISTERED,
        NETWORK_FAILURE,
        UNEXPECTED_ERROR
    }
}
