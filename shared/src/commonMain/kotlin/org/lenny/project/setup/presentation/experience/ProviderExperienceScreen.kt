package org.lenny.project.setup.presentation.experience

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.compose.util.toImageBitmap
import io.github.vinceglb.filekit.dialogs.openFileWithDefaultApplication
import kotlinx.coroutines.CancellationException
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.components.*
import org.lenny.project.setup.document.toFileSize
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
fun ProviderExperienceScreen(viewModel: ProviderSetupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    ProviderSetupFilePicker(viewModel)

    val experience = state.experience
    val editable = !state.isBusy && !state.initializationFailed
    val cvDocuments = state.verification.supportingDocuments.withIndex()
        .filter { it.value.kind == ProviderDocumentKind.CV }
    val attachmentsByEntry = state.verification.supportingDocuments
        .groupBy { it.kind to it.entryIndex }
    var previewFailed by remember { mutableStateOf(false) }
    val openAttachment: (ProviderSelectedDocument) -> Unit = { document ->
        try {
            FileKit.openFileWithDefaultApplication(document.file)
        } catch (_: Exception) {
            previewFailed = true
        }
    }
    val onContinue = { onEvent(ProviderSetupUiEvent.ExperienceContinueClicked) }
    ProfilePage(
        title = stringResource(Res.string.provider_setup_title),
        subtitle = stringResource(Res.string.provider_setup_experience),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.EXPERIENCE)) },
        buttonText = stringResource(if (experience.isSaving) Res.string.provider_setup_saving else Res.string.setup_continue),
        onContinue = onContinue,
        continueEnabled = editable,
        subtitleDescription = stringResource(Res.string.provider_setup_experience_intro),
        aboveContinue = {
            HorizontalDivider(color = border)
            TextButton(
                onClick = onContinue,
                enabled = editable,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                colors = ButtonDefaults.textButtonColors(contentColor = secondaryText)
            ) {
                Text(stringResource(Res.string.provider_setup_experience_skip))
            }
        }
    ) {
        ProviderSetupStatus(state, experience.error, onEvent)
        ProviderErrorText(state.verification.error)

        ExperienceSection(
            title = stringResource(Res.string.provider_setup_cv_title),
            description = stringResource(Res.string.provider_setup_cv_intro)
        ) {
            val cvFormat = stringResource(Res.string.provider_setup_cv_format)
            if (cvDocuments.isEmpty()) {
                CvUploadCard(
                    onUpload = { onEvent(ProviderSetupUiEvent.PickDocument(ProviderDocumentKind.CV)) },
                    onRemove = {},
                    emptyHint = cvFormat,
                    enabled = editable
                )
            } else {
                cvDocuments.forEach { (index, document) ->
                    CvUploadCard(
                        fileName = document.name,
                        fileSize = document.sizeBytes.toFileSize(),
                        onUpload = { onEvent(ProviderSetupUiEvent.PickDocument(ProviderDocumentKind.CV, index)) },
                        onRemove = { onEvent(ProviderSetupUiEvent.RemoveDocument(index)) },
                        selectedStatus = stringResource(Res.string.setup_selected),
                        enabled = editable
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(painterResource(Res.drawable.info_icon), null, Modifier.size(14.dp), tint = secondaryText)
                Hint(stringResource(Res.string.provider_setup_experience_files_hint))
            }
            if (cvDocuments.isNotEmpty()) {
                ExperienceAttachmentButton(ProviderDocumentKind.CV, stringResource(Res.string.provider_setup_cv), editable, onEvent)
            }
        }

        ExperienceSection(
            title = stringResource(Res.string.provider_setup_qualifications),
            description = stringResource(Res.string.provider_setup_qualifications_intro)
        ) {
            SectionAddButton(
                label = stringResource(Res.string.provider_setup_add_qualification),
                icon = Res.drawable.add_icon,
                onClick = { onEvent(ProviderSetupUiEvent.ShowQualificationForm(true)) }
            )
            experience.draft.qualifications.forEachIndexed { index, item ->
                val certificate = attachmentsByEntry[ProviderDocumentKind.QUALIFICATION to index]?.firstOrNull()
                QualificationCard(
                    title = item.title,
                    issuer = item.issuer,
                    issueYear = item.awardedYear?.toString().orEmpty(),
                    hasDocument = certificate != null,
                    onEdit = { onEvent(ProviderSetupUiEvent.EditQualification(index)) },
                    onRemove = { onEvent(ProviderSetupUiEvent.RemoveQualification(index)) },
                    onViewDocument = { certificate?.let(openAttachment) },
                    documentLabel = stringResource(
                        if (certificate?.name?.endsWith(".pdf", ignoreCase = true) == true) {
                            Res.string.setup_view_document_pdf
                        } else {
                            Res.string.provider_setup_view_attachment
                        }
                    )
                )
            }
        }

        ExperienceSection(
            title = stringResource(Res.string.provider_setup_work),
            description = stringResource(Res.string.provider_setup_work_intro)
        ) {
            SectionAddButton(
                label = stringResource(Res.string.provider_setup_add_work),
                icon = Res.drawable.add_image_icon_2,
                onClick = { onEvent(ProviderSetupUiEvent.ShowWorkForm(true)) }
            )
            experience.draft.work.forEachIndexed { index, item ->
                val photos = attachmentsByEntry[ProviderDocumentKind.WORK_PHOTO to index].orEmpty()
                val firstPhoto = photos.firstOrNull()
                PreviousWorkCard(
                    title = item.title,
                    description = item.description,
                    category = "",
                    location = "",
                    photo = WorkThumbnail(firstPhoto),
                    photoCount = if (photos.size > 1) photos.size else 0,
                    onEdit = { onEvent(ProviderSetupUiEvent.EditWork(index)) },
                    onRemove = { onEvent(ProviderSetupUiEvent.RemoveWork(index)) },
                    onPhotoClick = {
                        if (firstPhoto != null) openAttachment(firstPhoto)
                        else onEvent(ProviderSetupUiEvent.EditWork(index))
                    }
                )
            }
        }

        OutlinedTextField(
            experience.draft.summary,
            { onEvent(ProviderSetupUiEvent.SummaryChanged(it)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.provider_setup_portfolio), color = primary) },
            minLines = 4,
            enabled = editable,
            supportingText = { Hint(stringResource(Res.string.provider_setup_portfolio_hint)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primary,
                unfocusedBorderColor = secondaryText
            )
        )
    }
    if (experience.showQualificationForm) {
        ExperienceFormDialog(
            title = stringResource(Res.string.provider_setup_add_qualification),
            editable = editable,
            error = experience.error,
            onConfirm = { onEvent(ProviderSetupUiEvent.AddQualification) },
            onDismiss = { onEvent(ProviderSetupUiEvent.ShowQualificationForm(false)) }
        ) {
            ExperienceDialogField(
                value = experience.qualificationTitle,
                label = stringResource(Res.string.provider_setup_qualification_title),
                onChange = { onEvent(ProviderSetupUiEvent.QualificationTitleChanged(it)) },
                enabled = editable
            )
            ExperienceDialogField(
                value = experience.qualificationIssuer,
                label = stringResource(Res.string.provider_setup_issuer),
                onChange = { onEvent(ProviderSetupUiEvent.QualificationIssuerChanged(it)) },
                enabled = editable
            )
            ExperienceDialogField(
                value = experience.qualificationYear,
                label = stringResource(Res.string.provider_setup_awarded_year_optional),
                onChange = { onEvent(ProviderSetupUiEvent.QualificationYearChanged(it)) },
                capitalization = KeyboardCapitalization.None,
                enabled = editable
            )
            org.lenny.project.setup.presentation.SetupIssues(experience.issues)
            ExperienceEditorAttachments(experience.attachmentEditor, editable, openAttachment, onEvent)
        }
    }
    if (experience.showWorkForm) {
        ExperienceFormDialog(
            title = stringResource(Res.string.provider_setup_add_work),
            editable = editable,
            error = experience.error,
            onConfirm = { onEvent(ProviderSetupUiEvent.AddWork) },
            onDismiss = { onEvent(ProviderSetupUiEvent.ShowWorkForm(false)) }
        ) {
            ExperienceDialogField(
                value = experience.workTitle,
                label = stringResource(Res.string.provider_setup_work_title),
                onChange = { onEvent(ProviderSetupUiEvent.WorkTitleChanged(it)) },
                enabled = editable
            )
            ExperienceDialogField(
                value = experience.workDescription,
                label = stringResource(Res.string.provider_setup_work_description),
                onChange = { onEvent(ProviderSetupUiEvent.WorkDescriptionChanged(it)) },
                enabled = editable,
                singleLine = false
            )
            ExperienceDialogField(
                value = experience.workImageUrl,
                label = stringResource(Res.string.provider_setup_work_image_url_optional),
                onChange = { onEvent(ProviderSetupUiEvent.WorkImageUrlChanged(it)) },
                capitalization = KeyboardCapitalization.None,
                enabled = editable
            )
            Hint(stringResource(Res.string.provider_setup_work_image_url_hint))
            org.lenny.project.setup.presentation.SetupIssues(experience.issues)
            ExperienceEditorAttachments(experience.attachmentEditor, editable, openAttachment, onEvent)
        }
    }
    if (previewFailed) {
        AlertDialog(
            onDismissRequest = { previewFailed = false },
            containerColor = surface,
            text = { ProviderErrorText(ProviderSetupError.DOCUMENT_READ_FAILED) },
            confirmButton = {
                TextButton(
                    onClick = { previewFailed = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = primary)
                ) { Text(stringResource(Res.string.provider_setup_cancel)) }
            }
        )
    }
}

@Composable
private fun WorkThumbnail(document: ProviderSelectedDocument?): BitmapPainter? {
    val file = document?.file ?: return null
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = file) {
        value = null
        try {
            value = file.toImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Keep the photo placeholder if the bitmap cannot be decoded.
        }
    }
    return bitmap?.let { remember(it) { BitmapPainter(it) } }
}

