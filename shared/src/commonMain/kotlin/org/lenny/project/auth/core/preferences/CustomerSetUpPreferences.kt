package org.lenny.project.auth.core.preferences

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class ServiceArea(
    val id: String,
    val name: String
)

data class CustomerSetupDefaults(
    val preferredLanguage: String? = null,
    val serviceArea: ServiceArea? = null
)

interface CustomerSetupPreferences {

    suspend fun getDefaults(
        accountId: String
    ): CustomerSetupDefaults

    suspend fun saveDefaults(
        accountId: String,
        defaults: CustomerSetupDefaults
    )
    suspend fun isCustomerIdUploadPending(accountId: String): Boolean

    suspend fun setCustomerIdUploadPending(
        accountId: String,
        pending: Boolean
    )

    fun observeDefaults(accountId: String): Flow<CustomerSetupDefaults> = flow {
        emit(getDefaults(accountId))
    }

    fun observeIdUploadPending(accountId: String): Flow<Boolean> = flow {
        emit(isCustomerIdUploadPending(accountId))
    }
}