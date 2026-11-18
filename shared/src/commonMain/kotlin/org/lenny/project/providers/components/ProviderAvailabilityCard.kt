package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_no_upcoming_availability_published
import lenny.shared.generated.resources.providers_upcoming_availability
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.lenny.project.theme.secondaryText

@Composable
fun ProviderAvailabilityCard(
    slots: List<ProviderAvailabilitySlot>,
    modifier: Modifier = Modifier,
    headerIcon: DrawableResource,
    clockIcon: DrawableResource
) {
ProviderDetailCard(
        title = stringResource(Res.string.providers_upcoming_availability),
        icon = headerIcon,
        modifier = modifier
    ) {
        if (slots.isEmpty()) {
            Text(
                text = stringResource(Res.string.providers_no_upcoming_availability_published),
                fontSize = 12.sp,
                color = secondaryText
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                slots.forEach { slot ->
                    ProviderAvailabilityRow(
                        slot = slot,
                        icon = clockIcon
                    )
                }
            }
        }
    }
}
