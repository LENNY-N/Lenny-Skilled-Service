package org.lenny.project.providers.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.invite_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.star_icon
import lenny.shared.generated.resources.verified_icon
import lenny.shared.generated.resources.work_icon
import lenny.shared.generated.resources.yes_calendar_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.Provider
import org.lenny.project.home.components.IconText
import org.lenny.project.theme.*

@Composable
fun MatchingProviderCard(
    provider: Provider,
    onInvite: () -> Unit,
    onViewProfile: () -> Unit,
    modifier: Modifier = Modifier,
    photo: DrawableResource? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(softSurface),
                contentAlignment = Alignment.Center
            ) {
                if (photo != null) {
                    Image(
                        painter = painterResource(photo),
                        contentDescription = provider.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        painter = painterResource(Res.drawable.person_icon),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = provider.name,
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (provider.isVerified) {
                        IconText(
                            icon = Res.drawable.verified_icon,
                            text = "Verified",
                            tint = primary,
                            backGroundColor = tealTint,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                            fontSize = 12
                        )
                    }
                }

                Text(
                    text = "${provider.trade} • ${provider.tags.take(2).joinToString(" & ")}",
                    fontSize = 11.sp,
                    color = text,
                    maxLines = 2,
                    lineHeight = 15.sp,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Certified trades specialist",
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconText(
                icon = Res.drawable.star_icon,
                text = provider.rating.toString(),
                textColor = text_black,
                fontSize = 12
            )

            Spacer(Modifier.width(4.dp))

            Text(
                text = "(${provider.reviewCount} reviews)",
                fontSize = 10.sp,
                color = text,
                modifier = Modifier.weight(1f)
            )

            Icon(
                painter = painterResource(Res.drawable.work_icon),
                contentDescription = null,
                tint = secondaryText,
                modifier = Modifier.size(13.dp)
            )

            Spacer(Modifier.width(4.dp))

            Text(
                text = "${provider.completedJobs} jobs",
                fontSize = 10.sp,
                color = secondaryText
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(softSurface)
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                IconText(
                    icon = Res.drawable.main_location_icon,
                    text = "Service Area: ${provider.area}",
                    tint = text_gray,
                    overflow = TextOverflow.Ellipsis,
                    textColor = text_gray,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (provider.isAvailable) primary else secondaryText)
                )
                IconText(
                    icon = if (provider.isAvailable) Res.drawable.yes_calendar_icon else Res.drawable.calendar_icon,
                    text = if (provider.isAvailable) "Available Today" else "Currently Unavailable",
                    tint = text_gray,
                    overflow = TextOverflow.Ellipsis,
                    textColor = if (provider.isAvailable) primary else secondaryText,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = provider.responseTime,
                    fontSize = 10.sp,
                    color = if (provider.isAvailable) primary else secondaryText
                )
            }
        }

        Text(
            text = provider.bio,
            fontSize = 11.sp,
            color = secondaryText,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "STARTING RATE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText
                )

                Text(
                    "ETB ${provider.hourlyRate}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = text
                )
            }

            Text(
                "Base diagnostic & labor rate",
                fontSize = 9.sp,
                color = secondaryText
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onInvite,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = softSurface,
                    contentColor = text
                ),
                contentPadding = PaddingValues(4.dp)
            ) {
                IconText(
                    icon = Res.drawable.invite_icon,
                    text = "Invite",
                    fontSize = 13,
                    tint = text_black,
                    textColor = text_black,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onViewProfile,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(4.dp)
            ) {
                Text(
                    text = "View Profile",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
