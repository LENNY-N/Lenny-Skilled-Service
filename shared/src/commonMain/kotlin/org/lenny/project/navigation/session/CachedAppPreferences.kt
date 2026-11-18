package org.lenny.project.navigation.session

import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.profile.domain.ProfilePreferences

data class CachedAppPreferences(
    val accountId: String? = null,
    val onboardingSeen: Boolean = false,
    val selectedRole: AccountRole? = null,
    val onboardingPassed: Boolean = false,
    val preferredLanguage: AppLanguage = AppLanguage.ENGLISH,
    val profilePreferences: ProfilePreferences? = null,
    val customerIdUploadPending: Boolean = false,
    val customerServiceArea: ServiceArea? = null,
    val providerSetupStep: ProviderSetupStep? = null,
    val providerServiceAreaName: String? = null
)
