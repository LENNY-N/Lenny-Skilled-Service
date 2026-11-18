package org.lenny.project.auth.core.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.auth.domain.model.User

class SecureTokenStorageImpl(
    private val dataStore: DataStore<Preferences>
) : SecureTokenStorage {

    private companion object {
        val SESSION_KEY = stringPreferencesKey("auth_session")
        val USER_KEY = stringPreferencesKey("auth_user")
    }

    override val sessionState = dataStore.data.map { preferences ->
        val session = preferences[SESSION_KEY]?.let { serialized ->
            try {
                Json.decodeFromString(StoredSession.serializer(), serialized)
            } catch (_: kotlinx.serialization.SerializationException) {
                null
            }
        }
        val user = decodeUser(preferences[USER_KEY])
        if (session != null && session.accessToken.isNotBlank() &&
            session.refreshToken.isNotBlank() && user != null
        ) SessionState.Authenticated(user) else SessionState.Unauthenticated
    }.distinctUntilChanged()

    override suspend fun saveSession(session: AuthSession, user: User) {
        val storedSession = StoredSession(
            tokenType = session.tokenType,
            accessToken = session.accessToken,
            accessTokenExpiresAt = session.accessTokenExpiresAt,
            refreshToken = session.refreshToken,
            refreshTokenExpiresAt = session.refreshTokenExpiresAt
        )

        val storedUser = StoredUser(
            id = user.id,
            email = user.email,
            status = user.status.name,
            roles = user.roles.map { it.name },
            phone = user.phone,
            fullName = user.fullName,
            profilePhotoUrl = user.profilePhotoUrl,
            emailVerified = user.contactVerification.emailVerified,
            phoneVerified = user.contactVerification.phoneVerified
        )

        dataStore.edit { preferences ->
            preferences[SESSION_KEY] = Json.encodeToString(StoredSession.serializer(), storedSession)
            preferences[USER_KEY] = Json.encodeToString(StoredUser.serializer(), storedUser)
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

    override suspend fun getUser(): User? = decodeUser(dataStore.data.first()[USER_KEY])

    private fun decodeUser(serialized: String?): User? {
        if (serialized == null) return null

        val stored = try {
            Json.decodeFromString(StoredUser.serializer(), serialized)
        } catch (_: Exception) {
            return null
        }

        return User(
            id = stored.id,
            email = stored.email,
            status = AccountStatus.entries.firstOrNull { it.name == stored.status }
                ?: AccountStatus.ACTIVE,
            roles = stored.roles
                .mapNotNull { name -> AccountRole.entries.firstOrNull { it.name == name } }
                .toSet(),
            phone = stored.phone,
            fullName = stored.fullName,
            profilePhotoUrl = stored.profilePhotoUrl,
            contactVerification = ContactVerification(
                emailVerified = stored.emailVerified,
                phoneVerified = stored.phoneVerified
            )
        )
    }

    override suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(SESSION_KEY)
            preferences.remove(USER_KEY)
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

@Serializable
private data class StoredUser(
    val id: String,
    val email: String?,
    val status: String,
    val roles: List<String>,
    val phone: String?,
    val fullName: String?,
    val profilePhotoUrl: String?,
    val emailVerified: Boolean,
    val phoneVerified: Boolean
)
