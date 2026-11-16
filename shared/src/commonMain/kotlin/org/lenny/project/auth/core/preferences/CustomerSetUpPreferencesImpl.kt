package org.lenny.project.auth.core.preferences


import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

class CustomerSetupPreferencesImpl(
    private val dataStore: DataStore<Preferences>
) : CustomerSetupPreferences {

    private fun languageKey(accountId: String) =
        stringPreferencesKey("customer_${accountId}_language")

    private fun serviceAreaIdKey(accountId: String) =
        stringPreferencesKey("customer_${accountId}_service_area_id")

    private fun serviceAreaNameKey(accountId: String) =
        stringPreferencesKey("customer_${accountId}_service_area_name")

    override suspend fun getDefaults(
        accountId: String
    ): CustomerSetupDefaults {

        val preferences = dataStore.data.first()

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
        val key = booleanPreferencesKey(
            "customer_id_upload_pending_$accountId"
        )

        return dataStore.data.first()[key] ?: false
    }

    override suspend fun setCustomerIdUploadPending(
        accountId: String,
        pending: Boolean
    ) {
        val key = booleanPreferencesKey(
            "customer_id_upload_pending_$accountId"
        )

        dataStore.edit { preferences ->
            preferences[key] = pending
        }
    }
}