package org.lenny.project.providers.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.*

@Composable
fun ProviderPricingCard(
    startingRate: Int,
    description: String = "Base diagnostic inspection and initial labor rate.",
    modifier: Modifier = Modifier,
    headerIcon: DrawableResource,
    rateIcon: DrawableResource,
    infoIcon: DrawableResource
) {ProviderDetailCard(
        title = "General Pricing",
        icon = headerIcon,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(softSurface)
                .padding(13.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ESTIMATED STARTING RATE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondaryText
                )

                Text(
                    text = "ETB $startingRate",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = text
                )

                Text(
                    text = description,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = secondaryText
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(rateIcon),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = primary
                )
            }
        }
ProviderInfoNotice(
            message = "Final service price is agreed directly with the provider based on the specific job requirements. This is not a guaranteed fixed total.",
            icon = infoIcon
        )
    }
}
