package org.lenny.project.auth.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lenny.project.setup.domain.model.ProviderExperienceDraft
import org.lenny.project.setup.domain.model.ProviderSetupDefaults

class ProviderSetupPreferencesImpl(private val dataStore: DataStore<Preferences>) : ProviderSetupPreferences {
    private val json = Json { ignoreUnknownKeys = true }
    private fun defaultsKey(id: String) = stringPreferencesKey("provider_${id}_setup_defaults")
    private fun experienceKey(id: String) = stringPreferencesKey("provider_${id}_experience_draft")

    override suspend fun getDefaults(accountId: String): ProviderSetupDefaults =
        decodeDefaults(dataStore.data.first()[defaultsKey(accountId)])

    override suspend fun saveDefaults(accountId: String, defaults: ProviderSetupDefaults) {
        dataStore.edit { it[defaultsKey(accountId)] = json.encodeToString(defaults) }
    }

    override suspend fun getExperienceDraft(accountId: String): ProviderExperienceDraft =
        dataStore.data.first()[experienceKey(accountId)]?.let { json.decodeFromString(it) } ?: ProviderExperienceDraft()

    override suspend fun saveExperienceDraft(accountId: String, draft: ProviderExperienceDraft) {
        dataStore.edit { it[experienceKey(accountId)] = json.encodeToString(draft) }
    }

    override fun observeDefaults(accountId: String): Flow<ProviderSetupDefaults> =
        dataStore.data.map { decodeDefaults(it[defaultsKey(accountId)]) }.distinctUntilChanged()

    private fun decodeDefaults(raw: String?): ProviderSetupDefaults =
        raw?.let { json.decodeFromString<ProviderSetupDefaults>(it) } ?: ProviderSetupDefaults()

}
