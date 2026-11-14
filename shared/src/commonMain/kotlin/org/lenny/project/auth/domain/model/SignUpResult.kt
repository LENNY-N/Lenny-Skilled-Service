package org.lenny.project.auth.domain.model

sealed interface SignUpResult {
    data class Success(val user: User, val session: AuthSession) : SignUpResult

    enum class Failure : SignUpResult {
        INVALID_INPUT,
        CONTACT_ALREADY_REGISTERED,
        NETWORK_FAILURE,
        UNEXPECTED_ERROR
    }
}
