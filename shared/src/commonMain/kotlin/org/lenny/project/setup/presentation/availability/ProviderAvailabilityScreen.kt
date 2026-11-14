package org.lenny.project.setup.presentation.availability

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.time_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.setup.components.Hint
import org.lenny.project.setup.components.Section
import org.lenny.project.setup.components.cardShape
import org.lenny.project.setup.components.dayNames
import org.lenny.project.setup.components.TimePicker
import org.lenny.project.theme.darkerSurface


@Composable
fun ProviderAvailabilityScreen(
    availableForJobs: Boolean, onAvailableForJobsChange: (Boolean) -> Unit,
    days: List<DayAvailability>, onDaysChange: (List<DayAvailability>) -> Unit,
    onBack: () -> Unit, onContinue: () -> Unit
) {
    ProfilePage(
        "Provider Profile Setup",
        "Set your availability",
        onBack,
        "Save & Continue",
        onContinue
    ) {
        Hint("Choose the days and times you're generally available to provide services at your home location.")
        Row(
            Modifier.fillMaxWidth().background(surface, cardShape)
                .padding(12.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Section("Available for Jobs")
                Hint("When enabled, your profile may appear in relevant customer searches.")
            }
            Switch(
                availableForJobs,
                onAvailableForJobsChange,
                colors = SwitchDefaults.colors(checkedTrackColor = primary)
            )
        }
        Section(
            "Weekly Schedule",
            "Set your regular working hours for each specific day."
        )
        dayNames.forEachIndexed { index, dayName ->
            val day = days[index]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = surface,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            dayName,
                            fontWeight = FontWeight.SemiBold,
                            color = text,
                            modifier = Modifier.weight(1f)
                        )
                        if (!day.enabled) {
                            Text(
                                "Unavailable",
                                fontSize = 11.sp,
                                color = secondaryText
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Switch(
                            day.enabled,
                            { enabled ->
                                onDaysChange(
                                    days.toMutableList().also {
                                        it[index] = day.copy(enabled = enabled)
                                    })
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = primary),
                            modifier = Modifier.height(30.dp)
                        )
                    }
                    if (day.enabled) {
                        day.ranges.forEachIndexed { rangeIndex, range ->
                            Row(verticalAlignment = Alignment.CenterVertically) {

                                Row(
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                        .background(darkerSurface, cardShape)
                                        .padding(start = 10.dp, end = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.time_icon),
                                        "time_icon",
                                        tint = secondaryText
                                    )
                                    TimePicker(range.start) { value ->
                                        onDaysChange(days.toMutableList().also { list ->
                                            list[index] = day.copy(
                                                ranges = day.ranges.toMutableList()
                                                    .also {
                                                        it[rangeIndex] =
                                                            range.copy(start = value)
                                                    })
                                        })
                                    }
                                    Spacer(modifier = Modifier.width(20.dp))
                                    Text("to", fontSize = 11.sp, color = secondaryText)
                                    Spacer(modifier = Modifier.width(20.dp))
                                    TimePicker(range.end) { value ->
                                        onDaysChange(days.toMutableList().also { list ->
                                            list[index] = day.copy(
                                                ranges = day.ranges.toMutableList()
                                                    .also {
                                                        it[rangeIndex] =
                                                            range.copy(end = value)
                                                    })
                                        })
                                    }
                                }

                                if (day.ranges.size > 1) {
                                    TextButton(onClick = {
                                        onDaysChange(
                                            days.toMutableList().also {
                                                it[index] =
                                                    day.copy(ranges = day.ranges.filterIndexed { i, _ -> i != rangeIndex })
                                            })
                                    }) { Text("×", color = secondaryText) }
                                }
                            }
                        }
                        TextButton(onClick = {
                            onDaysChange(
                                days.toMutableList().also {
                                    it[index] = day.copy(
                                        ranges = day.ranges + TimeRange(
                                            "01:00 PM",
                                            "05:00 PM"
                                        )
                                    )
                                })
                        }) {
                            Text(
                                "+ Add Time Range",
                                fontSize = 11.sp,
                                color = primary
                            )
                        }
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(tealTint, cardShape)
                .padding(12.dp)
        ) {
            Hint("ⓘ Customers see your general availability when requesting appointments. Confirm exact visit times with each customer.")
        }
    }
}
