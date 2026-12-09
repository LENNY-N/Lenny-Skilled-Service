package org.lenny.project.jobs.components

import lenny.shared.generated.resources.ui_invitation_experience
import lenny.shared.generated.resources.ui_rating_with_reviews
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_rating
import lenny.shared.generated.resources.jobs_verified
import lenny.shared.generated.resources.jobs_verified_provider
import lenny.shared.generated.resources.jobs_view_profile
import lenny.shared.generated.resources.jobs_you_are_inviting_this_provider_to_review_your_job_request
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_icon
import lenny.shared.generated.resources.star_icon
import lenny.shared.generated.resources.verified_icon_2
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.Provider
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.providers.components.displayName
import org.lenny.project.providers.components.mainCategoryLabel
import org.lenny.project.theme.*

@Composable
fun ProviderInvitationCard(
    provider: Provider,
    onViewProfile: () -> Unit,
    modifier: Modifier = Modifier,
    profilePhoto: Painter? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = surface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
//                Box(modifier = Modifier.size(54.dp)) {
                    val avatarModifier = Modifier.size(50.dp).clip(CircleShape).background(tealTint)
                    if (profilePhoto != null) {
                        Image(
                            painter = profilePhoto,
                            contentDescription = provider.displayName(),
                            modifier = avatarModifier,
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        ProviderAvatar(
                            provider = provider,
                            modifier = avatarModifier,
                            showInitial = true,
                            initialSize = 21.sp
                        )
                    }

//                    if (provider.isVerified) {
//                        Box(
//                            modifier = Modifier
//                                .align(Alignment.BottomEnd)
//                                .size(23.dp)
//                                .clip(CircleShape)
//                                .background(Color.White),
//                            contentAlignment = Alignment.Center
//                        ) {
//                            Icon(
//                                painter = painterResource(Res.drawable.right_icon),
//                                contentDescription = stringResource(Res.string.jobs_verified_provider),
//                                tint = primary,
//                                modifier = Modifier.size(23.dp)
//                            )
//                        }
//                    }
//                }

                Column {
                    Text(
                        text = provider.displayName(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = provider.mainCategoryLabel(),
                        fontSize = 11.sp,
                        color = secondaryText
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.width(70.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.star_icon),
                            contentDescription = stringResource(Res.string.jobs_rating),
                            tint = brown,
                            modifier = Modifier.size(16.dp)
                        )

                        Text(
                            text = pluralStringResource(Res.plurals.ui_rating_with_reviews, provider.reviewCount, provider.rating, provider.reviewCount),
                            fontSize = 10.sp,
                            color = secondaryText,
                            maxLines = 1,
//                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = pluralStringResource(Res.plurals.ui_invitation_experience, provider.experienceYears, provider.experienceYears),
                            fontSize = 10.sp,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (provider.isVerified) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(softSurface)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .align(Alignment.Top),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.verified_icon_2),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(11.dp)
                        )

                        Text(
                            text = stringResource(Res.string.jobs_verified),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(softSurface)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.jobs_you_are_inviting_this_provider_to_review_your_job_request),
                    modifier = Modifier.weight(1f),
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = secondaryText
                )

                Text(
                    text = stringResource(Res.string.jobs_view_profile),
                    modifier = Modifier.clickable(onClick = onViewProfile),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )
            }
        }
    }
}
