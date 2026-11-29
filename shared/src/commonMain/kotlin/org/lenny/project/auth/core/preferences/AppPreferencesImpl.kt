package org.lenny.project.auth.core.preferences


import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

    private fun setupCompleteKey(accountId: String, role: AccountRole) =
        booleanPreferencesKey("account_${accountId}_${role.name.lowercase()}_setup_complete")

    override suspend fun hasSeenOnboarding(): Boolean {
        return dataStore.data.first()[ONBOARDING_SEEN] ?: false
    }

    override suspend fun setOnboardingSeen(seen: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_SEEN] = seen
        }
    }
    override suspend fun completeProviderSetup(accountId: String) {
        dataStore.edit { preferences ->
            preferences.remove(providerSetupStepKey(accountId))
            preferences[
                setupCompleteKey(accountId, AccountRole.SERVICE_PROVIDER)
            ] = true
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

    override suspend fun isSetupComplete(
        accountId: String,
        role: AccountRole
    ): Boolean {
        return dataStore.data.first()[setupCompleteKey(accountId, role)] ?: false
    }

    override suspend fun setSetupComplete(
        accountId: String,
        role: AccountRole,
        complete: Boolean
    ) {
        dataStore.edit { preferences ->
            preferences[setupCompleteKey(accountId, role)] = complete
        }
    }

    override fun observeAccount(accountId: String?): Flow<AppPreferencesSnapshot> =
        dataStore.data.map { preferences ->
            val seen = preferences[ONBOARDING_SEEN] ?: false
            if (accountId == null) {
                AppPreferencesSnapshot(onboardingSeen = seen)
            } else {
                AppPreferencesSnapshot(
                    onboardingSeen = seen,
                    selectedRole = AccountRole.entries.firstOrNull {
                        it.name == preferences[selectedRoleKey(accountId)]
                    },
                    providerSetupStep = ProviderSetupStep.entries.firstOrNull {
                        it.name == preferences[providerSetupStepKey(accountId)]
                    },
                    customerSetupComplete = preferences[setupCompleteKey(accountId, AccountRole.CUSTOMER)] ?: false,
                    providerSetupComplete = preferences[setupCompleteKey(accountId, AccountRole.SERVICE_PROVIDER)] ?: false
                )
            }
        }.distinctUntilChanged()

}