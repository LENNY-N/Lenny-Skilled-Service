package org.lenny.project.auth.core.preferences


import org.lenny.project.auth.domain.model.AccountRole

interface AppPreferences {

    // Introductory walkthrough

    suspend fun hasSeenOnboarding(): Boolean

    suspend fun setOnboardingSeen(seen: Boolean)

    // Selected account role

    suspend fun getSelectedRole(
        accountId: String
    ): AccountRole?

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

}

enum class ProviderSetupStep {
    PROFILE,
    VERIFICATION,
    AVAILABILITY,
    EXPERIENCE
}
