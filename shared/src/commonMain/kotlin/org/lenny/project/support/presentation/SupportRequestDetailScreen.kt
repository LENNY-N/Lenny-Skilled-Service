package org.lenny.project.support.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import lenny.shared.generated.resources.support_detail_attachments_label
import lenny.shared.generated.resources.support_detail_booking_label
import lenny.shared.generated.resources.support_detail_description_label
import lenny.shared.generated.resources.support_detail_needs_info_hint
import lenny.shared.generated.resources.support_detail_needs_info_title
import lenny.shared.generated.resources.support_detail_no_responses
import lenny.shared.generated.resources.support_detail_reply_empty
import lenny.shared.generated.resources.support_detail_reply_placeholder
import lenny.shared.generated.resources.support_detail_resolution_default
import lenny.shared.generated.resources.support_detail_resolution_title
import lenny.shared.generated.resources.support_detail_responses_label
import lenny.shared.generated.resources.support_detail_send_reply
import lenny.shared.generated.resources.support_detail_sending_reply
import lenny.shared.generated.resources.support_detail_status_label
import lenny.shared.generated.resources.support_detail_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lenny.project.support.domain.SupportRequestStatus
import org.lenny.project.support.presentation.components.SupportAttachmentDraftChip
import org.lenny.project.support.presentation.components.SupportAttachmentRow
import org.lenny.project.support.presentation.components.SupportErrorState
import org.lenny.project.support.presentation.components.SupportMessageCard
import org.lenny.project.support.presentation.components.SupportStatusChip
import org.lenny.project.support.presentation.components.SupportStatusTracker
import org.lenny.project.support.presentation.components.readSupportAttachmentDraft
import org.lenny.project.support.presentation.components.supportCategoryLabel
import org.lenny.project.support.presentation.components.supportFailureMessage
import org.lenny.project.support.presentation.components.supportTypeLabel
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.lightGreen
import org.lenny.project.theme.lightRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.primaryDark
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.rememberRelativeTimeText