@Composable
private fun ExperienceEditorAttachments(
    editor: ProviderAttachmentEditor?,
    editable: Boolean,
    onOpen: (ProviderSelectedDocument) -> Unit,
    onEvent: (ProviderSetupUiEvent) -> Unit
) {
    if (editor == null) return
    val buttonLabel = when {
        editor.kind == ProviderDocumentKind.WORK_PHOTO -> Res.string.provider_setup_work_photo
        editor.files.isEmpty() -> Res.string.provider_setup_qualification_file
        else -> Res.string.provider_setup_replace
    }
    editor.files.forEachIndexed { index, document ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onOpen(document) },
                enabled = editable,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColors(contentColor = primary)
            ) {
                Text(document.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(
                onClick = { onEvent(ProviderSetupUiEvent.RemoveExperienceAttachment(index)) },
                enabled = editable
            ) {
                Icon(
                    painterResource(Res.drawable.delete_icon),
                    contentDescription = stringResource(Res.string.setup_delete_document),
                    tint = secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
    OutlinedButton(
        onClick = { onEvent(ProviderSetupUiEvent.PickExperienceAttachment) },
        enabled = editable,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = primary)
    ) {
        Text(stringResource(buttonLabel))
    }
    ProviderErrorText(editor.error)
}

@Composable
private fun ExperienceFormDialog(
    title: String,
    editable: Boolean,
    error: ProviderSetupError?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    fields: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = surface,
        tonalElevation = 0.dp,
        titleContentColor = text,
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fields()
                ProviderErrorText(error)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = editable,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = surface)
            ) {
                Text(stringResource(Res.string.provider_setup_add))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = secondaryText)
            ) {
                Text(stringResource(Res.string.provider_setup_cancel))
            }
        }
    )
}

@Composable
private fun ExperienceDialogField(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    singleLine: Boolean = true,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences
) {
    OutlinedTextField(
        keyboardOptions = KeyboardOptions(capitalization = capitalization),
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = primary,
            unfocusedBorderColor = border,
            focusedLabelColor = primary,
            unfocusedLabelColor = secondaryText,
            focusedTextColor = text,
            unfocusedTextColor = text,
            cursorColor = primary
        )
    )
}

@Composable
private fun ExperienceSection(title: String, description: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Section(title)
            Hint(description)
        }
        content()
    }
}

@Composable
private fun ExperienceAttachmentButton(
    kind: ProviderDocumentKind,
    label: String,
    enabled: Boolean,
    onEvent: (ProviderSetupUiEvent) -> Unit
) {
    TextButton(
        onClick = { onEvent(ProviderSetupUiEvent.PickDocument(kind)) },
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = primary)
    ) {
        Text(label)
    }
}
