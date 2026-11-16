package org.lenny.project.auth.core.preferences


import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import org.lenny.project.auth.domain.model.AccountRole

class AppPreferencesImpl(
    private val dataStore: DataStore<Preferences>
) : AppPreferences {

    private companion object {
        val ONBOARDING_SEEN =
            booleanPreferencesKey("onboarding_seen")
    }

    private fun selectedRoleKey(accountId: String) =
        stringPreferencesKey("account_${accountId}_selected_role")

    private fun providerSetupStepKey(accountId: String) =
        stringPreferencesKey("account_${accountId}_provider_setup_step")

    override suspend fun hasSeenOnboarding(): Boolean {
        return dataStore.data.first()[ONBOARDING_SEEN] ?: false
    }

    override suspend fun setOnboardingSeen(seen: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_SEEN] = seen
        }
    }

    override suspend fun getSelectedRole(
        accountId: String
    ): AccountRole? {
        val value = dataStore.data.first()[
            selectedRoleKey(accountId)
        ]

        return AccountRole.entries.firstOrNull {
            it.name == value
        }
    }

    override suspend fun saveSelectedRole(
        accountId: String,
        role: AccountRole
    ) {
        dataStore.edit { preferences ->
            preferences[selectedRoleKey(accountId)] = role.name
        }
    }

    override suspend fun getProviderSetupStep(
        accountId: String
    ): ProviderSetupStep? {
        val value = dataStore.data.first()[
            providerSetupStepKey(accountId)
        ]

        return ProviderSetupStep.entries.firstOrNull {
            it.name == value
        }
    }

    override suspend fun saveProviderSetupStep(
        accountId: String,
        step: ProviderSetupStep
    ) {
        dataStore.edit { preferences ->
            preferences[providerSetupStepKey(accountId)] = step.name
        }
    }

    override suspend fun clearProviderSetupStep(
        accountId: String
    ) {
        dataStore.edit { preferences ->
            preferences.remove(providerSetupStepKey(accountId))
        }
    }

}