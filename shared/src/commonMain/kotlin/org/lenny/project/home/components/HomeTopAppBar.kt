package org.lenny.project.home.components

import lenny.shared.generated.resources.customer_home_title
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.language_change_description
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import lenny.shared.generated.resources.edit_profile_notifications
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.notification_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.background
import org.lenny.project.theme.primary
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text


@Composable
fun HomeTopAppBar(
    title: String = stringResource(Res.string.customer_home_title),
    language: String = "EN",
    hasNotifications: Boolean = true,
    onLanguageClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val languageDescription = stringResource(Res.string.language_change_description, language)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(57.dp)
            .background(background)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            modifier = Modifier.align(Alignment.Center),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = text
        )

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Language selector
            Box(
                modifier = Modifier
                    .size(width = 66.dp, height = 50.dp)
                    .semantics { contentDescription = languageDescription }
                    .clickable(onClick = onLanguageClick)
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = language,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = primary
                    )
                }
            }

            // Notification button
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clickable(onClick = onNotificationClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        Res.drawable.notification_icon
                    ),
                    contentDescription = stringResource(Res.string.edit_profile_notifications),
                    tint = text,
                    modifier = Modifier.size(30.dp)
                )

                if (hasNotifications) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 9.dp, end = 9.dp)
                            .size(12.dp)
                            .background(
                                primary,
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}
