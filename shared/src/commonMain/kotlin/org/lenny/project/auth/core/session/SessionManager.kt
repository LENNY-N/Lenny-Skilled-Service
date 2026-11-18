package org.lenny.project.auth.core.session

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User

interface SessionManager {

    val sessionState: Flow<SessionState>
        get() = currentUser.map { it?.let(SessionState::Authenticated) ?: SessionState.Unauthenticated }

    suspend fun snapshot(): SessionSnapshot? {
        val session = restoreSession() ?: return null
        val user = restoreUser() ?: currentUser.value ?: return null
        return SessionSnapshot(session, user, 0)
    }

    suspend fun replaceIfCurrent(expected: SessionSnapshot, user: User, session: AuthSession): Boolean {
        if (restoreSession()?.accessToken != expected.session.accessToken) return false
        saveSession(user, session)
        return true
    }

    suspend fun clearIfCurrent(expected: SessionSnapshot): Boolean {
        if (restoreSession()?.accessToken != expected.session.accessToken) return false
        clearSession()
        return true
    }

    val currentUser: StateFlow<User?>
    suspend fun restoreSession(): AuthSession?

    /** Returns the last [User] written to persistent storage, or null if no session exists. */
    suspend fun restoreUser(): User?

    suspend fun saveSession(
        user: User,
        session: AuthSession
    )

    suspend fun getAccessToken(): String

    suspend fun clearSession()

    /** Updates cached profile fields while retaining the current tokens. */
    suspend fun updateUser(user: User) {
        val session = restoreSession() ?: error("No authenticated session")
        saveSession(user, session)
    }
}
