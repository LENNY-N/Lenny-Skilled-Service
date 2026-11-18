package org.lenny.project.setup.presentation.verification

import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.components.*
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel

@Composable
fun ProviderVerificationScreen(viewModel: ProviderSetupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    ProviderSetupFilePicker(viewModel)

    val verification = state.verification
    val editable = !state.isBusy && !state.initializationFailed
    ProfilePage(
        title = stringResource(Res.string.provider_setup_title), subtitle = stringResource(Res.string.provider_setup_verification),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.VERIFICATION)) },
        buttonText = stringResource(if (verification.isSubmitting) Res.string.provider_setup_saving else Res.string.provider_setup_submit),
        onContinue = { onEvent(ProviderSetupUiEvent.VerificationSubmitClicked) },
        continueEnabled = editable && verification.identity != null
    ) {
        ProviderSetupStatus(state, verification.error, onEvent)
        Hint(stringResource(Res.string.provider_setup_submission_notice))
        Section(stringResource(Res.string.provider_setup_document_type))
        listOf(
            "Government ID" to Res.string.provider_setup_government_id,
            "Kebele ID Card" to Res.string.provider_setup_kebele_id,
            "Valid Passport" to Res.string.provider_setup_passport,
            "Renewed Driver's License" to Res.string.provider_setup_driver_license
        ).forEach { (type, label) ->
            FilterChip(selected = verification.documentType == type,
                onClick = { onEvent(ProviderSetupUiEvent.DocumentTypeChanged(type)) }, label = { Text(stringResource(label)) }, enabled = editable)
        }
        OutlinedButton(onClick = { onEvent(ProviderSetupUiEvent.PickDocument(ProviderDocumentKind.IDENTITY)) }, enabled = editable) {
            Text(stringResource(Res.string.provider_setup_pick_id))
        }
        Hint(stringResource(Res.string.provider_setup_files_local))
        verification.identity?.let { document ->
            UploadedFileCard(
                fileName = document.name, fileSize = stringResource(Res.string.provider_setup_file_selected, document.sizeBytes / 1024),
                uploadedAt = stringResource(Res.string.provider_setup_files_local),
                onReplace = { onEvent(ProviderSetupUiEvent.PickDocument(ProviderDocumentKind.IDENTITY)) },
                onRemove = { onEvent(ProviderSetupUiEvent.RemoveDocument()) }
            )
        }
        Section(stringResource(Res.string.provider_setup_supporting))
        ProviderSupportingDocuments(state, onEvent)
        TextButton(onClick = { onEvent(ProviderSetupUiEvent.VerificationSkipClicked) }, enabled = editable) {
            Text(stringResource(Res.string.provider_setup_skip))
        }
    }
}