@Composable
fun SupportRequestDetailScreen(
    requestId: String,
    onBack: () -> Unit,
    viewModel: SupportRequestDetailViewModel = koinViewModel(
        key = "support-detail-$requestId",
        parameters = { parametersOf(requestId) }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SupportRequestDetailContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportRequestDetailContent(
    state: SupportRequestDetailUiState,
    onEvent: (SupportRequestDetailUiEvent) -> Unit,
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
                if (state.replyAttachments.size >= MAX_SUPPORT_ATTACHMENTS) {
                    snackbarHostState.showSnackbar(attachmentLimitMsg)
                    return@launch
                }
                try {
                    val draft = readSupportAttachmentDraft(file)
                    onEvent(SupportRequestDetailUiEvent.OnAddReplyAttachment(draft))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    snackbarHostState.showSnackbar(attachmentFailedMsg)
                }
            }
        }
    }

    Scaffold(
        containerColor = background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            val title = state.detail?.let { "#${it.referenceCode}" }
                ?: stringResource(Res.string.support_detail_title)
            TopBar(
                title = title,
                onBack = onBack,
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        LennyPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(SupportRequestDetailUiEvent.OnRefresh) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(background)
                .imePadding()
                .navigationBarsPadding()
        ) {
            val detail = state.detail
            when {
                state.isLoading && detail == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = primary)
                    }
                }
                state.failure != null && detail == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        SupportErrorState(
                            failure = state.failure,
                            onRetry = { onEvent(SupportRequestDetailUiEvent.OnRefresh) }
                        )
                    }
                }
                detail != null -> {
                    val createdText = rememberRelativeTimeText(detail.createdAt.toString())
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header & Status Tracker
                        item(key = "header") {
                            Surface(
                                color = surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${supportTypeLabel(detail.type)} • ${supportCategoryLabel(detail.category)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = secondaryText
                                        )
                                        SupportStatusChip(status = detail.status)
                                    }

                                    Text(
                                        text = detail.subject,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = text
                                    )

                                    Text(
                                        text = createdText,
                                        fontSize = 12.sp,
                                        color = secondaryText
                                    )

                                    Text(
                                        text = stringResource(Res.string.support_detail_status_label),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryText
                                    )
                                    SupportStatusTracker(status = detail.status)
                                }
                            }
                        }

                        // Linked Booking
                        if (detail.booking != null) {
                            item(key = "booking") {
                                Surface(
                                    color = surface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, border)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.support_detail_booking_label),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = secondaryText
                                        )
                                        Text(
                                            text = detail.booking.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = text
                                        )
                                        val meta = listOfNotNull(
                                            detail.booking.counterpartyName.takeIf { it.isNotBlank() },
                                            detail.booking.scheduledDate.takeIf { it.isNotBlank() },
                                            detail.booking.status.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(text = meta, fontSize = 13.sp, color = secondaryText)
                                        }
                                    }
                                }
                            }
                        }

                        // Resolution Banner
                        if (state.isResolvedOrClosed) {
                            item(key = "resolution") {
                                val resolvedTime = detail.resolvedAt?.let {
                                    rememberRelativeTimeText(it.toString())
                                }
                                Surface(
                                    color = lightGreen,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.3f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.support_detail_resolution_title),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = primaryDark
                                            )
                                            if (resolvedTime != null) {
                                                Text(
                                                    text = resolvedTime,
                                                    fontSize = 11.sp,
                                                    color = primaryDark
                                                )
                                            }
                                        }
                                        Text(
                                            text = detail.resolutionSummary?.takeIf { it.isNotBlank() }
                                                ?: stringResource(Res.string.support_detail_resolution_default),
                                            fontSize = 14.sp,
                                            color = text,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Needs Info Callout
                        if (detail.status == SupportRequestStatus.NEEDS_INFO) {
                            item(key = "needs-info-banner") {
                                Surface(
                                    color = lightRed,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, errorRed.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.support_detail_needs_info_title),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = errorRed
                                        )
                                        Text(
                                            text = stringResource(Res.string.support_detail_needs_info_hint),
                                            fontSize = 13.sp,
                                            color = text
                                        )
                                    }
                                }
                            }
                        }

                        // Description & Initial Attachments
                        item(key = "description") {
                            Surface(
                                color = surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, border)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(Res.string.support_detail_description_label),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryText
                                    )
                                    Text(
                                        text = detail.description,
                                        fontSize = 14.sp,
                                        color = text,
                                        lineHeight = 20.sp
                                    )
                                    if (detail.attachments.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(Res.string.support_detail_attachments_label),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = secondaryText
                                        )
                                        detail.attachments.forEach { attachment ->
                                            SupportAttachmentRow(attachment = attachment)
                                        }
                                    }
                                }
                            }
                        }

                        // Responses Thread Header
                        item(key = "responses-header") {
                            Text(
                                text = stringResource(Res.string.support_detail_responses_label),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = text
                            )
                        }

                        if (detail.messages.isEmpty()) {
                            item(key = "no-responses") {
                                Surface(
                                    color = softSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, border)
                                ) {
                                    Text(
                                        text = stringResource(Res.string.support_detail_no_responses),
                                        fontSize = 13.sp,
                                        color = secondaryText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(detail.messages, key = { it.id }) { message ->
                                SupportMessageCard(message = message)
                            }
                        }

                        // Additional Info / Reply Composer
                        if (state.canSubmitAdditionalInfo) {
                            item(key = "reply-composer") {
                                Surface(
                                    color = surface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, border)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = state.replyText,
                                            onValueChange = {
                                                onEvent(SupportRequestDetailUiEvent.OnReplyTextChanged(it))
                                            },
                                            placeholder = {
                                                Text(
                                                    text = stringResource(Res.string.support_detail_reply_placeholder),
                                                    color = secondaryText
                                                )
                                            },
                                            minLines = 3,
                                            maxLines = 6,
                                            isError = state.replyValidationError,
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = primary,
                                                unfocusedBorderColor = border,
                                                focusedContainerColor = softSurface,
                                                unfocusedContainerColor = softSurface
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        if (state.replyValidationError) {
                                            Text(
                                                text = stringResource(Res.string.support_detail_reply_empty),
                                                fontSize = 12.sp,
                                                color = errorRed
                                            )
                                        }

                                        if (state.replyAttachments.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                state.replyAttachments.forEach { attachment ->
                                                    SupportAttachmentDraftChip(
                                                        attachment = attachment,
                                                        onRemove = {
                                                            onEvent(
                                                                SupportRequestDetailUiEvent.OnRemoveReplyAttachment(
                                                                    attachment.id
                                                                )
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        if (state.replyFailure != null) {
                                            Text(
                                                text = supportFailureMessage(state.replyFailure),
                                                fontSize = 12.sp,
                                                color = errorRed
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (state.replyAttachments.size >= MAX_SUPPORT_ATTACHMENTS) {
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar(attachmentLimitMsg)
                                                        }
                                                    } else {
                                                        filePicker.launch()
                                                    }
                                                },
                                                enabled = !state.isSendingReply,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, border),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = softSurface,
                                                    contentColor = text
                                                )
                                            ) {
                                                Text(stringResource(Res.string.support_add_attachment))
                                            }

                                            Button(
                                                onClick = { onEvent(SupportRequestDetailUiEvent.OnSendReply) },
                                                enabled = !state.isSendingReply,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = primary,
                                                    contentColor = Color.White
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                if (state.isSendingReply) {
                                                    CircularProgressIndicator(
                                                        color = Color.White,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(stringResource(Res.string.support_detail_sending_reply))
                                                } else {
                                                    Text(stringResource(Res.string.support_detail_send_reply))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
