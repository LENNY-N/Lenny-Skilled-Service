package org.lenny.project.providers.components

import lenny.shared.generated.resources.ui_review_count_parenthesized
import lenny.shared.generated.resources.ui_job_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_etb_value
import lenny.shared.generated.resources.jobs_view_profile
import lenny.shared.generated.resources.providers_available_today
import lenny.shared.generated.resources.providers_base_diagnostic_labor_rate
import lenny.shared.generated.resources.providers_certified_trades_specialist
import lenny.shared.generated.resources.providers_currently_unavailable
import lenny.shared.generated.resources.providers_already_invited
import lenny.shared.generated.resources.providers_invite
import lenny.shared.generated.resources.providers_service_area_value
import lenny.shared.generated.resources.providers_starting_rate
import lenny.shared.generated.resources.providers_verified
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
import lenny.shared.generated.resources.jobs_list_not_specified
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
    photo: DrawableResource? = null,
    categoryId: String? = null,
    isInvited: Boolean = false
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
            ProviderAvatar(
                provider = provider,
                modifier = Modifier.size(68.dp).clip(RoundedCornerShape(9.dp)).background(softSurface),
                samplePhoto = photo
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = provider.displayName(),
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
                            text = stringResource(Res.string.providers_verified),
                            tint = primary,
                            backGroundColor = tealTint,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                            fontSize = 12
                        )
                    }
                }

                Text(
                    text = provider.mainCategoryLabel(categoryId),
                    fontSize = 11.sp,
                    color = text,
                    maxLines = 2,
                    lineHeight = 15.sp,
                    overflow = TextOverflow.Ellipsis
                )

//                Text(
//                    text = stringResource(Res.string.providers_certified_trades_specialist),
//                    fontSize = 10.sp,
//                    color = secondaryText
//                )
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
                text = pluralStringResource(Res.plurals.ui_review_count_parenthesized, provider.reviewCount, provider.reviewCount),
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
                text = pluralStringResource(Res.plurals.ui_job_count, provider.completedJobs, provider.completedJobs),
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
                    text = stringResource(Res.string.providers_service_area_value, provider.area),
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
//                Box(
//                    modifier = Modifier
//                        .size(7.dp)
//                        .clip(CircleShape)
//                        .background(if (provider.isAvailable) primary else secondaryText)
//                )
                IconText(
                    icon = if (provider.isAvailable) Res.drawable.yes_calendar_icon else Res.drawable.calendar_icon,
                    text = if (provider.isAvailable) stringResource(Res.string.providers_available_today) else stringResource(Res.string.providers_currently_unavailable),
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
        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "Bio: ",
                fontSize = 11.sp,
                color = secondaryText,
                lineHeight = 16.sp,
                maxLines = 2,
            )
            Text(
                text = provider.bio,
                fontSize = 11.sp,
                color = secondaryText,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

//                Text(
//                    stringResource(Res.string.providers_starting_rate),
//                    fontSize = 9.sp,
//                    fontWeight = FontWeight.SemiBold,
//                    color = secondaryText
//                )

                Text(
                    if (provider.hourlyRate >= 0) stringResource(Res.string.jobs_etb_value, provider.hourlyRate)
                    else stringResource(Res.string.jobs_list_not_specified),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = text
                )


            Text(
                stringResource(Res.string.providers_base_diagnostic_labor_rate),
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
                enabled = !isInvited,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isInvited) tealTint else softSurface,
                    contentColor = if (isInvited) primary else text,
                    disabledContainerColor = tealTint,
                    disabledContentColor = primary
                ),
                contentPadding = PaddingValues(4.dp)
            ) {
                IconText(
                    icon = Res.drawable.invite_icon,
                    text = stringResource(
                        if (isInvited) Res.string.providers_already_invited else Res.string.providers_invite
                    ),
                    fontSize = 13,
                    tint = if (isInvited) primary else text_black,
                    textColor = if (isInvited) primary else text_black,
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
                    text = stringResource(Res.string.jobs_view_profile),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
