package org.lenny.project.providers.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.empty_star
import lenny.shared.generated.resources.half_empty_star
import lenny.shared.generated.resources.star_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.starYellow

import kotlin.math.roundToInt

internal enum class RatingStarState {
    FULL,
    HALF,
    EMPTY
}

internal fun resolveRatingStarStates(rating: Float): List<RatingStarState> {
    val safeRating = if (rating.isFinite()) rating.coerceIn(0f, 5f) else 0f
    return List(5) { index ->
        val starValue = safeRating - index
        when {
            starValue >= 1f -> RatingStarState.FULL
            starValue >= 0.25f -> RatingStarState.HALF
            else -> RatingStarState.EMPTY
        }
    }
}

internal fun formatRatingScore(rating: Float): String {
    val safeRating = if (rating.isFinite()) rating.coerceIn(0f, 5f) else 0f
    val tenths = (safeRating * 10f).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}

@Composable
fun RatingStars(
    rating: Float,
    modifier: Modifier = Modifier,
    starSize: Dp = 15.dp
) {
    val starStates = resolveRatingStarStates(rating)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        starStates.forEach { state ->
            val icon = when (state) {
                RatingStarState.FULL -> Res.drawable.star_icon
                RatingStarState.HALF -> Res.drawable.half_empty_star
                RatingStarState.EMPTY -> Res.drawable.empty_star
            }

            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = starYellow,
                modifier = Modifier.size(starSize)
            )
        }
    }
}
