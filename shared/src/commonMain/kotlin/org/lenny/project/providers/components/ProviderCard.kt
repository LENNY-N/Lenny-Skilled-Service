package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_view_profile
import lenny.shared.generated.resources.providers_available
import lenny.shared.generated.resources.providers_etb_value_hr
import lenny.shared.generated.resources.providers_invite
import lenny.shared.generated.resources.providers_value_km
import lenny.shared.generated.resources.providers_verified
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.jobs_list_not_specified
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.verified_inline_status
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.Provider
import org.lenny.project.theme.*

@Composable
fun ProviderCard(
    provider: Provider,
    onViewProfile: () -> Unit,
    onInvite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top row: avatar + name + verified + distance
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avatar placeholder
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(tealTint),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = provider.name.take(1).uppercase(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = provider.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                        if (provider.isVerified) {
                            Icon(
                                painter = painterResource(Res.drawable.verified_inline_status),
                                contentDescription = stringResource(Res.string.providers_verified),
                                tint = primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = provider.trade,
                        fontSize = 12.sp,
                        color = secondaryText
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StarRatingRow(
                            rating = provider.rating,
                            starSize = 12
                        )
                        Text(
                            text = "${provider.rating} (${provider.reviewCount})",
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    }
                }

                // Distance badge
                Column(horizontalAlignment = Alignment.End) {
                    if (provider.distanceKm.isFinite()) Surface(
                        color = softSurface,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.location_icon),
                                contentDescription = null,
                                tint = secondaryText,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = stringResource(Res.string.providers_value_km, provider.distanceKm),
                                fontSize = 10.sp,
                                color = secondaryText
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = if (provider.hourlyRate >= 0) stringResource(Res.string.providers_etb_value_hr, provider.hourlyRate)
                        else stringResource(Res.string.jobs_list_not_specified),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
            }

            // Tags row
            if (provider.tags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    provider.tags.take(3).forEach { tag ->
                        Text(
                            text = tag,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(softSurface)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }
            }

            // Location + availability row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.location_icon),
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = provider.area,
                    fontSize = 11.sp,
                    color = secondaryText,
                    modifier = Modifier.weight(1f)
                )
                if (provider.isAvailable) {
                    Text(
                        text = stringResource(Res.string.providers_available),
                        fontSize = 10.sp,
                        color = Color(0xFF27AE60)
                    )
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewProfile,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, primary),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(stringResource(Res.string.jobs_view_profile), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onInvite,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(stringResource(Res.string.providers_invite), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
