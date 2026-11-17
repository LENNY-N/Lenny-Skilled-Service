package org.lenny.project.setup.presentation.experience

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.components.*
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel

@Composable
fun ProviderExperienceScreen(viewModel: ProviderSetupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    ProviderSetupFilePicker(viewModel)

    val experience = state.experience
    val editable = !state.isBusy && !state.initializationFailed
    ProfilePage(
        title = stringResource(Res.string.provider_setup_title),
        subtitle = stringResource(Res.string.provider_setup_experience),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.EXPERIENCE)) },
        buttonText = stringResource(if (experience.isSaving) Res.string.provider_setup_saving else Res.string.provider_setup_continue),
        onContinue = { onEvent(ProviderSetupUiEvent.ExperienceContinueClicked) },
        continueEnabled = editable
    ) {
        ProviderSetupStatus(state, experience.error, onEvent)
        Hint(stringResource(Res.string.provider_setup_portfolio_hint))
        OutlinedTextField(
            experience.draft.summary,
            { onEvent(ProviderSetupUiEvent.SummaryChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.provider_setup_portfolio)) },
            minLines = 4,
            enabled = editable
        )
        Section(stringResource(Res.string.provider_setup_qualifications))
        SectionAddButton(
            label = stringResource(Res.string.provider_setup_add_qualification),
            icon = Res.drawable.add_icon,
            onClick = { onEvent(ProviderSetupUiEvent.ShowQualificationForm(true)) })
        experience.draft.qualifications.forEachIndexed { index, item ->
            QualificationCard(
                title = item.title, issuer = item.issuer, issueYear = "", hasDocument = false,
                onEdit = { onEvent(ProviderSetupUiEvent.EditQualification(index)) },
                onRemove = { onEvent(ProviderSetupUiEvent.RemoveQualification(index)) },
                onViewDocument = { onEvent(ProviderSetupUiEvent.PickDocument(ProviderDocumentKind.QUALIFICATION)) }
            )
        }
        Section(stringResource(Res.string.provider_setup_work))
        SectionAddButton(
            label = stringResource(Res.string.provider_setup_add_work),
            icon = Res.drawable.add_image_icon_2,
            onClick = { onEvent(ProviderSetupUiEvent.ShowWorkForm(true)) })
        experience.draft.work.forEachIndexed { index, item ->
            PreviousWorkCard(
                title = item.title,
                description = item.description,
                category = "",
                location = "",
                photo = null,
                photoCount = 0,
                onEdit = { onEvent(ProviderSetupUiEvent.EditWork(index)) },
                onRemove = { onEvent(ProviderSetupUiEvent.RemoveWork(index)) },
                onPhotoClick = { onEvent(ProviderSetupUiEvent.PickDocument(ProviderDocumentKind.WORK_PHOTO)) }
            )
        }
        HorizontalDivider()
        Section(stringResource(Res.string.provider_setup_supporting))
        Hint(stringResource(Res.string.provider_setup_files_local))
        listOf(
            ProviderDocumentKind.CV to Res.string.provider_setup_cv,
            ProviderDocumentKind.QUALIFICATION to Res.string.provider_setup_qualification_file,
            ProviderDocumentKind.WORK_PHOTO to Res.string.provider_setup_work_photo
        ).forEach { (kind, label) ->
            OutlinedButton(
                onClick = { onEvent(ProviderSetupUiEvent.PickDocument(kind)) },
                enabled = editable
            ) {
                Text(stringResource(label))
            }
        }
        ProviderErrorText(state.verification.error)
        ProviderSupportingDocuments(state, onEvent)
        TextButton(
            onClick = { onEvent(ProviderSetupUiEvent.ExperienceContinueClicked) },
            enabled = editable
        ) {
            Text(stringResource(Res.string.provider_setup_skip))
        }
    }
    if (experience.showQualificationForm) {
        AlertDialog(
            onDismissRequest = { onEvent(ProviderSetupUiEvent.ShowQualificationForm(false)) },
            title = { Text(stringResource(Res.string.provider_setup_add_qualification)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        experience.qualificationTitle,
                        { onEvent(ProviderSetupUiEvent.QualificationTitleChanged(it)) },
                        label = { Text(stringResource(Res.string.provider_setup_qualification_title)) },
                        singleLine = true,
                        enabled = editable
                    )
                    OutlinedTextField(
                        experience.qualificationIssuer,
                        { onEvent(ProviderSetupUiEvent.QualificationIssuerChanged(it)) },
                        label = { Text(stringResource(Res.string.provider_setup_issuer)) },
                        singleLine = true,
                        enabled = editable
                    )
                    ProviderErrorText(experience.error)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(ProviderSetupUiEvent.AddQualification) },
                    enabled = editable
                ) {
                    Text(stringResource(Res.string.provider_setup_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ProviderSetupUiEvent.ShowQualificationForm(false)) }) {
                    Text(stringResource(Res.string.provider_setup_cancel))
                }
            }
        )
    }
    if (experience.showWorkForm) {
        AlertDialog(
            onDismissRequest = { onEvent(ProviderSetupUiEvent.ShowWorkForm(false)) },
            title = { Text(stringResource(Res.string.provider_setup_add_work)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        experience.workTitle,
                        { onEvent(ProviderSetupUiEvent.WorkTitleChanged(it)) },
                        label = { Text(stringResource(Res.string.provider_setup_work_title)) },
                        singleLine = true,
                        enabled = editable
                    )
                    OutlinedTextField(
                        experience.workDescription,
                        { onEvent(ProviderSetupUiEvent.WorkDescriptionChanged(it)) },
                        label = { Text(stringResource(Res.string.provider_setup_work_description)) },
                        enabled = editable
                    )
                    ProviderErrorText(experience.error)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(ProviderSetupUiEvent.AddWork) },
                    enabled = editable
                ) {
                    Text(stringResource(Res.string.provider_setup_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ProviderSetupUiEvent.ShowWorkForm(false)) }) {
                    Text(stringResource(Res.string.provider_setup_cancel))
                }
            }
        )
    }
}
