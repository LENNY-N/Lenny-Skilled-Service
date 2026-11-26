package org.lenny.project.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.write
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.profile.components.*
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.domain.model.*
import org.lenny.project.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.theme.presentation.ThemeSelectorDialog
import org.lenny.project.theme.presentation.ThemeSelectorUiEvent
import org.lenny.project.theme.presentation.ThemeSelectorViewModel
import org.lenny.project.theme.presentation.labelResource
import org.lenny.project.utils.components.ShimmerBox

internal fun ProfileError.resource(): StringResource = when (this) {
    ProfileError.LOAD_FAILED -> Res.string.profile_load_failed
    ProfileError.SAVE_FAILED -> Res.string.profile_save_failed
    ProfileError.SAVE_TIMEOUT -> Res.string.profile_save_timeout
    ProfileError.MISSING_PROFILE -> Res.string.profile_missing
    ProfileError.INVALID_NAME -> Res.string.profile_invalid_name
    ProfileError.INVALID_AREA -> Res.string.profile_invalid_area
    ProfileError.INVALID_BIO -> Res.string.profile_invalid_bio
    ProfileError.INVALID_YEARS -> Res.string.profile_invalid_years
    ProfileError.INVALID_SKILLS -> Res.string.profile_invalid_skills
    ProfileError.INVALID_CONTACT -> Res.string.profile_invalid_contact
    ProfileError.INVALID_SCHEDULE -> Res.string.profile_invalid_schedule
    ProfileError.INVALID_DOCUMENT -> Res.string.profile_invalid_document
    ProfileError.UNAVAILABLE -> Res.string.profile_unavailable
    ProfileError.DELETE_FAILED -> Res.string.profile_delete_account_failed
}

@Composable
internal fun ProfileFieldError(error: ProfileError) = ErrorText(stringResource(error.resource()))

@Composable
fun ProfileSectionStatus(section: ProfileSection<*>, onRetry: () -> Unit) {
    if (section.isLoading && section.original == null) {
        ShimmerBox(Modifier.fillMaxWidth().height(40.dp), RoundedCornerShape(8.dp))
    } else if (section.isSaving) {
        CircularProgressIndicator(Modifier.size(24.dp))
    }
    section.error?.let { ProfileFieldError(it) }
    if (section.original == null && !section.isLoading) {
        TextButton(onClick = onRetry) { Text(stringResource(Res.string.profile_retry)) }
    }
}

