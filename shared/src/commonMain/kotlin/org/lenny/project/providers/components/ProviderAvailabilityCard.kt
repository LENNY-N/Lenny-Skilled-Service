package org.lenny.project.providers.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_no_upcoming_availability_published
import lenny.shared.generated.resources.providers_upcoming_availability
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.public_provider_show_all_hours
import lenny.shared.generated.resources.public_provider_show_less_hours
import androidx.compose.material3.TextButton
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
    clockIcon: DrawableResource,
    expanded: Boolean = true,
    onToggle: (() -> Unit)? = null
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
                val visibleSlots = if (onToggle != null && !expanded) slots.take(2) else slots
                visibleSlots.forEach { slot ->
                    ProviderAvailabilityRow(
                        slot = slot,
                        icon = clockIcon
                    )
                }
                if (onToggle != null && slots.size > 2) {
                    TextButton(onClick = onToggle) {
                        Text(stringResource(if (expanded) Res.string.public_provider_show_less_hours
                        else Res.string.public_provider_show_all_hours))
                    }
                }
            }
        }
    }
}
