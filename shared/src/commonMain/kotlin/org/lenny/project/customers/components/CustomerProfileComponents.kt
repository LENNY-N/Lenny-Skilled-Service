package org.lenny.project.customers.components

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
import coil3.compose.SubcomposeAsyncImage
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.customers.domain.CustomerProfile
import org.lenny.project.customers.presentation.CustomerProfileUiState
import org.lenny.project.theme.*
import kotlin.math.round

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
    Surface(modifier = modifier.size(size), color = tealTint, shape = CircleShape) {
        Box(Modifier.clip(CircleShape), contentAlignment = Alignment.Center) {
            when {
                state.photoLoading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                state.photo != null -> SubcomposeAsyncImage(
                    model = state.photo, contentDescription = name, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } },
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
