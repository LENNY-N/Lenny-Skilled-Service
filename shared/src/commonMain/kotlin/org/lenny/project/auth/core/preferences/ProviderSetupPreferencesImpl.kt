package org.lenny.project.auth.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lenny.project.setup.domain.model.ProviderExperienceDraft
import org.lenny.project.setup.domain.model.ProviderSetupDefaults

class ProviderSetupPreferencesImpl(private val dataStore: DataStore<Preferences>) : ProviderSetupPreferences {
    private val json = Json { ignoreUnknownKeys = true }
    private fun defaultsKey(id: String) = stringPreferencesKey("provider_${id}_setup_defaults")
    private fun experienceKey(id: String) = stringPreferencesKey("provider_${id}_experience_draft")
    private fun completedKey(id: String) = booleanPreferencesKey("provider_${id}_mock_setup_completed")

    override suspend fun getDefaults(accountId: String): ProviderSetupDefaults =
        dataStore.data.first()[defaultsKey(accountId)]?.let { json.decodeFromString(it) } ?: ProviderSetupDefaults()

    override suspend fun saveDefaults(accountId: String, defaults: ProviderSetupDefaults) {
        dataStore.edit { it[defaultsKey(accountId)] = json.encodeToString(defaults) }
    }

    override suspend fun getExperienceDraft(accountId: String): ProviderExperienceDraft =
        dataStore.data.first()[experienceKey(accountId)]?.let { json.decodeFromString(it) } ?: ProviderExperienceDraft()

    override suspend fun saveExperienceDraft(accountId: String, draft: ProviderExperienceDraft) {
        dataStore.edit { it[experienceKey(accountId)] = json.encodeToString(draft) }
    }

    override suspend fun isMockCompleted(accountId: String): Boolean =
        dataStore.data.first()[completedKey(accountId)] ?: false

    override suspend fun setMockCompleted(accountId: String, completed: Boolean) {
        dataStore.edit { it[completedKey(accountId)] = completed }
    }
}
