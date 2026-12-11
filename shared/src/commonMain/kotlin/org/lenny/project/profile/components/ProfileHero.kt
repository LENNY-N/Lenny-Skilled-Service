package org.lenny.project.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_icon
import lenny.shared.generated.resources.edit_profile_identity_verified
import lenny.shared.generated.resources.edit_profile_jobs_done
import lenny.shared.generated.resources.edit_profile_missing_value
import lenny.shared.generated.resources.edit_profile_profile_picture_tap_to_change
import lenny.shared.generated.resources.edit_profile_rating_symbol
import lenny.shared.generated.resources.edit_profile_reviews
import lenny.shared.generated.resources.edit_profile_your_profile
import lenny.shared.generated.resources.verified_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.border as profileBorder
import org.lenny.project.theme.primary as profilePrimary
import org.lenny.project.theme.softSurface as profileSoftSurface
import org.lenny.project.theme.softTextGray as profileSoftText
import org.lenny.project.theme.starYellow as profileStar
import org.lenny.project.theme.surface as profileSurface
import org.lenny.project.theme.tealTint as profileTealTint
import org.lenny.project.theme.text as profileText
import org.lenny.project.utils.components.ShimmerCircle

@Composable
internal fun ProfileHero(
    name: String,
    avatar: Painter?,
    onChangePhoto: () -> Unit,
    completedJobs: String?,
    rating: String?,
    isAvatarLoading: Boolean = false,
    roleLabel: String? = null,
    isIdentityVerified: Boolean = false,
    completedJobsLabel: String? = null,
    reviewsLabel: String? = null,
    onReviewsClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        color = profileSurface, border = BorderStroke(1.dp, profileBorder)
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(130.dp), contentAlignment = Alignment.BottomEnd) {
                Box(
                    Modifier.fillMaxSize().clip(CircleShape).background(profileTealTint)
                        .clickable(onClick = onChangePhoto),
                    contentAlignment = Alignment.Center
                ) {
                    if (isAvatarLoading) {
                        ShimmerCircle(130.dp)
                    } else if (avatar != null) {
                        Image(
                            painter = avatar,
                            contentDescription = stringResource(Res.string.edit_profile_profile_picture_tap_to_change),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            name.trim().split(Regex("\\s+")).filter(String::isNotBlank).take(2)
                            .joinToString("") { it.first().uppercase() }.ifEmpty { "?" },
                            fontWeight = FontWeight.Bold, color = profilePrimary, fontSize = 42.sp
                        )
                    }
                }
                Box(
                    Modifier.size(28.dp).background(profilePrimary, CircleShape)
                        .border(2.dp, profileSurface, CircleShape)
                        .clickable(onClick = onChangePhoto),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.edit_icon),
                        contentDescription = "profile edit",
                        tint = profileSurface,
                        modifier = Modifier.size(12.dp)
                    )
//                    Text(stringResource(Res.string.edit_profile_edit_photo_symbol), color = profileSurface, fontSize = 10.sp)

                }
            }
            Text(
                roleLabel ?: name.ifBlank { stringResource(Res.string.edit_profile_your_profile) },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = profileText
            )
            if (isIdentityVerified) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.verified_icon),
                        contentDescription = null,
                        tint = profilePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(Res.string.edit_profile_identity_verified),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = profilePrimary
                    )
                }
            }
            if (completedJobs != null || rating != null) {
                Row(
                    Modifier.fillMaxWidth().background(profileSoftSurface, RoundedCornerShape(7.dp))
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            completedJobs ?: stringResource(Res.string.edit_profile_missing_value),
                            color = profileText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            completedJobsLabel ?: stringResource(Res.string.edit_profile_jobs_done),
                            color = profileSoftText,
                            fontSize = 9.sp
                        )
                    }
                    Box(Modifier.width(1.dp).height(27.dp).background(profileBorder))
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .then(
                                if (onReviewsClick != null) Modifier.clickable(onClick = onReviewsClick)
                                else Modifier
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                rating ?: stringResource(Res.string.edit_profile_missing_value),
                                color = profileText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            if (rating != null) Text(
                                stringResource(Res.string.edit_profile_rating_symbol),
                                color = profileStar,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            reviewsLabel ?: stringResource(Res.string.edit_profile_reviews),
                            color = profileSoftText,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}
