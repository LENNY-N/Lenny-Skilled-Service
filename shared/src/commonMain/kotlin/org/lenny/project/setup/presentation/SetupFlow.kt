package org.lenny.project.setup.presentation

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityScreen
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupScreen
import org.lenny.project.setup.presentation.experience.ProviderExperienceScreen
import org.lenny.project.setup.presentation.providerprofile.components.ProviderSetupNavigation
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetUpScreen
import org.lenny.project.setup.presentation.verification.ProviderVerificationScreen

// Kept as a compatibility entry point for the existing auth/catalog flow callers.
@Composable
fun ProfileSetupFlow(
    isProvider: Boolean,
    verifiedPhone: String?,
    onBackToAuth: () -> Unit,
    onComplete: () -> Unit,
    onPickProfilePhoto: () -> Unit = {},
    onTakeProfilePhoto: () -> Unit = {},
    onPickDocument: () -> Unit = {},
    onPickCv: () -> Unit = {},
    onPickQualificationDocument: () -> Unit = {},
    onPickWorkPhoto: () -> Unit = {}
) {
    if (!isProvider) {
        val navController = rememberNavController()
        CustomerProfileSetupScreen(onBack = { navController.popBackStack() }, onContinue = {})
        return
    }
    val model: ProviderSetupViewModel = koinViewModel(viewModelStoreOwner = rememberSetupViewModelStoreOwner())
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(model, state.navigation) {
        when (model.takeNavigation()) {
            ProviderSetupNavigation.Exit -> onBackToAuth()
            ProviderSetupNavigation.Finished -> onComplete()
            else -> Unit // Step changes render from the shared state below.
        }
    }
    when (state.currentStep) {
        ProviderSetupStep.PROFILE -> ProviderProfileSetUpScreen(model)
        ProviderSetupStep.AVAILABILITY -> ProviderAvailabilityScreen(model)
        ProviderSetupStep.EXPERIENCE -> ProviderExperienceScreen(model)
        ProviderSetupStep.VERIFICATION -> ProviderVerificationScreen(model)
    }
}