@Composable
internal fun ProfileAccountContent(
    state: ProfileAccountUiState,
    controller: ProfileAccountController,
    onHelp: () -> Unit,
    onLogout: () -> Unit,
    onAccountDeleted: () -> Unit,
    onSaved: suspend () -> Unit,
    themeViewModel: ThemeSelectorViewModel = koinViewModel()
) {
    val themeState by themeViewModel.uiState.collectAsStateWithLifecycle()
    ThemeSelectorDialog(themeState, themeViewModel::onEvent)
    var dialog by remember { mutableStateOf<String?>(null) }
    var documentType by remember { mutableStateOf("") }
    var document by remember { mutableStateOf<PlatformFile?>(null) }
    var downloadedBytes by remember { mutableStateOf<ByteArray?>(null) }
    val scope = rememberCoroutineScope()
    val picker = rememberFilePickerLauncher(
        type = FileKitType.File("pdf", "jpg", "jpeg", "png"),
        onError = { controller.onEvent(ProfileAccountUiEvent.DocumentFailed) }
    ) { document = it }
    val saver = rememberFileSaverLauncher(
        dialogSettings = FileKitDialogSettings.createDefault(),
        onError = {
            downloadedBytes = null; controller.onEvent(ProfileAccountUiEvent.DocumentFailed)
        }
    ) { file ->
        val bytes = downloadedBytes
        downloadedBytes = null
        if (file != null && bytes != null) scope.launch {
            try {
                file.write(bytes)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                controller.onEvent(ProfileAccountUiEvent.DocumentFailed)
            }
        }
    }
    val currentOnSaved by rememberUpdatedState(onSaved)
    val currentOnAccountDeleted by rememberUpdatedState(onAccountDeleted)
    LaunchedEffect(controller) {
        controller.effects.collect { effect ->
            when (effect) {
                ProfileAccountEffect.Saved -> {
                    dialog = null
                    document = null
                    currentOnSaved()
                }

                is ProfileAccountEffect.Downloaded -> {
                    downloadedBytes = effect.bytes
                    val safeName = effect.fileName.substringAfterLast('/').substringAfterLast('\\')
                    saver.launch(
                        suggestedName = safeName.substringBeforeLast('.', "document"),
                        defaultExtension = safeName.substringAfterLast('.', "bin")
                    )
                }

                is ProfileAccountEffect.PhotoUpdated -> {
                    currentOnSaved()
                }

                ProfileAccountEffect.AccountDeleted -> {
                    dialog = null
                    currentOnAccountDeleted()
                }
            }
        }
    }

    val retry = { controller.onEvent(ProfileAccountUiEvent.Retry) }
    val verification = state.verification.original
    val status = verification?.status?.let { verificationStatus(it) }.orEmpty()
    val idEvidence = verification?.identityDocument
    val documentUi = idEvidence?.let {
        ProfileDocumentUi(
            fileName = it.fileName,
            status = status,
            isVerified = verification.status == "VERIFIED"
        )
    }
    if (state.verification.isLoading && state.verification.original == null) {
        ShimmerBox(Modifier.fillMaxWidth().height(92.dp), RoundedCornerShape(12.dp))
    } else {
        IdentitySection(
            documentUi,
            { idEvidence?.let { controller.onEvent(ProfileAccountUiEvent.DownloadEvidence(it)) } ?: run { dialog = "evidence" } },
            {
                documentType = "National ID"
                dialog = "upload"
            },
            stringResource(Res.string.edit_profile_replace_re_upload)
        )
        ProfileSectionStatus(state.verification, retry)
    }
    if (state.isDownloading) CircularProgressIndicator(Modifier.size(24.dp))
    Section(stringResource(Res.string.edit_profile_settings)) {
        SettingsRow(
            stringResource(Res.string.profile_preferences),
            stringResource(Res.string.profile_preferences_hint),
            stringResource(Res.string.edit_profile_chevron),
            { dialog = "preferences" })
        if (state.preferences.error != null) {
            ProfileSectionStatus(state.preferences, retry)
        }
        SettingsRow(
            stringResource(Res.string.theme_setting_title),
            stringResource(Res.string.theme_setting_hint),
            stringResource(themeState.themeState.theme.labelResource()),
            { themeViewModel.onEvent(ThemeSelectorUiEvent.Open) }
        )
        SettingsRow(
            stringResource(Res.string.edit_profile_help_support),
            stringResource(Res.string.edit_profile_faqs_contact_assistance),
            stringResource(Res.string.edit_profile_chevron),
            onHelp
        )
        SettingsRow(
            stringResource(Res.string.edit_profile_log_out),
            stringResource(Res.string.edit_profile_end_current_session),
            stringResource(Res.string.edit_profile_chevron),
            onLogout,
            destructive = true
        )
        SettingsRow(
            stringResource(Res.string.edit_profile_delete_account),
            stringResource(Res.string.edit_profile_delete_account_hint),
            stringResource(Res.string.edit_profile_chevron),
            {
                controller.onEvent(ProfileAccountUiEvent.ClearDeleteAccountError)
                dialog = "delete_account"
            },
            destructive = true
        )
    }

    when (dialog) {
        "preferences" -> ProfileDialog(
            stringResource(Res.string.profile_preferences),
            { dialog = null }) {
            val section = state.preferences
            ProfileSectionStatus(section, retry)
            section.draft?.let { preferences ->
                Text(stringResource(Res.string.profile_preferred_language))
                Text(stringResource(Res.string.profile_language_hint))
                Row {
                    listOf(
                        "EN" to Res.string.profile_english,
                        "AM" to Res.string.profile_amharic
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = preferences.preferredLanguage == code,
                            onClick = {
                                controller.onEvent(
                                    ProfileAccountUiEvent.PreferencesChanged(
                                        preferences.copy(preferredLanguage = code)
                                    )
                                )
                            },
                            enabled = !section.isSaving, label = { Text(stringResource(label)) })
                    }
                }
                ProfileToggle(
                    stringResource(Res.string.profile_marketplace_notifications),
                    preferences.marketplaceNotificationsEnabled,
                    !section.isSaving
                ) {
                    controller.onEvent(
                        ProfileAccountUiEvent.PreferencesChanged(
                            preferences.copy(
                                marketplaceNotificationsEnabled = it
                            )
                        )
                    )
                }
                ProfileToggle(
                    stringResource(Res.string.profile_communication_notifications),
                    preferences.communicationNotificationsEnabled,
                    !section.isSaving
                ) {
                    controller.onEvent(
                        ProfileAccountUiEvent.PreferencesChanged(
                            preferences.copy(
                                communicationNotificationsEnabled = it
                            )
                        )
                    )
                }
                ProfileToggle(
                    stringResource(Res.string.profile_support_notifications),
                    preferences.supportNotificationsEnabled,
                    !section.isSaving
                ) {
                    controller.onEvent(
                        ProfileAccountUiEvent.PreferencesChanged(
                            preferences.copy(
                                supportNotificationsEnabled = it
                            )
                        )
                    )
                }
                SaveButton(section.isSaving, section.isDirty) {
                    controller.onEvent(
                        ProfileAccountUiEvent.SavePreferences
                    )
                }
            }
        }

        "evidence" -> ProfileDialog(
            stringResource(Res.string.profile_evidence),
            { dialog = null }) {
            Text(status)
            if (verification?.evidence.isNullOrEmpty()) Text(stringResource(Res.string.profile_no_evidence))
            verification?.evidence?.forEach { evidence ->
                Text(evidence.type)
                TextButton(onClick = {
                    controller.onEvent(
                        ProfileAccountUiEvent.DownloadEvidence(
                            evidence
                        )
                    )
                }, enabled = !state.isDownloading) {
                    Text(stringResource(Res.string.profile_download_evidence, evidence.fileName))
                }
            }
        }

        "upload" -> ProfileDialog(
            stringResource(Res.string.profile_submit_document),
            { dialog = null }) {
            val isAllowed = verification == null || verification.status in setOf("NOT_SUBMITTED", "UNVERIFIED", "REJECTED", "PENDING")
            if (!isAllowed) {
                Text(stringResource(Res.string.profile_resubmit_unavailable))
            } else {
                EditField(
                    stringResource(Res.string.profile_document_type),
                    documentType,
                    { documentType = it },
                    editable = !state.verification.isSaving
                )
                TextButton(
                    onClick = { picker.launch() },
                    enabled = !state.verification.isSaving
                ) { Text(document?.name ?: stringResource(Res.string.profile_choose_document)) }
                ProfileSectionStatus(state.verification, retry)
                Button(
                    onClick = {
                        document?.let {
                            controller.onEvent(
                                ProfileAccountUiEvent.SubmitDocument(
                                    documentType,
                                    it
                                )
                            )
                        }
                    },
                    enabled = document != null && documentType.trim().length in 2..100 && !state.verification.isSaving
                ) {
                    Text(stringResource(Res.string.profile_submit_document))
                }
            }
        }

        "delete_account" -> AlertDialog(
            onDismissRequest = {
                if (!state.isDeletingAccount) {
                    controller.onEvent(ProfileAccountUiEvent.ClearDeleteAccountError)
                    dialog = null
                }
            },
            title = { Text(stringResource(Res.string.profile_delete_account_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.profile_delete_account_body))
                    state.deleteAccountError?.let { ProfileFieldError(it) }
                    if (state.isDeletingAccount) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(Modifier.size(20.dp))
                            Text(stringResource(Res.string.profile_delete_account_deleting))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { controller.onEvent(ProfileAccountUiEvent.DeleteAccount) },
                    enabled = !state.isDeletingAccount
                ) {
                    Text(
                        text = stringResource(Res.string.profile_delete_account_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        controller.onEvent(ProfileAccountUiEvent.ClearDeleteAccountError)
                        dialog = null
                    },
                    enabled = !state.isDeletingAccount
                ) {
                    Text(stringResource(Res.string.profile_delete_account_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileCategoriesContent(
    state: ProfileAccountUiState,
    controller: ProfileAccountController
) {
    var show by remember { mutableStateOf(false) }
    val section = state.categories
    val isLoadingCategories = section.isLoading && section.original == null
    val selectedIds = section.draft.orEmpty()
    val mainCategories = state.categoryOptions.filter { category ->
        category.id in selectedIds || category.subcategories.any { sub -> sub.id in selectedIds }
    }
    SmallLabel(stringResource(Res.string.profile_categories))
    if (isLoadingCategories) {
        ShimmerBox(Modifier.fillMaxWidth().height(42.dp), RoundedCornerShape(8.dp))
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, border, RoundedCornerShape(8.dp))
                .clickable { show = true }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (mainCategories.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mainCategories.forEach { category ->
                        Text(
                            text = category.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = primary,
                            modifier = Modifier
                                .background(tealTint, RoundedCornerShape(20.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = if (selectedIds.isNotEmpty()) {
                        stringResource(Res.string.profile_categories_count, selectedIds.size)
                    } else {
                        stringResource(Res.string.edit_profile_not_configured)
                    },
                    fontSize = 12.sp,
                    color = secondaryText,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(Res.string.edit_profile_manage),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary
            )
        }
        ProfileSectionStatus(section) { controller.onEvent(ProfileAccountUiEvent.Retry) }
    }
    if (show) ProfileDialog(stringResource(Res.string.profile_categories), { show = false }) {
        Text(stringResource(Res.string.profile_categories_hint))
        if (state.categoryOptions.isEmpty()) Text(stringResource(Res.string.profile_no_categories))
        state.categoryOptions.forEach { category ->
            val selected = category.id in section.draft.orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    selected,
                    { checked ->
                        val ids = section.draft.orEmpty()
                        controller.onEvent(ProfileAccountUiEvent.CategoriesChanged(if (checked) ids + category.id else ids - category.id))
                    },
                    enabled = section.original != null && !section.isSaving && (selected || section.draft.orEmpty().size < 20)
                )
                Text(category.name)
            }
            category.subcategories.forEach { subcategory ->
                val subSelected = subcategory.id in section.draft.orEmpty()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp)
                ) {
                    Checkbox(
                        subSelected,
                        { checked ->
                            val ids = section.draft.orEmpty()
                            controller.onEvent(
                                ProfileAccountUiEvent.CategoriesChanged(
                                    if (checked) ids + subcategory.id else ids - subcategory.id
                                )
                            )
                        },
                        enabled = section.original != null && !section.isSaving && (subSelected || section.draft.orEmpty().size < 20)
                    )
                    Text(subcategory.name)
                }
            }
        }
        ProfileSectionStatus(section) { controller.onEvent(ProfileAccountUiEvent.Retry) }
        SaveButton(
            section.isSaving,
            section.isDirty && section.draft.orEmpty().size in 1..20
        ) { controller.onEvent(ProfileAccountUiEvent.SaveCategories) }
    }
}

@Composable
internal fun ProfileAvailabilityDialog(
    state: ProfileAccountUiState,
    controller: ProfileAccountController,
    onClose: () -> Unit
) {
    val section = state.availability
    ProfileDialog(stringResource(Res.string.profile_schedule), onClose) {
        ProfileSectionStatus(section) { controller.onEvent(ProfileAccountUiEvent.Retry) }
        section.draft?.let { value ->
            fun change(updated: ProviderWeeklyAvailability) =
                controller.onEvent(ProfileAccountUiEvent.AvailabilityChanged(updated))
            ProfileToggle(
                stringResource(Res.string.profile_available),
                value.available,
                !section.isSaving
            ) { change(value.copy(available = it)) }
            ProviderWeekday.entries.forEach { day ->
                Text(stringResource(day.resource()))
                value.ranges.forEachIndexed { index, range ->
                    if (range.dayOfWeek == day) {
                        EditField(
                            stringResource(Res.string.profile_start_time),
                            range.startTime,
                            { time ->
                                change(value.copy(ranges = value.ranges.mapIndexed { i, r ->
                                    if (i == index) r.copy(
                                        startTime = time
                                    ) else r
                                }))
                            },
                            editable = !section.isSaving
                        )
                        EditField(
                            stringResource(Res.string.profile_end_time),
                            range.endTime,
                            { time ->
                                change(value.copy(ranges = value.ranges.mapIndexed { i, r ->
                                    if (i == index) r.copy(
                                        endTime = time
                                    ) else r
                                }))
                            },
                            editable = !section.isSaving
                        )
                        TextButton(
                            onClick = { change(value.copy(ranges = value.ranges.filterIndexed { i, _ -> i != index })) },
                            enabled = !section.isSaving
                        ) {
                            Text(stringResource(Res.string.profile_remove_range))
                        }
                    }
                }
                TextButton(
                    onClick = {
                        change(
                            value.copy(
                                ranges = value.ranges + ProviderTimeRange(
                                    day,
                                    "09:00",
                                    "17:00"
                                )
                            )
                        )
                    },
                    enabled = !section.isSaving && value.ranges.size < 100
                ) { Text(stringResource(Res.string.profile_add_range)) }
            }
            SaveButton(
                section.isSaving,
                section.isDirty
            ) { controller.onEvent(ProfileAccountUiEvent.SaveAvailability) }
        }
    }
}

internal fun ProviderWeekday.resource() = when (this) {
    ProviderWeekday.MONDAY -> Res.string.provider_setup_monday
    ProviderWeekday.TUESDAY -> Res.string.provider_setup_tuesday
    ProviderWeekday.WEDNESDAY -> Res.string.provider_setup_wednesday
    ProviderWeekday.THURSDAY -> Res.string.provider_setup_thursday
    ProviderWeekday.FRIDAY -> Res.string.provider_setup_friday
    ProviderWeekday.SATURDAY -> Res.string.provider_setup_saturday
    ProviderWeekday.SUNDAY -> Res.string.provider_setup_sunday
}

@Composable
internal fun verificationStatus(status: String): String = when (status) {
    "VERIFIED" -> stringResource(Res.string.edit_profile_verified_member)
    "PENDING" -> stringResource(Res.string.profile_status_pending)
    "REJECTED" -> stringResource(Res.string.profile_status_rejected)
    "NOT_SUBMITTED", "UNVERIFIED" -> stringResource(Res.string.profile_status_unverified)
    else -> status
}

@Composable
private fun ProfileToggle(
    label: String,
    value: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onChange, enabled = enabled)
    }
}

@Composable
private fun ProfileDialog(
    title: String,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose, title = { Text(title) },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.profile_close)) } })
}
