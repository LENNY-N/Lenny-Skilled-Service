package org.lenny.project.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityScreen
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityUiEvent
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityViewModel
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupScreen
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiEvent
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupViewModel
import org.lenny.project.setup.presentation.experience.ProviderExperienceScreen
import org.lenny.project.setup.presentation.experience.ProviderExperienceUiEvent
import org.lenny.project.setup.presentation.experience.ProviderExperienceUiState
import org.lenny.project.setup.presentation.experience.ProviderExperienceViewModel
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetUpScreen
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetupUiEvent
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetupViewModel
import org.lenny.project.setup.presentation.verification.ProviderVerificationScreen
import org.lenny.project.setup.presentation.verification.ProviderVerificationUiEvent
import org.lenny.project.setup.presentation.verification.ProviderVerificationViewModel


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
    var navController: NavHostController=rememberNavController()
    var page by remember { mutableIntStateOf(0) }
    val storeOwner = rememberSetupViewModelStoreOwner()

    if (!isProvider) {
        val model = viewModel(viewModelStoreOwner = storeOwner) { CustomerProfileSetupViewModel() }
        val state by model.uiState.collectAsStateWithLifecycle()
        CustomerProfileSetupScreen(
            onBack = { navController.popBackStack() },
            onNavigateToScreen = {}
        )
        return
    }

    when (page) {
        0 -> {
            val model = viewModel(viewModelStoreOwner = storeOwner) { ProviderProfileSetupViewModel() }
            val state by model.uiState.collectAsStateWithLifecycle()
            ProviderProfileSetUpScreen(
                fullName = state.fullName,
                onNameChange = { model.onEvent(ProviderProfileSetupUiEvent.NameChanged(it)) },
                phone = verifiedPhone,
                district = state.district,
                onDistrictChange = { model.onEvent(ProviderProfileSetupUiEvent.DistrictChanged(it)) },
                language = state.language,
                onLanguageChange = { model.onEvent(ProviderProfileSetupUiEvent.LanguageChanged(it)) },
                skills = state.skills,
                onSkillsChange = { model.onEvent(ProviderProfileSetupUiEvent.SkillsChanged(it)) },
                price = state.price,
                onPriceChange = { model.onEvent(ProviderProfileSetupUiEvent.PriceChanged(it)) },
                bio = state.bio,
                onBioChange = { model.onEvent(ProviderProfileSetupUiEvent.BioChanged(it)) },
                onPickPhoto = onPickProfilePhoto,
                onTakePhoto = onTakeProfilePhoto,
                category = state.category,
                onCategoryChanged = {},
                onBack = onBackToAuth,
                onContinue = { page = 1 },
                profileViewModel = model
            )
        }

        1 -> {
            val model = viewModel(viewModelStoreOwner = storeOwner) { ProviderVerificationViewModel() }
            val state by model.uiState.collectAsStateWithLifecycle()
            ProviderVerificationScreen(
                selectedDocumentType = state.selectedDocumentType,
                onDocumentTypeChange = { model.onEvent(ProviderVerificationUiEvent.DocumentTypeChanged(it)) },
                onPickDocument = onPickDocument,
                onBack = { page = 0 },
                onContinue = { page = 2 }
            )
        }

        2 -> {
            val model = viewModel(viewModelStoreOwner = storeOwner) { ProviderAvailabilityViewModel() }
            val state by model.uiState.collectAsStateWithLifecycle()
            ProviderAvailabilityScreen(
                availableForJobs = state.availableForJobs,
                onAvailableForJobsChange = { model.onEvent(ProviderAvailabilityUiEvent.AvailabilityChanged(it)) },
                days = state.days,
                onDaysChange = { model.onEvent(ProviderAvailabilityUiEvent.DaysChanged(it)) },
                onBack = { page = 1 },
                onContinue = { page = 3 }
            )
        }

        else -> {
            val model = viewModel(viewModelStoreOwner = storeOwner) { ProviderExperienceViewModel() }
            val state by model.uiState.collectAsStateWithLifecycle()
            ProviderExperienceScreen(
                qualifications = state.qualifications,
                onRemoveQualification = { model.onEvent(ProviderExperienceUiEvent.RemoveQualification(it)) },
                work = state.work,
                onRemoveWork = { model.onEvent(ProviderExperienceUiEvent.RemoveWork(it)) },
                onPickCv = onPickCv,
                onPickQualificationDocument = onPickQualificationDocument,
                onPickWorkPhoto = onPickWorkPhoto,
                onAddQualification = { model.onEvent(ProviderExperienceUiEvent.ShowQualificationForm(true)) },
                onAddWork = { model.onEvent(ProviderExperienceUiEvent.ShowWorkForm(true)) },
                onBack = { page = 2 },
                onContinue = onComplete
            )
            ProviderExperienceDialogs(state, model::onEvent)
        }
    }
}

@Composable
private fun ProviderExperienceDialogs(
    state: ProviderExperienceUiState,
    onEvent: (ProviderExperienceUiEvent) -> Unit
) {
    if (state.showQualificationForm) {
        AlertDialog(
            onDismissRequest = { onEvent(ProviderExperienceUiEvent.ShowQualificationForm(false)) },
            title = { Text("Add qualification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        state.qualificationTitle,
                        { onEvent(ProviderExperienceUiEvent.QualificationTitleChanged(it)) },
                        label = { Text("Qualification") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        state.qualificationIssuer,
                        { onEvent(ProviderExperienceUiEvent.QualificationIssuerChanged(it)) },
                        label = { Text("Issuing institution") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { onEvent(ProviderExperienceUiEvent.AddQualification) }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ProviderExperienceUiEvent.ShowQualificationForm(false)) }) {
                    Text("Cancel")
                }
            }
        )
    }
    if (state.showWorkForm) {
        AlertDialog(
            onDismissRequest = { onEvent(ProviderExperienceUiEvent.ShowWorkForm(false)) },
            title = { Text("Add previous work") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        state.workTitle,
                        { onEvent(ProviderExperienceUiEvent.WorkTitleChanged(it)) },
                        label = { Text("Project title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        state.workDescription,
                        { onEvent(ProviderExperienceUiEvent.WorkDescriptionChanged(it)) },
                        label = { Text("Description") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { onEvent(ProviderExperienceUiEvent.AddWork) }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ProviderExperienceUiEvent.ShowWorkForm(false)) }) {
                    Text("Cancel")
                }
            }
        )
    }
}
