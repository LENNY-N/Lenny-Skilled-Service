package org.lenny.project.setup.presentation.verification

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.components.*
import org.lenny.project.setup.document.toFileSize
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.theme.text

@Composable
fun ProviderVerificationScreen(viewModel: ProviderSetupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    ProviderSetupFilePicker(viewModel)

    val verification = state.verification
    val editable = !state.isBusy && !state.initializationFailed
    val onPickIdentity = { onEvent(ProviderSetupUiEvent.PickDocument(ProviderDocumentKind.IDENTITY)) }

    ProfilePage(
        title = stringResource(Res.string.provider_setup_title),
        subtitle = stringResource(Res.string.provider_setup_verification),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.VERIFICATION)) },
        buttonText = stringResource(
            if (verification.isSubmitting) Res.string.setup_submitting else Res.string.provider_setup_submit
        ),
        onContinue = { onEvent(ProviderSetupUiEvent.VerificationSubmitClicked) },
        continueEnabled = editable && verification.identity != null && verification.documentType.isNotBlank()
    ) {
        ProviderSetupStatus(state, verification.error, onEvent)
        Hint(stringResource(Res.string.provider_setup_submission_notice))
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
        if (verification.supportingDocuments.isNotEmpty()) {
            Section(stringResource(Res.string.provider_setup_supporting))
            ProviderSupportingDocuments(state, onEvent)
        }
        VerificationDataProtectionNotice()
        TextButton(
            onClick = { onEvent(ProviderSetupUiEvent.VerificationSkipClicked) },
            enabled = editable,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(Res.string.provider_setup_skip), color = text)
        }
    }
}
