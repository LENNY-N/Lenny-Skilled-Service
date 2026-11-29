package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_booked
import lenny.shared.generated.resources.providers_open
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.*

@Composable
fun ProviderAvailabilityRow(
    slot: org.lenny.project.providers.components.ProviderAvailabilitySlot,
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    titleFontSize: TextUnit = 15.sp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(softSurface)
            .padding(horizontal = 11.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(37.dp)
                .clip(CircleShape)
                .background(tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(17.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "${slot.date} · ${slot.time}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = text,
                maxLines = 1,
              overflow =   TextOverflow.Ellipsis
            )

            if (slot.description.isNotBlank()) Text(
                text = slot.description,
                fontSize = 12.sp,
                color = secondaryText
            )
        }

        val isOpen = slot.isOpen
        if (isOpen != null) Surface(
            shape = RoundedCornerShape(5.dp),
            color = surface
        ) {
            Text(
                text = if (isOpen) stringResource(Res.string.providers_open) else stringResource(Res.string.providers_booked),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                color = if (isOpen) primary else secondaryText,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
