package org.lenny.project.auth

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.FileSystem
import org.lenny.project.auth.core.session.SecureTokenStorageImpl
import org.lenny.project.auth.core.session.SessionManagerImpl
import org.lenny.project.auth.core.session.SessionState
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User
import kotlin.test.*

class SessionDataStoreTest {
    @Test fun restartRestoresExpiredTokensAndDirectDiskChangesDriveSessionState() = runTest {
        val file = File.createTempFile("lenny-session-", ".preferences_pb")
        // DataStore expects a missing file or a valid protobuf, rather than an empty temp file.
        file.delete()
        val dispatcher = StandardTestDispatcher(testScheduler)
        var job = SupervisorJob()
        var scope = CoroutineScope(dispatcher + job)
        try {
            // Android's legacy File.renameTo fallback cannot replace an existing file on Windows.
            // Use DataStore's supported Okio backend with the same Preferences protobuf serializer.
            var dataStore = PreferenceDataStoreFactory.create(scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() })
            var session = SessionManagerImpl(SecureTokenStorageImpl(dataStore))
            assertEquals(SessionState.Unauthenticated, session.sessionState.first())
            val user = User("account", "a@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER))
            session.saveSession(user, AuthSession("Bearer", "expired-access", "2000-01-01T00:00:00Z",
                "expired-refresh", "2000-01-01T00:00:00Z"))
            scope.cancel()
            job.join()

            job = SupervisorJob()
            scope = CoroutineScope(dispatcher + job)
            dataStore = PreferenceDataStoreFactory.create(scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() })
            session = SessionManagerImpl(SecureTokenStorageImpl(dataStore))
            assertEquals(user, assertIs<SessionState.Authenticated>(session.sessionState.first()).user)
            assertEquals(user, session.currentUser.value)
            assertEquals("expired-access", session.restoreSession()?.accessToken)

            // Change storage directly: no call to SessionManager.clearSession().
            dataStore.edit { it.remove(stringPreferencesKey("auth_session")) }
            assertEquals(SessionState.Unauthenticated, session.sessionState.first())
            assertNull(session.currentUser.value)
            dataStore.edit { it[stringPreferencesKey("auth_session")] = "invalid-json" }
            assertEquals(SessionState.Unauthenticated, session.sessionState.first())
        } finally {
            scope.cancel()
            job.join()
            file.delete()
        }
    }
}
