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

@Composable
fun RatingStars(
    rating: Float,
    modifier: Modifier = Modifier,
    starSize: Dp = 15.dp
) {
    val safeRating = rating.coerceIn(0f, 5f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { index ->
            val starValue = safeRating - index

            val icon = when {
                starValue >= 0.75f -> Res.drawable.star_icon
                starValue >= 0.25f -> Res.drawable.half_empty_star
                else -> Res.drawable.empty_star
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
