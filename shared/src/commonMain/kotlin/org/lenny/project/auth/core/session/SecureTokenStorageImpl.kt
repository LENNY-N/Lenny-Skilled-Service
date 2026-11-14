package org.lenny.project.auth.core.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.lenny.project.auth.domain.model.AuthSession

class SecureTokenStorageImpl(
    private val dataStore: DataStore<Preferences>
) : SecureTokenStorage {

    private companion object {
        val SESSION_KEY = stringPreferencesKey("auth_session")
    }

    override suspend fun saveSession(session: AuthSession) {
        val storedSession = StoredSession(
            tokenType = session.tokenType,
            accessToken = session.accessToken,
            accessTokenExpiresAt = session.accessTokenExpiresAt,
            refreshToken = session.refreshToken,
            refreshTokenExpiresAt = session.refreshTokenExpiresAt
        )

        dataStore.edit { preferences ->
            preferences[SESSION_KEY] =
                Json.encodeToString(
                    StoredSession.serializer(),
                    storedSession
                )
        }
    }

    override suspend fun getSession(): AuthSession? {
        val serialized = dataStore.data.first()[SESSION_KEY]
            ?: return null

        val session = Json.decodeFromString(
            StoredSession.serializer(),
            serialized
        )

        return AuthSession(
            tokenType = session.tokenType,
            accessToken = session.accessToken,
            accessTokenExpiresAt = session.accessTokenExpiresAt,
            refreshToken = session.refreshToken,
            refreshTokenExpiresAt = session.refreshTokenExpiresAt
        )
    }

    override suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(SESSION_KEY)
        }
    }
}

@Serializable
private data class StoredSession(
    val tokenType: String,
    val accessToken: String,
    val accessTokenExpiresAt: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String
)