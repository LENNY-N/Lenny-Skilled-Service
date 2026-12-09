package org.lenny.project.providers.components

import lenny.shared.generated.resources.ui_review_count
import lenny.shared.generated.resources.ui_experience_years
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_verified_provider
import lenny.shared.generated.resources.providers_experience
import lenny.shared.generated.resources.providers_verified
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_icon
import lenny.shared.generated.resources.star_icon
import lenny.shared.generated.resources.time_work_icon
import lenny.shared.generated.resources.verified_icon_2
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.Provider
import org.lenny.project.theme.primary
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
fun ProviderProfileCard(
    provider: Provider,
    modifier: Modifier = Modifier,
    profilePhoto: DrawableResource? = null,
    categoryId: String? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Profile information
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Profile image + verification badge
//                Box(
//                    modifier = Modifier.size(104.dp)
//                ) {
                    ProviderAvatar(
                        provider = provider,
                        modifier = Modifier.size(100.dp).clip(CircleShape).background(softSurface),
                        samplePhoto = profilePhoto,
                        showInitial = true
                    )

//                    if (provider.isVerified) {
//                        Box(
//                            modifier = Modifier
//                                .align(Alignment.BottomEnd)
//                                .size(22.dp)
//                                .clip(CircleShape)
//                                .background(Color.White),
//                            contentAlignment = Alignment.Center
//                        ) {
//                            Icon(
//                                painter = painterResource(Res.drawable.right_icon),
//                                contentDescription = stringResource(Res.string.jobs_verified_provider),
//                                tint = primary,
//                                modifier = Modifier.size(22.dp)
//                            )
//                        }
//                    }
//                }

                // Name, verification, trade
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = provider.displayName(),
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = text
                    )

                    if (provider.isVerified) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(softSurface)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.verified_icon_2),
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(12.dp)
                            )

                            Text(
                                text = stringResource(Res.string.providers_verified),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = primary
                            )
                        }
                    }

                    Text(
                        text = provider.mainCategoryLabel(categoryId),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                        maxLines = 2
                    )
                }
            }

            // Statistics section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(softSurface)
                    .padding(horizontal = 8.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProviderStat(
                    icon = Res.drawable.star_icon,
                    value = provider.rating.toString(),
                    label = pluralStringResource(Res.plurals.ui_review_count, provider.reviewCount, provider.reviewCount),
                    modifier = Modifier.weight(1f)
                )
                ProviderStat(
                    icon = Res.drawable.time_work_icon,
                    value = pluralStringResource(Res.plurals.ui_experience_years, provider.experienceYears, provider.experienceYears),
                    label = stringResource(Res.string.providers_experience),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
