package org.lenny.project.providers.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import org.lenny.project.home.ProviderReview
import org.lenny.project.theme.*

@Composable
fun ReviewCard(
    review: ProviderReview,
    modifier: Modifier = Modifier,
    location: String? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(9.dp),
        color = softSurface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDCE6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = review.reviewerName
                            .split(" ")
                            .filter { name -> name.isNotBlank() }
                            .take(2)
                            .joinToString("") { name ->
                                name.take(1).uppercase()
                            },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = review.reviewerName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )

                    Text(
                        text = listOfNotNull(
                            location?.takeIf { it.isNotBlank() },
                            review.date
                        ).joinToString(" • "),
                        fontSize = 10.sp,
                        color = secondaryText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "★",
                        fontSize = 12.sp,
                        color = Color(0xFFF5B544)
                    )

                    Text(
                        text = review.rating.toString(),
                        fontSize = 11.sp,
                        color = text
                    )
                }
            }

            Text(
                text = "“${review.comment}”",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = text
            )
        }
    }
}
