package org.lenny.project.auth.core.session

import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val user: User) : SessionState
}

/** A lease on a particular login; never log this object because it contains tokens. */
class SessionSnapshot(val session: AuthSession, val user: User, val revision: Long)
