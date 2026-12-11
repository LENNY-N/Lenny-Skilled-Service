package org.lenny.project.profile.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_completed_bookings
import lenny.shared.generated.resources.edit_profile_load_more_reviews
import lenny.shared.generated.resources.edit_profile_missing_value
import lenny.shared.generated.resources.edit_profile_ratings_reviews_subtitle
import lenny.shared.generated.resources.edit_profile_received_reviews
import lenny.shared.generated.resources.edit_profile_reputation_unavailable
import lenny.shared.generated.resources.providers_ratings_reviews
import lenny.shared.generated.resources.public_provider_no_reviews
import lenny.shared.generated.resources.public_provider_reviews_retry
import lenny.shared.generated.resources.review_icon
import lenny.shared.generated.resources.work_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.profile.components.ProfileSubScreenScaffold
import org.lenny.project.providers.components.ProviderRatingSummary
import org.lenny.project.providers.components.ReviewCard
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
internal fun ProviderRatingsReviewsSubScreen(
    reputation: ProviderReputationUiState,
    onRetry: () -> Unit,
    onLoadMoreReviews: () -> Unit,
    onBack: () -> Unit,
    completedLabel: String? = null,
    subtitle: String? = null
) {
    ProfileSubScreenScaffold(
        title = stringResource(Res.string.providers_ratings_reviews),
        subtitle = subtitle ?: stringResource(Res.string.edit_profile_ratings_reviews_subtitle),
        onBack = onBack
    ) {
        // Completed bookings & received reviews overview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReputationStatTile(
                    icon = Res.drawable.work_icon,
                    value = reputation.completedBookings?.toString()
                        ?: stringResource(Res.string.edit_profile_missing_value),
                    label = completedLabel ?: stringResource(Res.string.edit_profile_completed_bookings),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .width(1.dp)
                        .height(36.dp)
                        .background(border)
                )
                ReputationStatTile(
                    icon = Res.drawable.review_icon,
                    value = reputation.reviewCount.toString(),
                    label = stringResource(Res.string.edit_profile_received_reviews),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Accumulated rating & star distribution
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProviderRatingSummary(
                    rating = reputation.averageRating ?: 0f,
                    reviewCount = reputation.reviewCount,
                    ratingCounts = reputation.ratingCounts
                )

                Text(
                    text = stringResource(Res.string.edit_profile_received_reviews),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                when {
                    reputation.isLoading && reputation.reviews.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    reputation.failed && reputation.reviews.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(softSurface)
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.edit_profile_reputation_unavailable),
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                            TextButton(onClick = onRetry) {
                                Text(
                                    text = stringResource(Res.string.public_provider_reviews_retry),
                                    color = primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    reputation.reviews.isEmpty() -> {
                        Text(
                            text = stringResource(Res.string.public_provider_no_reviews),
                            fontSize = 12.sp,
                            color = secondaryText,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }

                    else -> {
                        reputation.reviews.forEach { review ->
                            ReviewCard(review = review)
                        }
                        if (reputation.hasMoreReviews) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (reputation.isLoadingMoreReviews) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(vertical = 8.dp)
                                            .size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    TextButton(onClick = onLoadMoreReviews) {
                                        Text(
                                            text = stringResource(Res.string.edit_profile_load_more_reviews),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReputationStatTile(
    icon: org.jetbrains.compose.resources.DrawableResource,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = text
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = secondaryText
        )
    }
}
