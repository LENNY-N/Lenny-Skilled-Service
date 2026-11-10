package org.lenny.project.providers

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
                    text = "Filter Providers",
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
                    Text("Reset", color = primary, fontSize = 13.sp)
                }
            }

            HorizontalDivider(color = border)

            // Distance slider
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Max Distance",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${distance.toInt()} km",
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
                    Text("1 km", fontSize = 10.sp, color = secondaryText)
                    Spacer(Modifier.weight(1f))
                    Text("30 km", fontSize = 10.sp, color = secondaryText)
                }
            }

            // Min rating
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Minimum Rating",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = text
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0f, 3f, 3.5f, 4f, 4.5f).forEach { rating ->
                        val label = if (rating == 0f) "Any" else "★ ${rating}"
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
                        "Max Hourly Rate",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = text,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "ETB ${maxRate.toInt()}",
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
                    "Available Now Only",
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
                title = "Apply Filters",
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
