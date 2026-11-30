package org.lenny.project.messaging.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.messages_chat_empty_body
import lenny.shared.generated.resources.messages_chat_empty_title
import lenny.shared.generated.resources.messages_chat_load_failed
import lenny.shared.generated.resources.messages_closed_notice
import lenny.shared.generated.resources.messages_load_older
import lenny.shared.generated.resources.messages_retry
import lenny.shared.generated.resources.messages_send_failed
import lenny.shared.generated.resources.messages_title
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.messaging.domain.ConversationState
import org.lenny.project.messaging.presentation.components.MessageBubble
import org.lenny.project.messaging.presentation.components.MessageComposer
import org.lenny.project.theme.background
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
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
    val sendFailedText = stringResource(Res.string.messages_send_failed)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ChatEffect.SendFailed -> snackbarHostState.showSnackbar(sendFailedText)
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
    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopBar(
                title = state.title ?: stringResource(Res.string.messages_title),
                onBack = onBack
            )
        },
        bottomBar = {
            if (state.conversationState == ConversationState.CLOSED) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(Res.string.messages_closed_notice),
                        color = secondaryText,
                        fontSize = 13.sp
                    )
                }
            } else if (!state.isLoading && state.error == null) {
                MessageComposer(
                    value = state.draftText,
                    isSending = state.isSending,
                    enabled = state.conversationId != null,
                    onValueChange = { onEvent(ChatUiEvent.DraftChanged(it)) },
                    onSend = { onEvent(ChatUiEvent.SendMessage) }
                )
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
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(Res.string.messages_chat_load_failed),
                        color = text,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { onEvent(ChatUiEvent.Retry) },
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) {
                        Text(stringResource(Res.string.messages_retry))
                    }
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
                        MessageBubble(message = message)
                    }
                }
            }
        }
    }
}
