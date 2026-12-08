package org.lenny.project.notifications

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.notifications.components.NotificationRow
import org.lenny.project.notifications.domain.InboxNotification
import org.lenny.project.notifications.domain.NotificationDay
import org.lenny.project.notifications.domain.NotificationsFailure
import org.lenny.project.notifications.domain.notificationDay
import org.lenny.project.notifications.presentation.*
import org.lenny.project.theme.LennyTheme
import org.lenny.project.utils.components.ShimmerCircle
import org.lenny.project.utils.components.ShimmerLine
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onBack: () -> Unit,
    onNavigate: (InboxNotification) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(NotificationsUiEvent.Refresh) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NotificationsEffect.Navigate -> onNavigate(effect.notification)
            }
        }
    }
    val now by produceState(Clock.System.now()) {
        while (true) {
            delay(60_000)
            value = Clock.System.now()
        }
    }
    NotificationsContent(state, viewModel::onEvent, onBack, now = now)
}

@Composable
fun NotificationsContent(
    state: NotificationsUiState,
    onEvent: (NotificationsUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Clock.System.now()
) {
    val colors = LennyTheme.colors
    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                Box(Modifier.fillMaxWidth().heightIn(min = 58.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                        Icon(
                            painterResource(Res.drawable.arrow), stringResource(Res.string.notifications_back),
                            modifier = Modifier.size(20.dp).rotate(180f), tint = colors.text
                        )
                    }
                    Text(stringResource(Res.string.notifications_title), color = colors.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    IconButton(
                        onClick = { onEvent(NotificationsUiEvent.Refresh) },
                        enabled = !state.isLoading && !state.isUpdating,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
                    ) {
                        Icon(painterResource(Res.drawable.replace_icon), stringResource(Res.string.notifications_refresh), Modifier.size(22.dp), tint = colors.text)
                    }
                }
                HorizontalDivider(color = colors.border)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
        ) {
            item {
                Text(stringResource(Res.string.notifications_heading), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.notifications_subtitle), fontSize = 14.sp, color = colors.secondaryText)
                Spacer(Modifier.height(12.dp))
                // FlowRow keeps the controls accessible with larger fonts and narrow screens.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = state.filter == NotificationFilter.ALL,
                        enabled = !state.isUpdating,
                        onClick = { onEvent(NotificationsUiEvent.SelectFilter(NotificationFilter.ALL)) },
                        label = { Text(if (state.unreadCount > 0) stringResource(Res.string.notifications_all_count, state.unreadCount) else stringResource(Res.string.notifications_all)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary)
                    )
                    FilterChip(
                        selected = state.filter == NotificationFilter.UNREAD,
                        enabled = !state.isUpdating,
                        onClick = { onEvent(NotificationsUiEvent.SelectFilter(NotificationFilter.UNREAD)) },
                        label = { Text(stringResource(Res.string.notifications_unread)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary)
                    )
                    TextButton(
                        onClick = { onEvent(NotificationsUiEvent.MarkAllRead) },
                        enabled = state.unreadCount > 0 && !state.isLoading && !state.isUpdating
                    ) { Text(stringResource(Res.string.notifications_mark_all)) }
                }
                if (state.updateFailed) {
                    Text(notificationErrorText(state.updateFailure, isUpdate = true), color = colors.errorRed, modifier = Modifier.padding(vertical = 12.dp))
                }
                if (state.loadFailed) {
                    Text(notificationErrorText(state.loadFailure, isUpdate = false), color = colors.errorRed, modifier = Modifier.padding(top = 12.dp))
                    TextButton(onClick = { onEvent(NotificationsUiEvent.Retry) }) { Text(stringResource(Res.string.notifications_retry)) }
                }
            }
            when {
                state.isLoading -> items(3) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ShimmerCircle(42.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ShimmerLine(0.8f, 16.dp)
                            ShimmerLine(1f, 12.dp)
                            ShimmerLine(0.4f, 12.dp)
                        }
                    }
                }
                state.visibleNotifications.isEmpty() && !state.loadFailed -> item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(painterResource(Res.drawable.notification_icon), null, Modifier.size(40.dp), tint = colors.primary)
                        Text(
                            stringResource(if (state.filter == NotificationFilter.UNREAD) Res.string.notifications_caught_up else Res.string.notifications_empty_title),
                            fontWeight = FontWeight.SemiBold, color = colors.text
                        )
                        Text(
                            stringResource(if (state.filter == NotificationFilter.UNREAD) Res.string.notifications_no_unread else Res.string.notifications_empty_body),
                            color = colors.secondaryText, fontSize = 14.sp
                        )
                    }
                }
                else -> NotificationDay.entries.forEach { day ->
                    val notifications = state.visibleNotifications.filter { notificationDay(it.createdAt, now) == day }
                    if (notifications.isNotEmpty()) {
                        item(key = day) {
                            Text(
                                stringResource(when (day) {
                                    NotificationDay.TODAY -> Res.string.notifications_today
                                    NotificationDay.YESTERDAY -> Res.string.notifications_yesterday
                                    NotificationDay.EARLIER -> Res.string.notifications_earlier
                                }),
                                color = colors.secondaryText, fontSize = 13.sp,
                                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                            )
                        }
                        items(notifications, key = { it.id }) { notification ->
                            NotificationRow(
                                notification,
                                onClick = { onEvent(NotificationsUiEvent.OpenNotification(notification.id)) },
                                enabled = !state.isUpdating
                            )
                            HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun notificationErrorText(failure: NotificationsFailure?, isUpdate: Boolean): String = stringResource(
    when (failure) {
        NotificationsFailure.UNAUTHENTICATED -> Res.string.notifications_sign_in_required
        NotificationsFailure.FORBIDDEN -> Res.string.notifications_forbidden
        else -> if (isUpdate) Res.string.notifications_update_failed else Res.string.notifications_load_failed
    }
)
