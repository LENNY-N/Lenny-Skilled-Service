package org.lenny.project.setup.presentation.providerprofile.components

import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.setup.components.UploadedFileCard
import org.lenny.project.utils.components.ShimmerBox
import org.lenny.project.utils.components.ShimmerLine

@Composable
internal fun ProviderSetupFilePicker(viewModel: ProviderSetupViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedRequest by remember { mutableStateOf<ProviderFileRequest?>(null) }
    val picker = rememberFilePickerLauncher(
        type = FileKitType.File("pdf", "jpg", "jpeg", "png"),
        onError = {
            selectedRequest?.let { viewModel.onEvent(ProviderSetupUiEvent.DocumentPickerFailed(it.kind, it.editorId)) }
            selectedRequest = null
        }
    ) { file ->
        val request = selectedRequest
        if (file != null && request != null) {
            viewModel.onEvent(ProviderSetupUiEvent.DocumentSelected(request.kind, file, request.replaceIndex, request.editorId))
        }
        selectedRequest = null
    }
    LaunchedEffect(viewModel, state.fileRequest) {
        viewModel.takeFileRequest()?.let { request -> selectedRequest = request; picker.launch() }
    }
}

@Composable
internal fun ProviderSetupStatus(
    state: ProviderSetupUiState,
    error: ProviderSetupError?,
    onEvent: (ProviderSetupUiEvent) -> Unit
) {
    if (state.isInitializing) {
        ProviderSetupShimmerBlock()
    }
    if (state.verification.isStaging) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
    org.lenny.project.setup.presentation.SetupIssues(when (state.currentStep) {
        org.lenny.project.auth.core.preferences.ProviderSetupStep.PROFILE -> state.profile.issues
        org.lenny.project.auth.core.preferences.ProviderSetupStep.AVAILABILITY -> state.availability.issues
        org.lenny.project.auth.core.preferences.ProviderSetupStep.EXPERIENCE -> state.experience.issues
        else -> state.verification.issues
    }, autoScroll = state.currentStep != org.lenny.project.auth.core.preferences.ProviderSetupStep.PROFILE ||
        state.profile.issues.firstOrNull()?.field !in setOf("fullName", "email", "phone", "serviceArea", "photo", "categories", "experienceYears", "pricingSummary", "professionalDescription"))
    ProviderErrorText(if (state.initializationFailed) ProviderSetupError.LOAD_FAILED else error)
    if (state.initializationFailed || error == ProviderSetupError.LOAD_FAILED) {
        TextButton(onClick = { onEvent(ProviderSetupUiEvent.RetryLoad) }, enabled = !state.isBusy) {
            Text(stringResource(Res.string.provider_setup_retry))
        }
    }
}

@Composable
internal fun ProviderSetupShimmerBlock(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ShimmerLine(0.45f, 16.dp)
        ShimmerBox(Modifier.fillMaxWidth().height(50.dp), RoundedCornerShape(8.dp))
        ShimmerBox(Modifier.fillMaxWidth().height(50.dp), RoundedCornerShape(8.dp))
    }
}

@Composable
internal fun ProviderErrorText(error: ProviderSetupError?) {
    if (error == null) return
    val resource = when (error) {
        ProviderSetupError.UNSAVED_ATTACHMENT -> Res.string.provider_setup_unsaved_attachment
        ProviderSetupError.INVALID_PORTFOLIO_ENTRY -> Res.string.provider_setup_error_portfolio_entry
        ProviderSetupError.PORTFOLIO_LIMIT -> Res.string.provider_setup_error_portfolio_limit
        ProviderSetupError.PORTFOLIO_SAVE_UNCONFIRMED -> Res.string.provider_setup_error_portfolio_confirmation
        ProviderSetupError.PHOTO_REQUIRED -> Res.string.setup_photo_required
        ProviderSetupError.INVALID_PHOTO -> Res.string.provider_setup_error_photo
        ProviderSetupError.PHOTO_READ_FAILED -> Res.string.provider_setup_error_photo_read
        ProviderSetupError.INVALID_COVERAGE -> Res.string.provider_setup_error_coverage
        ProviderSetupError.LOAD_FAILED -> Res.string.provider_setup_error_load
        ProviderSetupError.OPTIONS_FAILED -> Res.string.provider_setup_error_options
        ProviderSetupError.REQUIRED_FIELDS -> Res.string.provider_setup_error_required
        ProviderSetupError.INVALID_CONTACT -> Res.string.provider_setup_error_contact
        ProviderSetupError.INVALID_EXPERIENCE -> Res.string.provider_setup_error_years
        ProviderSetupError.INVALID_AVAILABILITY -> Res.string.provider_setup_error_schedule
        ProviderSetupError.SUMMARY_TOO_LONG -> Res.string.provider_setup_error_summary
        ProviderSetupError.SAVE_FAILED -> Res.string.provider_setup_error_save
        ProviderSetupError.SESSION_EXPIRED -> Res.string.provider_setup_error_session
        ProviderSetupError.INVALID_DOCUMENT -> Res.string.provider_setup_error_file
        ProviderSetupError.TOO_MANY_DOCUMENTS -> Res.string.provider_setup_error_file_count
        ProviderSetupError.DOCUMENT_READ_FAILED -> Res.string.provider_setup_error_file_read
        ProviderSetupError.ID_REQUIRED -> Res.string.provider_setup_error_id
        ProviderSetupError.PROFILE_REQUIRED -> Res.string.provider_setup_error_profile
        ProviderSetupError.INVALID_RESPONSE -> Res.string.provider_setup_error_response
    }
    Text(stringResource(resource), color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun ProviderSupportingDocuments(
    state: ProviderSetupUiState,
    onEvent: (ProviderSetupUiEvent) -> Unit,
    kind: ProviderDocumentKind? = null
) {
    state.verification.supportingDocuments.forEachIndexed { index, document ->
        if (kind != null && document.kind != kind) return@forEachIndexed
        UploadedFileCard(
            fileName = document.name,
            fileSize = stringResource(Res.string.provider_setup_file_selected, document.sizeBytes / 1024),
            uploadedAt = stringResource(Res.string.provider_setup_files_local),
            onReplace = {
                // Select first so cancelling the picker preserves the existing attachment.
                onEvent(ProviderSetupUiEvent.PickDocument(document.kind, index))
            },
            onRemove = { onEvent(ProviderSetupUiEvent.RemoveDocument(index)) },
            enabled = !state.isBusy && !state.initializationFailed
        )
        Spacer(Modifier.height(4.dp))
    }
}
