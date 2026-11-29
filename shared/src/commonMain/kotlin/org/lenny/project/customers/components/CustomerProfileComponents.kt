package org.lenny.project.customers.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.customers.domain.CustomerProfile
import org.lenny.project.customers.presentation.CustomerProfileUiState
import org.lenny.project.providers.components.ProviderStat
import org.lenny.project.theme.*
import org.lenny.project.utils.components.shimmer
import kotlin.math.round

@Composable
internal fun CustomerProfileCard(
    state: CustomerProfileUiState,
    profile: CustomerProfile,
    displayName: String,
    areaText: String,
    onRetryPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reviewCount = profile.reviewCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val ratingText = profile.averageRating
        ?.takeIf { reviewCount > 0 }
        ?.let { (round(it * 10) / 10).toString() }
        ?: "—"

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                CustomerAvatar(state, displayName, 100.dp)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayName,
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = text
                    )

                    Text(
                        text = stringResource(Res.string.jobs_customer),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                        maxLines = 1
                    )

                    if (areaText.isNotBlank()) {
                        Text(
                            text = areaText,
                            fontSize = 12.sp,
                            color = secondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (state.photoFailed) {
                TextButton(
                    onClick = onRetryPhoto,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(stringResource(Res.string.customer_photo_retry))
                }
            }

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
                    value = ratingText,
                    label = pluralStringResource(Res.plurals.ui_review_count, reviewCount, reviewCount),
                    modifier = Modifier.weight(1f)
                )
                ProviderStat(
                    icon = Res.drawable.location_icon,
                    value = areaText.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
                    label = stringResource(Res.string.customer_profile_location_stat),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun CustomerSummaryContent(
    state: CustomerProfileUiState,
    fallbackName: String,
    fallbackArea: String,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    val name = profile?.fullName?.takeIf { it.isNotBlank() }
        ?: fallbackName.ifBlank { stringResource(Res.string.jobs_customer) }
    val area = profile?.generalArea?.takeIf { it.isNotBlank() } ?: fallbackArea
    Surface(onClick = onOpen, modifier = modifier.fillMaxWidth(), color = surface, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CustomerAvatar(state, name, 46.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(name, color = text, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(area.ifBlank { stringResource(Res.string.jobs_list_not_specified) }, color = secondaryText,
                        style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                when {
                    state.isLoading -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    profile != null -> CustomerRating(profile, Modifier.widthIn(max = 110.dp))
                }
            }
            if (state.failed) TextButton(onClick = onRetry) {
                Text(stringResource(Res.string.customer_profile_retry))
            }
        }
    }
}

@Composable
internal fun CustomerAvatar(state: CustomerProfileUiState, name: String, size: Dp, modifier: Modifier = Modifier) {
    val imageModel: Any? = state.photo ?: state.profile?.profilePhotoUrl?.takeIf { it.isNotBlank() }
    Surface(modifier = modifier.size(size), color = tealTint, shape = CircleShape) {
        Box(Modifier.clip(CircleShape), contentAlignment = Alignment.Center) {
            when {
                state.photoLoading -> Box(Modifier.fillMaxSize().shimmer())
                imageModel != null -> SubcomposeAsyncImage(
                    model = imageModel, contentDescription = name, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { Box(Modifier.fillMaxSize().shimmer()) },
                    error = { CustomerAvatarFallback() }
                )
                else -> CustomerAvatarFallback()
            }
        }
    }
}

@Composable
private fun CustomerAvatarFallback() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(painterResource(Res.drawable.person_icon), null, Modifier.size(26.dp), tint = primary)
    }
}

@Composable
internal fun CustomerRating(profile: CustomerProfile, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = softSurface, shape = RoundedCornerShape(8.dp)) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (profile.averageRating != null && profile.reviewCount > 0) {
                Icon(painterResource(Res.drawable.star_icon), stringResource(Res.string.customer_rating_label),
                    Modifier.size(15.dp), tint = starYellow)
                Text(stringResource(Res.string.customer_rating_value,
                    (round(profile.averageRating * 10) / 10).toString(), profile.reviewCount),
                    color = text, style = MaterialTheme.typography.labelSmall)
            } else Text(stringResource(if (profile.reviewCount == 0L) Res.string.customer_no_reviews else Res.string.customer_rating_unavailable),
                color = secondaryText, style = MaterialTheme.typography.labelSmall)
        }
    }
}
