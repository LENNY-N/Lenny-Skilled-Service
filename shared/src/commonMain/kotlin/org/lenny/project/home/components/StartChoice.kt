package org.lenny.project.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import org.jetbrains.compose.resources.DrawableResource
import org.lenny.project.theme.*

@Composable
fun StartChoice(
    icon: DrawableResource,
    title: String,
    label: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tealTint),
            contentAlignment = Alignment.Center
        ) {
            JobIcon(icon, size = 50,
                color = Color.Unspecified)
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                title,
                fontSize = 14.sp,
                color = text,
                fontWeight = FontWeight.SemiBold
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    label,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }

            Text(
                description,
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 16.sp
            )
        }

        Text(
            "›",
            fontSize = 22.sp,
            color = secondaryText
        )
    }
}
