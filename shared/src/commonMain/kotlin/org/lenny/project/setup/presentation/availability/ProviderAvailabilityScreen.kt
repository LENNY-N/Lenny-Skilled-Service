package org.lenny.project.setup.presentation.availability

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.components.ProfilePage
import org.lenny.project.setup.components.TimePicker
import org.lenny.project.setup.domain.model.ProviderWeekday
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.components.ProviderDaySchedule
import org.lenny.project.setup.presentation.providerprofile.components.ProviderSetupStatus
import org.lenny.project.setup.presentation.providerprofile.components.ProviderSetupUiEvent
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

@Composable
fun ProviderAvailabilityScreen(
    viewModel: ProviderSetupViewModel = koinViewModel(),
    innerPaddingValues: PaddingValues = PaddingValues(1.dp)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val availability = state.availability
    val editable = !state.isBusy && !state.initializationFailed &&
        !availability.isLoading && !availability.loadFailed

    ProfilePage(
        title = stringResource(Res.string.provider_setup_title),
        subtitle = stringResource(Res.string.provider_setup_availability),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.AVAILABILITY)) },
        buttonText = stringResource(
            if (availability.isSaving) Res.string.provider_setup_saving else Res.string.provider_setup_continue
        ),
        onContinue = { onEvent(ProviderSetupUiEvent.AvailabilityContinueClicked) },
        continueEnabled = editable,
        innerPadding = innerPaddingValues
    ) {
        ProviderSetupStatus(state, availability.error, onEvent)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScheduleHint(stringResource(Res.string.provider_setup_availability_intro))
            AvailabilityCard {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val title = stringResource(Res.string.provider_setup_available)
                    Column(
                        Modifier.weight(1f).padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ScheduleTitle(title)
                        ScheduleHint(stringResource(Res.string.provider_setup_availability_hint))
                    }
                    ScheduleSwitch(title, availability.available, editable) {
                        onEvent(ProviderSetupUiEvent.AvailableChanged(it))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ScheduleTitle(stringResource(Res.string.provider_setup_schedule))
                ScheduleHint(stringResource(Res.string.provider_setup_schedule_hint))
            }
            availability.days.forEach { day ->
                ScheduleDayCard(day, editable, onEvent)
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = tealTint,
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painterResource(Res.drawable.info_icon),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(16.dp)
                )
                ScheduleHint(stringResource(Res.string.provider_setup_availability_notice))
            }
        }
    }
}

@Composable
private fun ScheduleDayCard(
    day: ProviderDaySchedule,
    editable: Boolean,
    onEvent: (ProviderSetupUiEvent) -> Unit
) {
    val dayName = stringResource(
        when (day.day) {
            ProviderWeekday.MONDAY -> Res.string.provider_setup_monday
            ProviderWeekday.TUESDAY -> Res.string.provider_setup_tuesday
            ProviderWeekday.WEDNESDAY -> Res.string.provider_setup_wednesday
            ProviderWeekday.THURSDAY -> Res.string.provider_setup_thursday
            ProviderWeekday.FRIDAY -> Res.string.provider_setup_friday
            ProviderWeekday.SATURDAY -> Res.string.provider_setup_saturday
            ProviderWeekday.SUNDAY -> Res.string.provider_setup_sunday
        }
    )
    AvailabilityCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                dayName,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
            if (!day.enabled) {
                Surface(color = softSurface, shape = RoundedCornerShape(20.dp)) {
                    Text(
                        stringResource(Res.string.provider_setup_unavailable),
                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText
                    )
                }
            }
            ScheduleSwitch(dayName, day.enabled, editable) {
                onEvent(ProviderSetupUiEvent.DayChanged(day.day, it))
            }
        }
        if (day.enabled) {
            day.ranges.forEachIndexed { index, range ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimePicker(
                        value = range.start,
                        label = stringResource(Res.string.provider_setup_start),
                        onChange = { onEvent(ProviderSetupUiEvent.TimeChanged(day.day, index, it, range.end)) },
                        modifier = Modifier.weight(1f),
                        enabled = editable
                    )
                    Text(
                        stringResource(Res.string.provider_setup_time_separator),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )
                    TimePicker(
                        value = range.end,
                        label = stringResource(Res.string.provider_setup_end),
                        onChange = { onEvent(ProviderSetupUiEvent.TimeChanged(day.day, index, range.start, it)) },
                        modifier = Modifier.weight(1f),
                        enabled = editable
                    )
                    IconButton(
                        onClick = { onEvent(ProviderSetupUiEvent.RemoveTimeRange(day.day, index)) },
                        enabled = editable
                    ) {
                        Icon(
                            painterResource(Res.drawable.delete_icon),
                            contentDescription = stringResource(Res.string.provider_setup_remove),
                            tint = if (editable) secondaryText else secondaryText.copy(alpha = 0.38f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            TextButton(
                onClick = { onEvent(ProviderSetupUiEvent.AddTimeRange(day.day)) },
                enabled = editable,
                contentPadding = PaddingValues(horizontal = 2.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = primary)
            ) {
                Icon(painterResource(Res.drawable.add_icon), null, Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(Res.string.provider_setup_add_range))
            }
        }
    }
}

@Composable
private fun AvailabilityCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content
        )
    }
}

@Composable
private fun ScheduleSwitch(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        modifier = Modifier.semantics { contentDescription = label },
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = surface,
            checkedTrackColor = primary,
            uncheckedThumbColor = surface,
            uncheckedTrackColor = border,
            uncheckedBorderColor = border
        )
    )
}

@Composable
private fun ScheduleTitle(value: String) {
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = text)
}

@Composable
private fun ScheduleHint(value: String) {
    Text(value, style = MaterialTheme.typography.bodySmall, color = secondaryText)
}
