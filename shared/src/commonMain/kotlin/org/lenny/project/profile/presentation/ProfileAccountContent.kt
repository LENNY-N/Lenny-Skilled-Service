package org.lenny.project.profile.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.lenny.project.kyc.presentation.KycFlowScreen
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
    ProfileError.INVALID_PRICING -> Res.string.profile_invalid_pricing
    ProfileError.INVALID_SKILLS -> Res.string.profile_invalid_skills
    ProfileError.INVALID_CONTACT -> Res.string.profile_invalid_contact
    ProfileError.INVALID_SCHEDULE -> Res.string.profile_invalid_schedule
    ProfileError.INVALID_DOCUMENT -> Res.string.profile_invalid_document
    ProfileError.VERIFICATION_DOCUMENTS_LOCKED -> Res.string.profile_verification_documents_locked
    ProfileError.UNAVAILABLE -> Res.string.profile_unavailable
    ProfileError.DELETE_FAILED -> Res.string.profile_delete_account_failed
}

@Composable
internal fun ProfileFieldError(error: ProfileError) = ErrorText(stringResource(error.resource()))

@Composable
fun ProfileSectionStatus(section: ProfileSection<*>, onRetry: () -> Unit) {
    if (section.isLoading && section.original == null) {
        ShimmerBox(Modifier.fillMaxWidth().height(40.dp), RoundedCornerShape(8.dp))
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
    onSaved: suspend () -> Unit
) {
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

                ProfileAccountEffect.AccountDeleted -> Unit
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
            isVerified = verification.status in setOf("VERIFIED", "APPROVED")
        )
    }
    if (state.verification.isLoading && state.verification.original == null) {
        ShimmerBox(Modifier.fillMaxWidth().height(92.dp), RoundedCornerShape(12.dp))
    } else {
        IdentitySection(
            documentUi,
            { idEvidence?.let { controller.onEvent(ProfileAccountUiEvent.DownloadEvidence(it)) } ?: run { dialog = "evidence" } },
            {
                documentType = "NATIONAL_ID"
                dialog = "kyc"
            },
            stringResource(Res.string.edit_profile_replace_re_upload),
            canReplaceDocument = !state.verification.isLoading && !state.verification.isSaving &&
                (verification == null || verification.status in setOf("NOT_SUBMITTED", "UNVERIFIED", "REJECTED")),
            showUploadAgain = verification?.status == "REJECTED"
        )
        if (verification?.status == "REJECTED" && !verification.decisionReason.isNullOrBlank()) {
            Text(
                text = stringResource(Res.string.kyc_status_rejection_reason, verification.decisionReason),
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }
        ProfileSectionStatus(state.verification, retry)
    }

    when (dialog) {

        "kyc" -> Dialog(
            onDismissRequest = { dialog = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            KycFlowScreen(
                role = controller.profileRole,
                startAtStatusIfSubmitted = false,
                onExit = { dialog = null },
                onCompleted = {
                    dialog = null
                    controller.onEvent(ProfileAccountUiEvent.RefreshVerification)
                }
            )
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
                    if (state.isDownloading) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(Res.string.profile_download_evidence, evidence.fileName))
                }
            }
        }

        "upload" -> ProfileDialog(
            stringResource(Res.string.profile_submit_document),
            { dialog = null }) {
            val isAllowed = verification == null || verification.status in setOf("NOT_SUBMITTED", "UNVERIFIED", "REJECTED")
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
        val draftIds = section.draft.orEmpty()
        state.categoryOptions.forEach { category ->
            val selected = category.id in draftIds
            val hasSelectedSubcategory = category.subcategories.any { it.id in draftIds }
            CategoryCheckboxRow(
                label = category.name,
                checked = selected,
                enabled = section.original != null && !section.isSaving && (selected || draftIds.size < 20),
                onCheckedChange = { checked ->
                    val updatedIds = if (checked) {
                        draftIds + category.id
                    } else {
                        draftIds - category.id - category.subcategories.map { it.id }.toSet()
                    }
                    controller.onEvent(ProfileAccountUiEvent.CategoriesChanged(updatedIds))
                }
            )
            if (selected || hasSelectedSubcategory) {
                category.subcategories.forEach { subcategory ->
                    val subSelected = subcategory.id in draftIds
                    CategoryCheckboxRow(
                        label = subcategory.name,
                        checked = subSelected,
                        enabled = section.original != null && !section.isSaving && (subSelected || draftIds.size < 20),
                        onCheckedChange = { checked ->
                            controller.onEvent(
                                ProfileAccountUiEvent.CategoriesChanged(
                                    if (checked) draftIds + subcategory.id else draftIds - subcategory.id
                                )
                            )
                        },
                        modifier = Modifier.padding(start = 24.dp)
                    )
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
private fun CategoryCheckboxRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                enabled = enabled,
                role = Role.Checkbox,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        RoundCheckbox(
            checked = checked,
            enabled = enabled
        )
        Text(
            text = label,
            color = if (enabled) text else secondaryText
        )
    }
}

@Composable
private fun RoundCheckbox(
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val alpha = if (enabled) 1f else 0.38f
    val fillColor = if (checked) primary.copy(alpha = alpha) else surface
    val strokeColor = if (checked) primary.copy(alpha = alpha) else border.copy(alpha = alpha)
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(fillColor, CircleShape)
            .border(1.5.dp, strokeColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            val checkColor = surface
            Canvas(modifier = Modifier.size(11.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.15f, size.height * 0.52f)
                    lineTo(size.width * 0.42f, size.height * 0.78f)
                    lineTo(size.width * 0.85f, size.height * 0.24f)
                }
                drawPath(
                    path = path,
                    color = checkColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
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
    "VERIFIED", "APPROVED" -> stringResource(Res.string.edit_profile_verified_member)
    "PENDING", "PENDING_REVIEW" -> stringResource(Res.string.profile_status_pending)
    "REJECTED" -> stringResource(Res.string.profile_status_rejected)
    "NOT_SUBMITTED", "UNVERIFIED" -> stringResource(Res.string.profile_status_unverified)
    else -> status
}

@Composable
internal fun ProfileToggle(
    label: String,
    value: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(0.5f))

        Switch(
            checked = value,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = surface,
                checkedTrackColor = primary,
                uncheckedThumbColor = surface,
                uncheckedTrackColor = border,
                uncheckedBorderColor = border
            )
        )
    }
}

@Composable
internal fun ProfileDialog(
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
