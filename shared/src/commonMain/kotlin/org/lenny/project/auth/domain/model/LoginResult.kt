package org.lenny.project.auth.domain.model

sealed interface LoginResult {
    data class Success(val user: User, val session: AuthSession) : LoginResult

    enum class Failure : LoginResult {
        INVALID_INPUT,
        INVALID_CREDENTIALS,
        CONTACT_ALREADY_REGISTERED,
        NETWORK_FAILURE,
        UNEXPECTED_ERROR
    }
}
