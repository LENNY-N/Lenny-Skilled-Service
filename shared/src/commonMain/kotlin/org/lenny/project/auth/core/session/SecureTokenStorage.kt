package org.lenny.project.auth.core.session


import org.lenny.project.auth.domain.model.AuthSession

interface SecureTokenStorage {

    suspend fun saveSession(session: AuthSession)

    suspend fun getSession(): AuthSession?

    suspend fun clearSession()
}