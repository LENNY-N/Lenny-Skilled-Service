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
import org.lenny.project.auth.core.session.ENCRYPTED_VALUE_PREFIX
import org.lenny.project.auth.core.session.SecureTokenStorageImpl
import org.lenny.project.auth.core.session.SessionManagerImpl
import org.lenny.project.auth.core.session.SessionState
import org.lenny.project.auth.core.session.TokenCipher
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.User
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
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
            val user = User("account", "a@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER),
                marketplaceMode = AccountRole.CUSTOMER, canSwitchMarketplaceMode = true)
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

    @Test fun encryptedStoragePersistsCiphertextAndRestoresSession() = runTest {
        val file = File.createTempFile("lenny-enc-session-", ".preferences_pb")
        file.delete()
        val dispatcher = StandardTestDispatcher(testScheduler)
        var job = SupervisorJob()
        var scope = CoroutineScope(dispatcher + job)
        val cipher = JvmAesGcmTokenCipher()
        try {
            var dataStore = PreferenceDataStoreFactory.create(scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() })
            var session = SessionManagerImpl(SecureTokenStorageImpl(dataStore, cipher))
            val user = User("account-1", "enc@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER))
            session.saveSession(user, AuthSession("Bearer", "secret-access-token", "2099-01-01T00:00:00Z",
                "secret-refresh-token", "2099-01-01T00:00:00Z"))

            val rawPrefs = dataStore.data.first()
            val storedSession = rawPrefs[stringPreferencesKey("auth_session")]
            val storedUser = rawPrefs[stringPreferencesKey("auth_user")]
            assertNotNull(storedSession)
            assertNotNull(storedUser)
            assertTrue(storedSession.startsWith(ENCRYPTED_VALUE_PREFIX))
            assertTrue(storedUser.startsWith(ENCRYPTED_VALUE_PREFIX))
            assertFalse(storedSession.contains("secret-access-token"))
            assertFalse(storedUser.contains("enc@example.com"))

            scope.cancel()
            job.join()

            job = SupervisorJob()
            scope = CoroutineScope(dispatcher + job)
            dataStore = PreferenceDataStoreFactory.create(scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() })
            session = SessionManagerImpl(SecureTokenStorageImpl(dataStore, cipher))

            assertEquals(user, assertIs<SessionState.Authenticated>(session.sessionState.first()).user)
            assertEquals("secret-access-token", session.restoreSession()?.accessToken)
            assertEquals(user, session.restoreUser())
        } finally {
            scope.cancel()
            job.join()
            file.delete()
        }
    }

    @Test fun legacyPlaintextSessionMigratesToEncryptedOnRead() = runTest {
        val file = File.createTempFile("lenny-migrate-session-", ".preferences_pb")
        file.delete()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val job = SupervisorJob()
        val scope = CoroutineScope(dispatcher + job)
        val cipher = JvmAesGcmTokenCipher()
        try {
            val dataStore = PreferenceDataStoreFactory.create(scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() })
            // Seed legacy unencrypted JSON directly.
            val legacyStorage = SecureTokenStorageImpl(dataStore)
            val user = User("legacy-1", "legacy@example.com", AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER))
            legacyStorage.saveSession(
                AuthSession("Bearer", "legacy-access", "2099-01-01T00:00:00Z",
                    "legacy-refresh", "2099-01-01T00:00:00Z"),
                user
            )

            val encryptedManager = SessionManagerImpl(SecureTokenStorageImpl(dataStore, cipher))
            assertEquals(user, assertIs<SessionState.Authenticated>(encryptedManager.sessionState.first()).user)
            assertEquals("legacy-access", encryptedManager.restoreSession()?.accessToken)
            assertEquals(user, encryptedManager.restoreUser())

            val migratedPrefs = dataStore.data.first()
            assertTrue(migratedPrefs[stringPreferencesKey("auth_session")]?.startsWith(ENCRYPTED_VALUE_PREFIX) == true)
            assertTrue(migratedPrefs[stringPreferencesKey("auth_user")]?.startsWith(ENCRYPTED_VALUE_PREFIX) == true)
            assertEquals("legacy-access", encryptedManager.restoreSession()?.accessToken)
        } finally {
            scope.cancel()
            job.join()
            file.delete()
        }
    }

    @Test fun corruptedCiphertextOrRotatedKeyFallsBackToUnauthenticated() = runTest {
        val file = File.createTempFile("lenny-corrupt-session-", ".preferences_pb")
        file.delete()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val job = SupervisorJob()
        val scope = CoroutineScope(dispatcher + job)
        try {
            val dataStore = PreferenceDataStoreFactory.create(scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() })
            val originalCipher = JvmAesGcmTokenCipher()
            val session = SessionManagerImpl(SecureTokenStorageImpl(dataStore, originalCipher))
            val user = User("account-2", "u@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER))
            session.saveSession(user, AuthSession("Bearer", "access", "2099-01-01T00:00:00Z",
                "refresh", "2099-01-01T00:00:00Z"))

            // Corrupted ciphertext in DataStore.
            dataStore.edit { it[stringPreferencesKey("auth_session")] = "${ENCRYPTED_VALUE_PREFIX}not-valid-base64!!!" }
            assertEquals(SessionState.Unauthenticated, session.sessionState.first())
            assertNull(session.restoreSession())

            // Re-save with original key, then attempt read with a different key.
            session.saveSession(user, AuthSession("Bearer", "access", "2099-01-01T00:00:00Z",
                "refresh", "2099-01-01T00:00:00Z"))
            val rotatedKeySession = SessionManagerImpl(SecureTokenStorageImpl(dataStore, JvmAesGcmTokenCipher()))
            assertEquals(SessionState.Unauthenticated, rotatedKeySession.sessionState.first())
            assertNull(rotatedKeySession.restoreSession())
            assertNull(rotatedKeySession.restoreUser())
        } finally {
            scope.cancel()
            job.join()
            file.delete()
        }
    }
}

@OptIn(ExperimentalEncodingApi::class)
private class JvmAesGcmTokenCipher : TokenCipher {
    private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val random = SecureRandom()

    override fun encrypt(plaintext: String): String {
        val iv = ByteArray(12).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plaintext.encodeToByteArray())
        return ENCRYPTED_VALUE_PREFIX + Base64.Default.encode(iv + encrypted)
    }

    override fun decrypt(ciphertext: String): String? {
        if (!ciphertext.startsWith(ENCRYPTED_VALUE_PREFIX)) return null
        val combined = runCatching {
            Base64.Default.decode(ciphertext.removePrefix(ENCRYPTED_VALUE_PREFIX))
        }.getOrNull() ?: return null
        if (combined.size <= 12) return null
        val iv = combined.copyOfRange(0, 12)
        val encrypted = combined.copyOfRange(12, combined.size)
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(encrypted).decodeToString()
        }.getOrNull()
    }
}
