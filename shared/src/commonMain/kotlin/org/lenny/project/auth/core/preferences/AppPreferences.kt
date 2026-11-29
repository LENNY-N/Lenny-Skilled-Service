package org.lenny.project.auth.core.preferences


import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.lenny.project.auth.domain.model.AccountRole

data class AppPreferencesSnapshot(
    val onboardingSeen: Boolean = false,
    val selectedRole: AccountRole? = null,
    val providerSetupStep: ProviderSetupStep? = null,
    val customerSetupComplete: Boolean = false,
    val providerSetupComplete: Boolean = false
)

interface AppPreferences {

    // Introductory walkthrough

    suspend fun hasSeenOnboarding(): Boolean

    suspend fun setOnboardingSeen(seen: Boolean)

    // Selected account role

    suspend fun getSelectedRole(
        accountId: String
    ): AccountRole?
    suspend fun completeProviderSetup(accountId: String)
    suspend fun saveSelectedRole(
        accountId: String,
        role: AccountRole
    )

    // Provider setup progress

    suspend fun getProviderSetupStep(
        accountId: String
    ): ProviderSetupStep?

    suspend fun saveProviderSetupStep(
        accountId: String,
        step: ProviderSetupStep
    )

    suspend fun clearProviderSetupStep(
        accountId: String
    )

    // Setup completion cache per account & role

    suspend fun isSetupComplete(
        accountId: String,
        role: AccountRole
    ): Boolean

    suspend fun setSetupComplete(
        accountId: String,
        role: AccountRole,
        complete: Boolean
    )

    fun observeAccount(accountId: String?): Flow<AppPreferencesSnapshot> = flow {
        val seen = hasSeenOnboarding()
        if (accountId == null) {
            emit(AppPreferencesSnapshot(onboardingSeen = seen))
        } else {
            emit(
                AppPreferencesSnapshot(
                    onboardingSeen = seen,
                    selectedRole = getSelectedRole(accountId),
                    providerSetupStep = getProviderSetupStep(accountId),
                    customerSetupComplete = isSetupComplete(accountId, AccountRole.CUSTOMER),
                    providerSetupComplete = isSetupComplete(accountId, AccountRole.SERVICE_PROVIDER)
                )
            )
        }
    }

}

enum class ProviderSetupStep {
    PROFILE,
    AVAILABILITY,
    EXPERIENCE,
    VERIFICATION
}
