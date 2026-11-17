package org.lenny.project.auth.core.session


import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User

interface SecureTokenStorage {

    suspend fun saveSession(session: AuthSession, user: User)

    suspend fun getSession(): AuthSession?

    /** Returns the last persisted [User], or null when no session exists. */
    suspend fun getUser(): User?

    suspend fun clearSession()
}
