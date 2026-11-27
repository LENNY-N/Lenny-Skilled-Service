package org.lenny.project.notifications.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.notifications.domain.InboxNotification
import org.lenny.project.theme.LennyTheme
import org.lenny.project.utils.rememberRelativeTimeText

@Composable
fun NotificationRow(
    notification: InboxNotification,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LennyTheme.colors
    val unreadDescription = stringResource(Res.string.notifications_unread)
    // Messaging navigation stays disabled until that feature is implemented.
    // onOpenConversation(notification.relatedEntityId)
    Row(
        modifier.fillMaxWidth()
            .semantics(mergeDescendants = true) { if (!notification.isRead) stateDescription = unreadDescription }
            .clickable(enabled = enabled && !notification.isRead, onClick = onClick)
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(42.dp).background(if (notification.isRead) colors.softSurface else colors.tealTint, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(painterResource(Res.drawable.notification_icon), null, Modifier.size(22.dp), tint = if (notification.isRead) colors.secondaryText else colors.primary) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(notification.title, color = colors.text, fontSize = 14.sp, fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.SemiBold)
            Text(notification.message, color = colors.secondaryText, fontSize = 14.sp, lineHeight = 21.sp)
            Text(rememberRelativeTimeText(notification.createdAt.toString()), color = colors.secondaryText, fontSize = 12.sp)
        }
        if (!notification.isRead) Box(Modifier.padding(top = 6.dp).size(7.dp).background(colors.primary, CircleShape))
    }
}
