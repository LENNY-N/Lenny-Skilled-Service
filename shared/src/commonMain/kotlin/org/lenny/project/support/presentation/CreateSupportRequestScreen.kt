package org.lenny.project.support.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.support_add_attachment
import lenny.shared.generated.resources.support_attachment_failed
import lenny.shared.generated.resources.support_attachment_limit
import lenny.shared.generated.resources.support_create_attachments_hint
import lenny.shared.generated.resources.support_create_attachments_label
import lenny.shared.generated.resources.support_create_booking_empty
import lenny.shared.generated.resources.support_create_booking_label
import lenny.shared.generated.resources.support_create_booking_placeholder
import lenny.shared.generated.resources.support_create_category_label
import lenny.shared.generated.resources.support_create_description_label
import lenny.shared.generated.resources.support_create_description_placeholder
import lenny.shared.generated.resources.support_create_subject_label
import lenny.shared.generated.resources.support_create_subject_placeholder
import lenny.shared.generated.resources.support_create_title
import lenny.shared.generated.resources.support_create_type_label
import lenny.shared.generated.resources.support_submit_button
import lenny.shared.generated.resources.support_submitting
import lenny.shared.generated.resources.support_validation_booking
import lenny.shared.generated.resources.support_validation_description
import lenny.shared.generated.resources.support_validation_subject
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lenny.project.support.domain.SupportCategory
import org.lenny.project.support.domain.SupportRequestType
import org.lenny.project.support.presentation.components.SupportAttachmentDraftChip
import org.lenny.project.support.presentation.components.readSupportAttachmentDraft
import org.lenny.project.support.presentation.components.supportCategoryLabel
import org.lenny.project.support.presentation.components.supportFailureMessage
import org.lenny.project.support.presentation.components.supportTypeLabel
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar

