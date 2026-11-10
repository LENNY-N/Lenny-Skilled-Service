package org.lenny.project.providers.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text

@Composable
fun RatingDistribution(
    ratingCounts: Map<Int, Int>,
    modifier: Modifier = Modifier
) {
    val totalReviews = ratingCounts.values.sum()
    val safeTotal = totalReviews.coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        (5 downTo 1).forEach { stars ->
            val count = ratingCounts[stars] ?: 0
            val progress = count.toFloat() / safeTotal

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stars.toString(),
                    modifier = Modifier.width(12.dp),
                    fontSize = 11.sp,
                    color = text
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(border)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(CircleShape)
                            .background(primary)
                    )
                }

                Text(
                    text = count.toString(),
                    modifier = Modifier.width(24.dp),
                    fontSize = 11.sp,
                    color = secondaryText,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}
