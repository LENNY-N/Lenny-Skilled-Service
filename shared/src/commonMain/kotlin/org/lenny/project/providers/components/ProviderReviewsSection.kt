package org.lenny.project.providers.components

import lenny.shared.generated.resources.ui_view_all_reviews
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_ratings_reviews
import lenny.shared.generated.resources.providers_reviews_can_only_be_submitted_by_verified_customers_who_completed_an_agreem
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.public_provider_all_reviews_title
import lenny.shared.generated.resources.public_provider_no_reviews
import lenny.shared.generated.resources.public_provider_review_details_unavailable
import lenny.shared.generated.resources.public_provider_reviews_retry
import lenny.shared.generated.resources.review_icon
import org.lenny.project.home.ProviderReview
import org.lenny.project.home.components.IconText
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
fun ProviderReviewsSection(
    rating: Float,
    reviewCount: Int,
    reviews: List<ProviderReview>,
    onViewAllReviews: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    ratingCounts: Map<Int, Int> = emptyMap(),
    reviewLocations: Map<String, String> = emptyMap(),
    isLoading: Boolean = false,
    failed: Boolean = false,
    onRetry: (() -> Unit)? = null,
    footerNote: String = stringResource(Res.string.providers_reviews_can_only_be_submitted_by_verified_customers_who_completed_an_agreem),
    currentAccountId: String? = null,
    onReportReview: ((ProviderReview) -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconText(
                icon = Res.drawable.review_icon,
                text = stringResource(Res.string.providers_ratings_reviews),
                textColor = text,
                tint = primary,
                fontSize = 16,
                fontWeight = FontWeight.SemiBold
            )

            ProviderRatingSummary(rating = rating, reviewCount = reviewCount, ratingCounts = ratingCounts)
            if (isLoading && reviews.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            } else if (reviewCount == 0 && reviews.isEmpty()) {
                Text(stringResource(Res.string.public_provider_no_reviews), color = secondaryText)
            } else if (reviews.isEmpty()) {
                Text(stringResource(Res.string.public_provider_review_details_unavailable), color = secondaryText)
                if (failed && onRetry != null) {
                    TextButton(onClick = onRetry) {
                        Text(stringResource(Res.string.public_provider_reviews_retry), color = primary)
                    }
                }
            }

            reviews.take(2).forEach { review ->
                val canReport = onReportReview != null &&
                    !review.reviewerAccountId.isNullOrBlank() &&
                    review.reviewerAccountId != currentAccountId
                ReviewCard(
                    review = review,
                    location = reviewLocations[review.id],
                    onReportClick = if (canReport) {
                        { onReportReview(review) }
                    } else {
                        null
                    }
                )
            }

            if (reviews.size > 2 && onViewAllReviews != null) {
                TextButton(
                    onClick = onViewAllReviews,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pluralStringResource(Res.plurals.ui_view_all_reviews, reviewCount, reviewCount),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
            }

            if (footerNote.isNotBlank()) {
                Text(
                    text = footerNote,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    color = secondaryText
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllReviewsSheet(
    reviews: List<ProviderReview>,
    onDismiss: () -> Unit,
    currentAccountId: String? = null,
    onReportReview: ((ProviderReview) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(Res.string.public_provider_all_reviews_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reviews, key = { it.id }) { review ->
                    val canReport = onReportReview != null &&
                        !review.reviewerAccountId.isNullOrBlank() &&
                        review.reviewerAccountId != currentAccountId
                    ReviewCard(
                        review = review,
                        onReportClick = if (canReport) {
                            { onReportReview(review) }
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }
}
