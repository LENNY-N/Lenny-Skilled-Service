package org.lenny.project.setup.presentation.verification

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.kyc.presentation.KycFlowScreen
import org.lenny.project.profile.domain.ProfileRole
import org.lenny.project.setup.components.*
import org.lenny.project.setup.document.toFileSize
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.components.*

@Composable
fun ProviderVerificationScreen(viewModel: ProviderSetupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    ProviderSetupFilePicker(viewModel)

    val verification = state.verification
    val editable = !state.isBusy && !state.initializationFailed

    if (verification.showKycFlow) {
        Dialog(
            onDismissRequest = { onEvent(ProviderSetupUiEvent.DismissKycFlow) },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            KycFlowScreen(
                role = ProfileRole.PROVIDER,
                startAtStatusIfSubmitted = true,
                extraProviderEvidence = verification.preparedEvidence,
                onExit = { onEvent(ProviderSetupUiEvent.DismissKycFlow) },
                onCompleted = {},
                onCompletedWithSubmissionStatus = { submittedInSession ->
                    onEvent(ProviderSetupUiEvent.KycVerificationCompletedWithStatus(submittedInSession))
                }
            )
        }
    }

    ProfilePage(
        title = stringResource(Res.string.provider_setup_title),
        subtitle = stringResource(Res.string.provider_setup_verification),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.VERIFICATION)) },
        buttonText = stringResource(
            if (verification.isSubmitting || verification.isPreparingKyc) Res.string.setup_submitting
            else Res.string.kyc_start_button
        ),
        onContinue = { onEvent(ProviderSetupUiEvent.StartKycClicked) },
        continueEnabled = editable && state.profile.hasUploadedPhoto
    ) {
        ProviderSetupStatus(state, verification.error, onEvent)
        Hint(stringResource(Res.string.setup_id_required))
        Hint(stringResource(Res.string.provider_setup_submission_notice))
        /* Legacy document picker components replaced by AI-assisted KYC flow.
        Section(
            stringResource(Res.string.setup_verification_documents),
            stringResource(Res.string.setup_select_your_identification_document_and_upload_it_for_review)
        )
        VerificationDocumentTypeChips(
            selectedType = verification.documentType,
            onTypeChange = { onEvent(ProviderSetupUiEvent.DocumentTypeChanged(it)) },
            enabled = editable
        )
        VerificationDocumentUploadCard(
            hasDocument = verification.identity != null,
            onPickDocument = onPickIdentity,
            enabled = editable,
            formatHint = stringResource(Res.string.provider_setup_identity_file_format)
        )
        verification.identity?.let { document ->
            UploadedFileCard(
                fileName = document.name,
                fileSize = document.sizeBytes.toFileSize(),
                uploadedAt = stringResource(Res.string.setup_selected),
                onReplace = onPickIdentity,
                onRemove = { onEvent(ProviderSetupUiEvent.RemoveDocument()) },
                enabled = editable
            )
        }
        */
        if (verification.supportingDocuments.isNotEmpty()) {
            Section(stringResource(Res.string.provider_setup_supporting))
            ProviderSupportingDocuments(state, onEvent)
        }
        VerificationDataProtectionNotice()

    }
}
