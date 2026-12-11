package org.lenny.project.messaging.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.messages_action_failed
import lenny.shared.generated.resources.messages_block_confirm_body
import lenny.shared.generated.resources.messages_block_confirm_title
import lenny.shared.generated.resources.messages_block_reason_harassment
import lenny.shared.generated.resources.messages_block_reason_label
import lenny.shared.generated.resources.messages_block_reason_other
import lenny.shared.generated.resources.messages_block_reason_safety
import lenny.shared.generated.resources.messages_block_reason_spam
import lenny.shared.generated.resources.messages_block_user
import lenny.shared.generated.resources.messages_blocked_by_me_notice
import lenny.shared.generated.resources.messages_blocked_cant_view_notice
import lenny.shared.generated.resources.messages_blocked_notice
import lenny.shared.generated.resources.messages_cancel
import lenny.shared.generated.resources.messages_chat_empty_body
import lenny.shared.generated.resources.messages_chat_empty_title
import lenny.shared.generated.resources.messages_chat_load_failed
import lenny.shared.generated.resources.messages_close_confirm_body
import lenny.shared.generated.resources.messages_close_confirm_title
import lenny.shared.generated.resources.messages_close_conversation
import lenny.shared.generated.resources.messages_closed_notice
import lenny.shared.generated.resources.messages_confirm
import lenny.shared.generated.resources.messages_contact_info_rejected
import lenny.shared.generated.resources.messages_forbidden_notice
import lenny.shared.generated.resources.messages_load_older
import lenny.shared.generated.resources.messages_more_options
import lenny.shared.generated.resources.messages_pre_booking_notice
import lenny.shared.generated.resources.messages_retry
import lenny.shared.generated.resources.messages_send_failed
import lenny.shared.generated.resources.messages_title
import lenny.shared.generated.resources.messages_unblock_user
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.messaging.domain.BlockReasonCategory
import org.lenny.project.messaging.domain.ConversationState
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.presentation.components.MessageBubble
import org.lenny.project.messaging.presentation.components.MessageComposer
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.pollMessagesWhileVisible()
        }
    }
    var wasStopped by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        wasStopped = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (wasStopped) {
            wasStopped = false
            viewModel.onForegroundResumed()
        }
    }
    val sendFailedText = stringResource(Res.string.messages_send_failed)
    val contactInfoRejectedText = stringResource(Res.string.messages_contact_info_rejected)
    val actionFailedText = stringResource(Res.string.messages_action_failed)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ChatEffect.SendFailed -> snackbarHostState.showSnackbar(sendFailedText)
                ChatEffect.ContactInfoRejected -> snackbarHostState.showSnackbar(contactInfoRejectedText)
                ChatEffect.ActionFailed -> snackbarHostState.showSnackbar(actionFailedText)
                ChatEffect.ScrollToBottom -> {
                    val lastIndex = state.messages.lastIndex
                    if (lastIndex >= 0) {
                        listState.animateScrollToItem(lastIndex)
                    }
                }
            }
        }
    }

    ChatContent(
        state = state,
        listState = listState,
        snackbarHostState = snackbarHostState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ChatContent(
    state: ChatUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    snackbarHostState: SnackbarHostState,
    onEvent: (ChatUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var selectedBlockReason by remember { mutableStateOf(BlockReasonCategory.OTHER) }
    var showCloseDialog by remember { mutableStateOf(false) }

    val canClose = state.conversationId != null &&
        state.conversationState == ConversationState.ACTIVE &&
        !state.isLoading &&
        state.error == null
    val canBlock = !state.counterpartAccountId.isNullOrBlank() &&
        !state.isBlocked &&
        !state.isLoading &&
        state.error == null
    val canUnblock = !state.counterpartAccountId.isNullOrBlank() &&
        state.isBlocked &&
        state.isBlockedByMe &&
        !state.isLoading &&
        state.error == null
    val hasMenuActions = canClose || canBlock || canUnblock

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            containerColor = surface,
            titleContentColor = text,
            textContentColor = secondaryText,
            title = {
                Text(
                    text = stringResource(Res.string.messages_block_confirm_title),
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.messages_block_confirm_body),
                        color = secondaryText,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.messages_block_reason_label),
                        color = text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    BlockReasonCategory.entries.forEach { reason ->
                        val labelRes = when (reason) {
                            BlockReasonCategory.HARASSMENT -> Res.string.messages_block_reason_harassment
                            BlockReasonCategory.SAFETY -> Res.string.messages_block_reason_safety
                            BlockReasonCategory.SPAM -> Res.string.messages_block_reason_spam
                            BlockReasonCategory.OTHER -> Res.string.messages_block_reason_other
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedBlockReason = reason }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedBlockReason == reason,
                                onClick = { selectedBlockReason = reason },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = primary,
                                    unselectedColor = secondaryText
                                )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(labelRes),
                                color = text,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockDialog = false
                        onEvent(ChatUiEvent.BlockUser(selectedBlockReason))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(Res.string.messages_block_user))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) {
                    Text(stringResource(Res.string.messages_cancel), color = text)
                }
            }
        )
    }

    if (showCloseDialog) {
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            containerColor = surface,
            titleContentColor = text,
            textContentColor = secondaryText,
            title = {
                Text(
                    text = stringResource(Res.string.messages_close_confirm_title),
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.messages_close_confirm_body),
                    color = secondaryText,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloseDialog = false
                        onEvent(ChatUiEvent.CloseConversation)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) {
                    Text(stringResource(Res.string.messages_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseDialog = false }) {
                    Text(stringResource(Res.string.messages_cancel), color = text)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            val moreDesc = stringResource(Res.string.messages_more_options)
            TopBar(
                title = state.title ?: stringResource(Res.string.messages_title),
                onBack = onBack,
                trailingContent = if (hasMenuActions) {
                    {
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                enabled = !state.isMutatingConversation,
                                modifier = Modifier.semantics { contentDescription = moreDesc }
                            ) {
                                Text(
                                    text = "⋮",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = text
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                containerColor = surface
                            ) {
                                if (canUnblock) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(Res.string.messages_unblock_user),
                                                color = text
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onEvent(ChatUiEvent.UnblockUser)
                                        }
                                    )
                                } else if (canBlock) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(Res.string.messages_block_user),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            selectedBlockReason = BlockReasonCategory.OTHER
                                            showBlockDialog = true
                                        }
                                    )
                                }
                                if (canClose) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(Res.string.messages_close_conversation),
                                                color = text
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showCloseDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    null
                }
            )
        },
        bottomBar = {
            when {
                state.isBlocked -> {
                    Surface(
                        color = softSurface,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(
                                    if (state.isBlockedByMe) Res.string.messages_blocked_by_me_notice
                                    else Res.string.messages_blocked_notice
                                ),
                                color = secondaryText,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            if (state.isBlockedByMe && !state.counterpartAccountId.isNullOrBlank()) {
                                TextButton(
                                    onClick = { onEvent(ChatUiEvent.UnblockUser) },
                                    enabled = !state.isMutatingConversation
                                ) {
                                    Text(
                                        text = stringResource(Res.string.messages_unblock_user),
                                        color = primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
                state.conversationState == ConversationState.CLOSED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = border, thickness = 1.dp)
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(Res.string.messages_closed_notice),
                                color = secondaryText,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                state.sendForbidden -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = border, thickness = 1.dp)
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(Res.string.messages_forbidden_notice),
                                color = secondaryText,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                !state.isLoading && state.error == null -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (state.isPreBooking) {
                            Text(
                                text = stringResource(Res.string.messages_pre_booking_notice),
                                color = secondaryText,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        MessageComposer(
                            value = state.draftText,
                            isSending = state.isSending,
                            enabled = state.conversationId != null,
                            onValueChange = { onEvent(ChatUiEvent.DraftChanged(it)) },
                            onSend = { onEvent(ChatUiEvent.SendMessage) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = primary)
                }
            }
            state.error != null -> {
                val isBlockedError = state.error == MessagingError.UserBlocked
                val isForbidden = state.error == MessagingError.Forbidden || isBlockedError
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(
                            when {
                                isBlockedError -> Res.string.messages_blocked_cant_view_notice
                                state.error == MessagingError.Forbidden -> Res.string.messages_forbidden_notice
                                else -> Res.string.messages_chat_load_failed
                            }
                        ),
                        color = text,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    if (!isForbidden) {
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { onEvent(ChatUiEvent.Retry) },
                            colors = ButtonDefaults.buttonColors(containerColor = primary)
                        ) {
                            Text(stringResource(Res.string.messages_retry))
                        }
                    }
                }
            }
            state.isBlocked && state.messages.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(
                            if (state.isBlockedByMe) Res.string.messages_blocked_by_me_notice
                            else Res.string.messages_blocked_cant_view_notice
                        ),
                        color = secondaryText,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            state.messages.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(Res.string.messages_chat_empty_title),
                        color = text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(Res.string.messages_chat_empty_body),
                        color = secondaryText,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.hasMore) {
                        item(key = "load_more") {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.padding(8.dp),
                                        color = primary
                                    )
                                } else {
                                    TextButton(onClick = { onEvent(ChatUiEvent.LoadOlderMessages) }) {
                                        Text(stringResource(Res.string.messages_load_older))
                                    }
                                }
                            }
                        }
                    }
                    items(state.messages, key = { it.id }) { message ->
                        MessageBubble(
                            message = message,
                            onRetryClick = if (message.deliveryStatus == MessageDeliveryStatus.FAILED) {
                                { onEvent(ChatUiEvent.RetryFailedMessage(message.id)) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}
