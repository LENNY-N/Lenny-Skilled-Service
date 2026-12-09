package org.lenny.project.auth.core.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.AuthSession
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.auth.domain.model.User

class SecureTokenStorageImpl(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher = NoOpTokenCipher
) : SecureTokenStorage {

    private companion object {
        val SESSION_KEY = stringPreferencesKey("auth_session")
        val USER_KEY = stringPreferencesKey("auth_user")
    }

    private data class DecodedEntry<T>(
        val value: T,
        val isLegacyPlaintext: Boolean
    )

    override val sessionState = dataStore.data.map { preferences ->
        val session = decodeEntry(preferences[SESSION_KEY], StoredSession.serializer())?.value
        val user = decodeUser(preferences[USER_KEY])?.value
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
            phoneVerified = user.contactVerification.phoneVerified,
            marketplaceMode = user.marketplaceMode?.name,
            canSwitchMarketplaceMode = user.canSwitchMarketplaceMode
        )

        val sessionJson = Json.encodeToString(StoredSession.serializer(), storedSession)
        val userJson = Json.encodeToString(StoredUser.serializer(), storedUser)

        dataStore.edit { preferences ->
            preferences[SESSION_KEY] = tokenCipher.encrypt(sessionJson)
            preferences[USER_KEY] = tokenCipher.encrypt(userJson)
        }
    }

    override suspend fun getSession(): AuthSession? {
        val raw = dataStore.data.first()[SESSION_KEY] ?: return null
        val decoded = decodeEntry(raw, StoredSession.serializer()) ?: return null

        if (decoded.isLegacyPlaintext) {
            migrateKeyIfNeeded(SESSION_KEY, raw)
        }

        val session = decoded.value
        return AuthSession(
            tokenType = session.tokenType,
            accessToken = session.accessToken,
            accessTokenExpiresAt = session.accessTokenExpiresAt,
            refreshToken = session.refreshToken,
            refreshTokenExpiresAt = session.refreshTokenExpiresAt
        )
    }

    override suspend fun getUser(): User? {
        val raw = dataStore.data.first()[USER_KEY] ?: return null
        val decoded = decodeUser(raw) ?: return null

        if (decoded.isLegacyPlaintext) {
            migrateKeyIfNeeded(USER_KEY, raw)
        }

        return decoded.value
    }

    private fun decodeUser(raw: String?): DecodedEntry<User>? {
        val decoded = decodeEntry(raw, StoredUser.serializer()) ?: return null
        val stored = decoded.value
        val user = User(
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
            marketplaceMode = AccountRole.entries.firstOrNull { it.name == stored.marketplaceMode },
            canSwitchMarketplaceMode = stored.canSwitchMarketplaceMode,
            contactVerification = ContactVerification(
                emailVerified = stored.emailVerified,
                phoneVerified = stored.phoneVerified
            )
        )
        return DecodedEntry(user, decoded.isLegacyPlaintext)
    }

    private fun <T> decodeEntry(raw: String?, serializer: KSerializer<T>): DecodedEntry<T>? {
        if (raw == null) return null

        val isLegacyPlaintext = !raw.startsWith(ENCRYPTED_VALUE_PREFIX)
        val jsonPayload = if (isLegacyPlaintext) {
            raw
        } else {
            tokenCipher.decrypt(raw) ?: return null
        }

        val parsed = try {
            Json.decodeFromString(serializer, jsonPayload)
        } catch (_: Exception) {
            return null
        }

        return DecodedEntry(parsed, isLegacyPlaintext)
    }

    private suspend fun migrateKeyIfNeeded(key: Preferences.Key<String>, legacyPlaintext: String) {
        val encrypted = tokenCipher.encrypt(legacyPlaintext)
        if (encrypted == legacyPlaintext) return
        dataStore.edit { preferences ->
            if (preferences[key] == legacyPlaintext) {
                preferences[key] = encrypted
            }
        }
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
    val phoneVerified: Boolean,
    val marketplaceMode: String? = null,
    val canSwitchMarketplaceMode: Boolean? = null
)
