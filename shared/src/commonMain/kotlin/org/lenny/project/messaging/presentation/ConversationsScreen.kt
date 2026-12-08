package org.lenny.project.messaging.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.messages_default_counterpart
import lenny.shared.generated.resources.messages_empty_body
import lenny.shared.generated.resources.messages_empty_title
import lenny.shared.generated.resources.messages_forbidden_notice
import lenny.shared.generated.resources.messages_load_failed
import lenny.shared.generated.resources.messages_retry
import lenny.shared.generated.resources.messages_title
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.presentation.components.ConversationCard
import org.lenny.project.theme.background
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox

@Composable
fun ConversationsScreen(
    viewModel: ConversationsViewModel,
    onBack: () -> Unit,
    onOpenChat: (conversationId: String, counterpartName: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnOpenChat by rememberUpdatedState(onOpenChat)

    LaunchedEffect(viewModel) {
        viewModel.onEvent(ConversationsUiEvent.Refresh)
        viewModel.effects.collect { effect ->
            when (effect) {
                is ConversationsEffect.NavigateToChat -> {
                    currentOnOpenChat(effect.conversationId, effect.counterpartName)
                }
            }
        }
    }

    ConversationsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun ConversationsContent(
    state: ConversationsUiState,
    onEvent: (ConversationsUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fallbackName = stringResource(Res.string.messages_default_counterpart)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.messages_title),
                onBack = onBack
            )
        }
    ) { padding ->
        LennyPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(ConversationsUiEvent.Refresh) },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = primary)
                    }
                }
                state.error != null -> {
                    val isForbidden = state.error == MessagingError.Forbidden
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(
                                if (isForbidden) Res.string.messages_forbidden_notice
                                else Res.string.messages_load_failed
                            ),
                            color = text,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        if (!isForbidden) {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { onEvent(ConversationsUiEvent.Retry) },
                                colors = ButtonDefaults.buttonColors(containerColor = primary)
                            ) {
                                Text(stringResource(Res.string.messages_retry))
                            }
                        }
                    }
                }
                state.conversations.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.messages_empty_title),
                            color = text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.messages_empty_body),
                            color = secondaryText,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.conversations, key = { it.id }) { item ->
                            ConversationCard(
                                name = item.counterpartName ?: fallbackName,
                                photoUrl = item.counterpartPhotoUrl,
                                onClick = { onEvent(ConversationsUiEvent.OpenConversation(item)) },
                                photoPath = item.counterpartPhotoPath,
                                isBlocked = item.isBlocked
                            )
                        }
                    }
                }
            }
        }
    }
}
