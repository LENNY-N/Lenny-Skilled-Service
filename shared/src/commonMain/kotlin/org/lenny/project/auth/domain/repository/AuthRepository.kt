package org.lenny.project.auth.domain.repository

import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.domain.model.User

interface AuthRepository {
    suspend fun signUpCustomer(email: String, password: String): SignUpResult

    suspend fun signUpServiceProvider(email: String, password: String): SignUpResult

    suspend fun login(email: String, password: String): LoginResult
    suspend fun restoreSession(): User?
}
