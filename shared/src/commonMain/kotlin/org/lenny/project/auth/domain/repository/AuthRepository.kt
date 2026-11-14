package org.lenny.project.auth.domain.repository

import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.model.SignUpResult

interface AuthRepository {
    suspend fun signUpCustomer(email: String, password: String): SignUpResult

    suspend fun signUpServiceProvider(email: String, password: String): SignUpResult

    suspend fun login(email: String, password: String): LoginResult
}
