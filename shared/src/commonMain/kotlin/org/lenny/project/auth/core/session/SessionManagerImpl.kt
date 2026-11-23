package org.lenny.project.auth.core.session


import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User

class SessionManagerImpl(
    private val tokenStorage: SecureTokenStorage
) : SessionManager {

    private val mutex = Mutex()
    private var revision = 0L

    private val _currentUser = MutableStateFlow<User?>(null)

    override val currentUser: StateFlow<User?> =
        _currentUser.asStateFlow()

    override val sessionState = tokenStorage.sessionState.onEach { state ->
        _currentUser.value = (state as? SessionState.Authenticated)?.user
    }

    override suspend fun snapshot(): SessionSnapshot? = mutex.withLock {
        val session = tokenStorage.getSession() ?: return@withLock null
        val user = tokenStorage.getUser() ?: return@withLock null
        SessionSnapshot(session, user, revision)
    }

    override suspend fun replaceIfCurrent(expected: SessionSnapshot, user: User, session: AuthSession): Boolean =
        mutex.withLock {
            if (revision != expected.revision ||
                tokenStorage.getSession()?.accessToken != expected.session.accessToken
            ) return@withLock false
            tokenStorage.saveSession(session, user)
            _currentUser.value = user
            true
        }

    override suspend fun clearIfCurrent(expected: SessionSnapshot): Boolean = mutex.withLock {
        if (revision != expected.revision ||
            tokenStorage.getSession()?.accessToken != expected.session.accessToken
        ) return@withLock false
        revision++
        tokenStorage.clearSession()
        _currentUser.value = null
        true
    }

    override suspend fun restoreSession(): AuthSession? =
        mutex.withLock {
            val session = tokenStorage.getSession()
            println(">>> [SESSION MANAGER: RESTORE] Session token: ${if (session != null) "${session.accessToken.take(15)}..." else "NULL (none)"}")
            session
        }

    /** Returns the last user written to persistent storage, if any. */
    override suspend fun restoreUser(): User? =
        mutex.withLock {
            val user = tokenStorage.getUser()
            println(">>> [SESSION MANAGER: RESTORE] User: ${if (user != null) "${user.fullName} (${user.id})" else "NULL (none)"}")
            user
        }

    override suspend fun saveSession(
        user: User,
        session: AuthSession
    ) {
        println("=================== [SESSION MANAGER: SAVE] ===================")
        println(">>> Saving new session:")
        println("    - User ID:       ${user.id}")
        println("    - Full Name:     ${user.fullName}")
        println("    - Email:         ${user.email}")
        println("    - Phone:         ${user.phone}")
        println("    - Roles:         ${user.roles}")
        println("    - Status:        ${user.status}")
        println("    - Token Type:    ${session.tokenType}")
        println("    - Expires In:    ${session.accessTokenExpiresAt}s")
        println("    - Token Preview: ${session.accessToken.take(15)}...")
        println("================================================================")
        mutex.withLock {
            tokenStorage.saveSession(session, user)
            revision++
            _currentUser.value = user
            println(">>> [SESSION MANAGER] Successfully persisted to SecureTokenStorage (revision=$revision)")
        }
    }

    override suspend fun getAccessToken(): String =
        mutex.withLock {
            tokenStorage.getSession()?.accessToken
                ?.takeIf { it.isNotBlank() }
                ?: error("No authenticated session")
        }

    override suspend fun updateUser(user: User) {
        println("================== [SESSION MANAGER: UPDATE] ==================")
        println(">>> Updating cached user fields:")
        println("    - User ID:   ${user.id}")
        println("    - Full Name: ${user.fullName}")
        println("    - Email:     ${user.email}")
        println("    - Phone:     ${user.phone}")
        println("================================================================")
        mutex.withLock {
            val session = tokenStorage.getSession() ?: error("No authenticated session")
            check(tokenStorage.getUser()?.id == user.id) { "Updated account mismatch" }
            tokenStorage.saveSession(session, user)
            _currentUser.value = user
            println(">>> [SESSION MANAGER] User updated in storage and StateFlow emitted.")
        }
    }

    override suspend fun clearSession() {
        println("================== [SESSION MANAGER: CLEAR] ===================")
        println(">>> Wiping session tokens and setting currentUser = null")
        println("================================================================")
        mutex.withLock {
            revision++
            tokenStorage.clearSession()
            _currentUser.value = null
        }
    }
}
