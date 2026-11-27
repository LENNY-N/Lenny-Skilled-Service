package org.lenny.project.providers

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_etb_value
import lenny.shared.generated.resources.providers_1_km
import lenny.shared.generated.resources.providers_30_km
import lenny.shared.generated.resources.providers_any
import lenny.shared.generated.resources.providers_apply_filters
import lenny.shared.generated.resources.providers_available_now_only
import lenny.shared.generated.resources.providers_filter_providers
import lenny.shared.generated.resources.providers_max_distance
import lenny.shared.generated.resources.providers_max_hourly_rate
import lenny.shared.generated.resources.providers_minimum_rating_2
import lenny.shared.generated.resources.providers_reset
import lenny.shared.generated.resources.providers_value_km
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.home.FilterState
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.theme.*
import org.lenny.project.utils.TextScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    filterState: FilterState,
    onApply: (FilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var distance by remember { mutableStateOf(filterState.maxDistanceKm) }
    var minRating by remember { mutableStateOf(filterState.minRating) }
    var availableOnly by remember { mutableStateOf(filterState.availableOnly) }
    var maxRate by remember { mutableStateOf(filterState.maxHourlyRate.toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        TextScale {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.providers_filter_providers),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        distance = 10f
                        minRating = 0f
                        availableOnly = false
                        maxRate = 2000f
                    }) {
                        Text(
                            stringResource(Res.string.providers_reset),
                            color = primary,
                            fontSize = 13.sp
                        )
                    }
                }

                HorizontalDivider(color = border)

                // Distance slider
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(Res.string.providers_max_distance),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = text,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            stringResource(Res.string.providers_value_km, distance.toInt()),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primary
                        )
                    }
                    Slider(
                        value = distance,
                        onValueChange = { distance = it },
                        valueRange = 1f..30f,
                        colors = SliderDefaults.colors(
                            thumbColor = primary,
                            activeTrackColor = primary,
                            inactiveTrackColor = border
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(Res.string.providers_1_km),
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            stringResource(Res.string.providers_30_km),
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }

                // Min rating
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(Res.string.providers_minimum_rating_2),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = text
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0f, 3f, 3.5f, 4f, 4.5f).forEach { rating ->
                            val label =
                                if (rating == 0f) stringResource(Res.string.providers_any) else "★ ${rating}"
                            val selected = minRating == rating
                            Text(
                                text = label,
                                modifier = Modifier
                                    .background(
                                        if (selected) primary else softSurface,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) Color.White else text
                            )
                        }
                    }
                }

                // Max hourly rate slider
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(Res.string.providers_max_hourly_rate),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = text,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            stringResource(Res.string.jobs_etb_value, maxRate.toInt()),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primary
                        )
                    }
                    Slider(
                        value = maxRate,
                        onValueChange = { maxRate = it },
                        valueRange = 100f..3000f,
                        colors = SliderDefaults.colors(
                            thumbColor = primary,
                            activeTrackColor = primary,
                            inactiveTrackColor = border
                        )
                    )
                }

                // Available only toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(Res.string.providers_available_now_only),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = text,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = availableOnly,
                        onCheckedChange = { availableOnly = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = primary,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = border
                        )
                    )
                }

                // Apply button
                JobPrimaryButton(
                    title = stringResource(Res.string.providers_apply_filters),
                    onClick = {
                        onApply(
                            FilterState(
                                maxDistanceKm = distance,
                                minRating = minRating,
                                availableOnly = availableOnly,
                                maxHourlyRate = maxRate.toInt()
                            )
                        )
                    }
                )
            }
        }
    }
}
