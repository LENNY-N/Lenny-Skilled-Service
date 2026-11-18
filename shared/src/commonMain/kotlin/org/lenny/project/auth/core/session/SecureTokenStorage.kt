package org.lenny.project.auth.core.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User

interface SecureTokenStorage {

    val sessionState: Flow<SessionState>
        get() = flow {
            val session = getSession()
            val user = getUser()
            emit(if (session != null && session.accessToken.isNotBlank() &&
                session.refreshToken.isNotBlank() && user != null
            ) SessionState.Authenticated(user) else SessionState.Unauthenticated)
        }

    suspend fun saveSession(session: AuthSession, user: User)

    suspend fun getSession(): AuthSession?

    /** Returns the last persisted [User], or null when no session exists. */
    suspend fun getUser(): User?

    suspend fun clearSession()
}
