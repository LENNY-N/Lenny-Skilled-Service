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
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.notifications.domain.InboxNotification
import org.lenny.project.notifications.domain.NotificationCategory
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
    val category = notification.category
    val iconTint = when {
        !notification.isRead -> colors.primary
        category == NotificationCategory.BOOKING_CANCELLED -> colors.errorRed
        else -> colors.secondaryText
    }
    Row(
        modifier.fillMaxWidth()
            .semantics(mergeDescendants = true) { if (!notification.isRead) stateDescription = unreadDescription }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(42.dp).background(if (notification.isRead) colors.softSurface else colors.tealTint, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(painterResource(category.iconResource()), null, Modifier.size(22.dp), tint = iconTint) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            category.labelResource()?.let { labelRes ->
                Text(
                    text = stringResource(labelRes),
                    color = if (notification.isRead) colors.secondaryText else colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(notification.title, color = colors.text, fontSize = 14.sp, fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.SemiBold)
            Text(notification.message, color = colors.secondaryText, fontSize = 14.sp, lineHeight = 21.sp)
            Text(rememberRelativeTimeText(notification.createdAt.toString()), color = colors.secondaryText, fontSize = 12.sp)
        }
        if (!notification.isRead) Box(Modifier.padding(top = 6.dp).size(7.dp).background(colors.primary, CircleShape))
    }
}

private fun NotificationCategory.iconResource(): DrawableResource = when (this) {
    NotificationCategory.INVITATION -> Res.drawable.invite_icon
    NotificationCategory.PROPOSAL -> Res.drawable.document_icon
    NotificationCategory.BOOKING_CONFIRMED -> Res.drawable.yes_calendar_icon
    NotificationCategory.BOOKING_CANCELLED -> Res.drawable.close_icon
    NotificationCategory.BOOKING_RESCHEDULED -> Res.drawable.calendar_icon
    NotificationCategory.SERVICE_COMPLETED -> Res.drawable.verified_icon
    NotificationCategory.VERIFICATION_STATUS -> Res.drawable.id_icon
    NotificationCategory.MESSAGE -> Res.drawable.message_icon
    NotificationCategory.SUPPORT_CASE -> Res.drawable.info_icon
    NotificationCategory.POSTING_FEE_STATUS -> Res.drawable.price_icon
    NotificationCategory.GENERAL -> Res.drawable.notification_icon
}

private fun NotificationCategory.labelResource(): StringResource? = when (this) {
    NotificationCategory.INVITATION -> Res.string.notifications_type_invitation
    NotificationCategory.PROPOSAL -> Res.string.notifications_type_proposal
    NotificationCategory.BOOKING_CONFIRMED -> Res.string.notifications_type_booking_confirmed
    NotificationCategory.BOOKING_CANCELLED -> Res.string.notifications_type_booking_cancelled
    NotificationCategory.BOOKING_RESCHEDULED -> Res.string.notifications_type_booking_rescheduled
    NotificationCategory.SERVICE_COMPLETED -> Res.string.notifications_type_service_completed
    NotificationCategory.VERIFICATION_STATUS -> Res.string.notifications_type_verification
    NotificationCategory.MESSAGE -> Res.string.notifications_type_message
    NotificationCategory.SUPPORT_CASE -> Res.string.notifications_type_support
    NotificationCategory.POSTING_FEE_STATUS -> Res.string.notifications_type_posting_fee
    NotificationCategory.GENERAL -> null
}
