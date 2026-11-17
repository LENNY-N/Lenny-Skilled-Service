package org.lenny.project.auth.core.session

import kotlinx.coroutines.flow.StateFlow
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User

interface SessionManager {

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
}
