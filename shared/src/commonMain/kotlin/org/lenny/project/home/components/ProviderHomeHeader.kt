package org.lenny.project.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.message_icon
import lenny.shared.generated.resources.notification_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.*

@Composable
fun ProviderHomeHeader(
    providerName: String,
    district: String,
    hasNotifications: Boolean = true,
    onChangeDistrict: () -> Unit = {},
    onMessagesClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Hello, $providerName",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = text,
                letterSpacing = (-0.5).sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable { onChangeDistrict() }
            ) {
                Icon(
                    painter = painterResource(Res.drawable.main_location_icon),
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(12.dp)
                )

                Text(
                    text = district,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondaryText
                )

                Icon(
                    painter = painterResource(Res.drawable.dropdown_icon),
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(10.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Messages button
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = surface,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .size(40.dp)
                    .clickable { onMessagesClick() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.message_icon),
                        contentDescription = "Messages",
                        tint = text,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Notifications button with unread indicator
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = surface,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .size(40.dp)
                    .clickable { onNotificationsClick() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.notification_icon),
                        contentDescription = "Notifications",
                        tint = text,
                        modifier = Modifier.size(17.dp)
                    )

                    if (hasNotifications) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 9.dp, end = 9.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(primary)
                        )
                    }
                }
            }
        }
    }
}
