package org.lenny.project.providers.components

import lenny.shared.generated.resources.ui_review_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text

@Composable
fun ProviderRatingSummary(
    rating: Float,
    reviewCount: Int,
    ratingCounts: Map<Int, Int>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(softSurface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = if (ratingCounts.isEmpty()) Modifier.fillMaxWidth() else Modifier.width(105.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = formatRatingScore(rating),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

           RatingStars(
                rating = rating,
                starSize = 15.dp
            )

            Text(
                text = pluralStringResource(Res.plurals.ui_review_count, reviewCount, reviewCount),
                fontSize = 10.sp,
                color = secondaryText
            )
        }
        if (ratingCounts.isNotEmpty()) RatingDistribution(
            ratingCounts = ratingCounts,
            modifier = Modifier.weight(0.4f)
        )
    }
}
