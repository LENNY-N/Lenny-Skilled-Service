package org.lenny.project.auth.core.preferences


import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CustomerSetupPreferencesImpl(
    private val dataStore: DataStore<Preferences>
) : CustomerSetupPreferences {

    private fun languageKey(accountId: String) =
        stringPreferencesKey("customer_${accountId}_language")

    private fun serviceAreaIdKey(accountId: String) =
        stringPreferencesKey("customer_${accountId}_service_area_id")

    private fun serviceAreaNameKey(accountId: String) =
        stringPreferencesKey("customer_${accountId}_service_area_name")

    private fun idUploadPendingKey(accountId: String) =
        booleanPreferencesKey("customer_id_upload_pending_$accountId")

    override suspend fun getDefaults(
        accountId: String
    ): CustomerSetupDefaults = decodeDefaults(dataStore.data.first(), accountId)

    override suspend fun saveDefaults(
        accountId: String,
        defaults: CustomerSetupDefaults
    ) {
        dataStore.edit { preferences ->

            val language = defaults.preferredLanguage
            val serviceArea = defaults.serviceArea

            if (language != null) {
                preferences[languageKey(accountId)] = language
            } else {
                preferences.remove(languageKey(accountId))
            }

            if (serviceArea != null) {
                preferences[serviceAreaIdKey(accountId)] =
                    serviceArea.id

                preferences[serviceAreaNameKey(accountId)] =
                    serviceArea.name
            } else {
                preferences.remove(serviceAreaIdKey(accountId))
                preferences.remove(serviceAreaNameKey(accountId))
            }
        }
    }
    override suspend fun isCustomerIdUploadPending(
        accountId: String
    ): Boolean {
        return dataStore.data.first()[idUploadPendingKey(accountId)] ?: false
    }

    override suspend fun setCustomerIdUploadPending(
        accountId: String,
        pending: Boolean
    ) {
        dataStore.edit { preferences ->
            preferences[idUploadPendingKey(accountId)] = pending
        }
    }

    override fun observeDefaults(accountId: String): Flow<CustomerSetupDefaults> =
        dataStore.data.map { decodeDefaults(it, accountId) }.distinctUntilChanged()

    override fun observeIdUploadPending(accountId: String): Flow<Boolean> =
        dataStore.data.map { it[idUploadPendingKey(accountId)] ?: false }.distinctUntilChanged()

    private fun decodeDefaults(preferences: Preferences, accountId: String): CustomerSetupDefaults {
        val areaId = preferences[serviceAreaIdKey(accountId)]
        val areaName = preferences[serviceAreaNameKey(accountId)]

        val serviceArea = if (areaId != null && areaName != null) {
            ServiceArea(
                id = areaId,
                name = areaName
            )
        } else {
            null
        }

        return CustomerSetupDefaults(
            preferredLanguage = preferences[languageKey(accountId)],
            serviceArea = serviceArea
        )
    }
}