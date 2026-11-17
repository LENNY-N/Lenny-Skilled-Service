package org.lenny.project.auth.core.session


import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User

class SessionManagerImpl(
    private val tokenStorage: SecureTokenStorage
) : SessionManager {

    private val mutex = Mutex()

    private val _currentUser = MutableStateFlow<User?>(null)

    override val currentUser: StateFlow<User?> =
        _currentUser.asStateFlow()

    override suspend fun restoreSession(): AuthSession? =
        mutex.withLock {
            tokenStorage.getSession()
        }

    /** Returns the last user written to persistent storage, if any. */
    override suspend fun restoreUser(): User? =
        mutex.withLock {
            tokenStorage.getUser()
        }

    override suspend fun saveSession(
        user: User,
        session: AuthSession
    ) {
        mutex.withLock {
            tokenStorage.saveSession(session, user)
            _currentUser.value = user
        }
    }

    override suspend fun getAccessToken(): String =
        mutex.withLock {
            tokenStorage.getSession()?.accessToken
                ?.takeIf { it.isNotBlank() }
                ?: error("No authenticated session")
        }

    override suspend fun clearSession() {
        mutex.withLock {
            tokenStorage.clearSession()
            _currentUser.value = null
        }
    }
}
