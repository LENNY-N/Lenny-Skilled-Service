package org.lenny.project.language.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.domain.AppLanguagePreferences
import org.lenny.project.profile.domain.ProfilePreferences

class AppLanguagePreferencesImpl(private val dataStore: DataStore<Preferences>) : AppLanguagePreferences {
    private val json = Json { ignoreUnknownKeys = true }

    private val guestLanguageKey = stringPreferencesKey("guest_app_language")
    private fun key(accountId: String) = stringPreferencesKey("account_${accountId}_app_language")
    private fun profilePreferencesKey(accountId: String) = stringPreferencesKey("account_${accountId}_profile_preferences")

    override suspend fun readGuestLanguage(): AppLanguage? =
        AppLanguage.fromCode(dataStore.data.first()[guestLanguageKey])

    override suspend fun writeGuestLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[guestLanguageKey] = language.code
        }
    }

    override suspend fun read(accountId: String): AppLanguage? {
        val prefs = dataStore.data.first()
        return AppLanguage.fromCode(prefs[key(accountId)])
            ?: decodeProfilePreferences(prefs[profilePreferencesKey(accountId)])
                ?.let { AppLanguage.fromCode(it.preferredLanguage) }
    }

    override suspend fun write(accountId: String, language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[key(accountId)] = language.code
            decodeProfilePreferences(prefs[profilePreferencesKey(accountId)])?.let { existing ->
                prefs[profilePreferencesKey(accountId)] = json.encodeToString(
                    StoredProfilePreferences(
                        preferredLanguage = language.accountCode,
                        marketplaceNotificationsEnabled = existing.marketplaceNotificationsEnabled,
                        communicationNotificationsEnabled = existing.communicationNotificationsEnabled,
                        supportNotificationsEnabled = existing.supportNotificationsEnabled
                    )
                )
            }
        }
    }

    override suspend fun readProfilePreferences(accountId: String): ProfilePreferences? =
        decodeProfilePreferences(dataStore.data.first()[profilePreferencesKey(accountId)])

    override suspend fun writeProfilePreferences(accountId: String, preferences: ProfilePreferences) {
        dataStore.edit { prefs ->
            prefs[profilePreferencesKey(accountId)] = json.encodeToString(
                StoredProfilePreferences(
                    preferredLanguage = preferences.preferredLanguage,
                    marketplaceNotificationsEnabled = preferences.marketplaceNotificationsEnabled,
                    communicationNotificationsEnabled = preferences.communicationNotificationsEnabled,
                    supportNotificationsEnabled = preferences.supportNotificationsEnabled
                )
            )
            AppLanguage.fromCode(preferences.preferredLanguage)?.let { lang ->
                prefs[key(accountId)] = lang.code
            }
        }
    }

    override fun observeProfilePreferences(accountId: String): Flow<ProfilePreferences?> =
        dataStore.data.map { prefs ->
            decodeProfilePreferences(prefs[profilePreferencesKey(accountId)])
        }.distinctUntilChanged()

    override fun observeLanguage(accountId: String): Flow<AppLanguage?> =
        dataStore.data.map { prefs ->
            AppLanguage.fromCode(prefs[key(accountId)])
                ?: decodeProfilePreferences(prefs[profilePreferencesKey(accountId)])
                    ?.let { AppLanguage.fromCode(it.preferredLanguage) }
        }.distinctUntilChanged()

    private fun decodeProfilePreferences(raw: String?): ProfilePreferences? {
        if (raw.isNullOrBlank()) return null
        return try {
            json.decodeFromString(StoredProfilePreferences.serializer(), raw).domain()
        } catch (_: Exception) {
            null
        }
    }
}

@Serializable
private data class StoredProfilePreferences(
    val preferredLanguage: String,
    val marketplaceNotificationsEnabled: Boolean,
    val communicationNotificationsEnabled: Boolean,
    val supportNotificationsEnabled: Boolean
) {
    fun domain() = ProfilePreferences(
        preferredLanguage = preferredLanguage,
        marketplaceNotificationsEnabled = marketplaceNotificationsEnabled,
        communicationNotificationsEnabled = communicationNotificationsEnabled,
        supportNotificationsEnabled = supportNotificationsEnabled
    )
}
