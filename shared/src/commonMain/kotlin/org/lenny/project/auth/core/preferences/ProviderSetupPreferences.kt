package org.lenny.project.auth.core.preferences

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.lenny.project.setup.domain.model.ProviderExperienceDraft
import org.lenny.project.setup.domain.model.ProviderSetupDefaults

interface ProviderSetupPreferences {
    suspend fun getDefaults(accountId: String): ProviderSetupDefaults
    suspend fun saveDefaults(accountId: String, defaults: ProviderSetupDefaults)
    suspend fun getExperienceDraft(accountId: String): ProviderExperienceDraft
    suspend fun saveExperienceDraft(accountId: String, draft: ProviderExperienceDraft)
    fun observeDefaults(accountId: String): Flow<ProviderSetupDefaults> = flow {
        emit(getDefaults(accountId))
    }
}
