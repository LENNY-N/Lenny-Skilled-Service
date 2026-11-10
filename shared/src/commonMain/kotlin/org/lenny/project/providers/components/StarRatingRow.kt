package org.lenny.project.providers.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StarRatingRow(
    rating: Float,
    modifier: Modifier = Modifier,
    starSize: Int = 14
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(5) { index ->
            val filled = index < rating.toInt()
            Text(
                text = if (filled) "★" else "☆",
                fontSize = starSize.sp,
                color = if (filled) Color(0xFFF59E0B) else Color(0xFFD1D5DB)
            )
        }
    }
}
