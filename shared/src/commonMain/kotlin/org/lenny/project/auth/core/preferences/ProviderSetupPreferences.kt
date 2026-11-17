package org.lenny.project.auth.core.preferences

import org.lenny.project.setup.domain.model.ProviderExperienceDraft
import org.lenny.project.setup.domain.model.ProviderSetupDefaults

interface ProviderSetupPreferences {
    suspend fun getDefaults(accountId: String): ProviderSetupDefaults
    suspend fun saveDefaults(accountId: String, defaults: ProviderSetupDefaults)
    suspend fun getExperienceDraft(accountId: String): ProviderExperienceDraft
    suspend fun saveExperienceDraft(accountId: String, draft: ProviderExperienceDraft)
    suspend fun isMockCompleted(accountId: String): Boolean
    suspend fun setMockCompleted(accountId: String, completed: Boolean)
}