@Composable
fun CreateSupportRequestScreen(
    bookingId: String? = null,
    onBack: () -> Unit,
    onRequestCreated: (String) -> Unit,
    viewModel: CreateSupportRequestViewModel = koinViewModel(
        key = "create-support-${bookingId.orEmpty()}",
        parameters = { parametersOf(bookingId) }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CreateSupportRequestEffect.Created -> onRequestCreated(effect.requestId)
            }
        }
    }
    CreateSupportRequestContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateSupportRequestContent(
    state: CreateSupportRequestUiState,
    onEvent: (CreateSupportRequestUiEvent) -> Unit,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val attachmentFailedMsg = stringResource(Res.string.support_attachment_failed)
    val attachmentLimitMsg = stringResource(Res.string.support_attachment_limit)

    val filePicker = rememberFilePickerLauncher(
        type = FileKitType.File("pdf", "jpg", "jpeg", "png", "webp", "heic")
    ) { file ->
        if (file != null) {
            coroutineScope.launch {
                if (state.attachments.size >= MAX_SUPPORT_ATTACHMENTS) {
                    snackbarHostState.showSnackbar(attachmentLimitMsg)
                    return@launch
                }
                try {
                    val draft = readSupportAttachmentDraft(file)
                    onEvent(CreateSupportRequestUiEvent.OnAddAttachment(draft))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    snackbarHostState.showSnackbar(attachmentFailedMsg)
                }
            }
        }
    }

    var bookingMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopBar(
                title = stringResource(Res.string.support_create_title),
                onBack = onBack,
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(background)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Request Type
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(Res.string.support_create_type_label))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SupportRequestType.entries.forEach { type ->
                        val selected = state.requestType == type
                        FilterChip(
                            selected = selected,
                            onClick = { onEvent(CreateSupportRequestUiEvent.OnTypeChanged(type)) },
                            label = {
                                Text(
                                    text = supportTypeLabel(type),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tealTint,
                                selectedLabelColor = primary,
                                containerColor = surface,
                                labelColor = text
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = border,
                                selectedBorderColor = primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Booking Selector when BOOKING is chosen
            if (state.requestType == SupportRequestType.BOOKING) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(Res.string.support_create_booking_label))
                    Box {
                        val displayBooking = state.selectedBooking?.let {
                            buildString {
                                append(it.title)
                                if (it.scheduledDate.isNotBlank()) append(" • ${it.scheduledDate}")
                            }
                        } ?: state.selectedBookingId?.let { "#$it" }
                            ?: stringResource(Res.string.support_create_booking_placeholder)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !state.isLoadingBookings) {
                                    bookingMenuExpanded = true
                                },
                            color = surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (state.validationError == CreateSupportValidationError.BOOKING_REQUIRED) errorRed else border
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = displayBooking,
                                    fontSize = 14.sp,
                                    color = if (state.selectedBookingId != null) text else secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "▾",
                                    fontSize = 14.sp,
                                    color = secondaryText
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = bookingMenuExpanded,
                            onDismissRequest = { bookingMenuExpanded = false }
                        ) {
                            if (state.availableBookings.isEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(Res.string.support_create_booking_empty),
                                            color = secondaryText
                                        )
                                    },
                                    onClick = { bookingMenuExpanded = false }
                                )
                            } else {
                                state.availableBookings.forEach { booking ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = booking.title,
                                                    fontWeight = FontWeight.Medium,
                                                    color = text
                                                )
                                                val meta = listOfNotNull(
                                                    booking.scheduledDate.takeIf { it.isNotBlank() },
                                                    booking.status.takeIf { it.isNotBlank() }
                                                ).joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(text = meta, fontSize = 12.sp, color = secondaryText)
                                                }
                                            }
                                        },
                                        onClick = {
                                            onEvent(CreateSupportRequestUiEvent.OnBookingSelected(booking.bookingId))
                                            bookingMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (state.validationError == CreateSupportValidationError.BOOKING_REQUIRED) {
                        Text(
                            text = stringResource(Res.string.support_validation_booking),
                            fontSize = 12.sp,
                            color = errorRed
                        )
                    }
                }
            }

            // Category
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(Res.string.support_create_category_label))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SupportCategory.entries.forEach { category ->
                        val selected = state.category == category
                        FilterChip(
                            selected = selected,
                            onClick = { onEvent(CreateSupportRequestUiEvent.OnCategoryChanged(category)) },
                            label = { Text(supportCategoryLabel(category), fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tealTint,
                                selectedLabelColor = primary,
                                containerColor = surface,
                                labelColor = text
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = border,
                                selectedBorderColor = primary
                            )
                        )
                    }
                }
            }

            // Subject
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel(stringResource(Res.string.support_create_subject_label))
                OutlinedTextField(
                    value = state.subject,
                    onValueChange = { onEvent(CreateSupportRequestUiEvent.OnSubjectChanged(it)) },
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.support_create_subject_placeholder),
                            color = secondaryText
                        )
                    },
                    singleLine = true,
                    isError = state.validationError == CreateSupportValidationError.SUBJECT_REQUIRED,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = border,
                        focusedContainerColor = surface,
                        unfocusedContainerColor = surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.validationError == CreateSupportValidationError.SUBJECT_REQUIRED) {
                    Text(
                        text = stringResource(Res.string.support_validation_subject),
                        fontSize = 12.sp,
                        color = errorRed
                    )
                }
            }

            // Description
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel(stringResource(Res.string.support_create_description_label))
                OutlinedTextField(
                    value = state.description,
                    onValueChange = { onEvent(CreateSupportRequestUiEvent.OnDescriptionChanged(it)) },
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.support_create_description_placeholder),
                            color = secondaryText
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    isError = state.validationError == CreateSupportValidationError.DESCRIPTION_REQUIRED,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = border,
                        focusedContainerColor = surface,
                        unfocusedContainerColor = surface
                    ),
                    supportingText = {
                        Text(
                            text = "${state.description.length}/$MAX_SUPPORT_DESCRIPTION_LENGTH",
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.validationError == CreateSupportValidationError.DESCRIPTION_REQUIRED) {
                    Text(
                        text = stringResource(Res.string.support_validation_description),
                        fontSize = 12.sp,
                        color = errorRed
                    )
                }
            }

            // Attachments
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(Res.string.support_create_attachments_label))
                Text(
                    text = stringResource(Res.string.support_create_attachments_hint),
                    fontSize = 12.sp,
                    color = secondaryText
                )
                if (state.attachments.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.attachments.forEach { attachment ->
                            SupportAttachmentDraftChip(
                                attachment = attachment,
                                onRemove = {
                                    onEvent(CreateSupportRequestUiEvent.OnRemoveAttachment(attachment.id))
                                }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (state.attachments.size >= MAX_SUPPORT_ATTACHMENTS) {
                            coroutineScope.launch { snackbarHostState.showSnackbar(attachmentLimitMsg) }
                        } else {
                            filePicker.launch()
                        }
                    },
                    enabled = !state.isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = softSurface,
                        contentColor = text
                    )
                ) {
                    Text(stringResource(Res.string.support_add_attachment))
                }
            }

            if (state.submitFailure != null) {
                Text(
                    text = supportFailureMessage(state.submitFailure),
                    fontSize = 13.sp,
                    color = errorRed
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { onEvent(CreateSupportRequestUiEvent.OnSubmit) },
                enabled = !state.isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.support_submitting))
                } else {
                    Text(
                        text = stringResource(Res.string.support_submit_button),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(label: String) {
    Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = text
    )
}
