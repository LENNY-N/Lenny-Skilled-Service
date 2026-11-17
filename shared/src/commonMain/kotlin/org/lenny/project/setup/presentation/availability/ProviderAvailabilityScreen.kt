package org.lenny.project.setup.presentation.availability

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.setup.components.*
import org.lenny.project.setup.domain.model.ProviderWeekday
import org.lenny.project.setup.presentation.providerprofile.components.*
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel

@Composable
fun ProviderAvailabilityScreen(viewModel: ProviderSetupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent

    val availability = state.availability
    val editable = !state.isBusy && !availability.isLoading && !availability.loadFailed
    ProfilePage(
        title = stringResource(Res.string.provider_setup_title),
        subtitle = stringResource(Res.string.provider_setup_availability),
        onBack = { onEvent(ProviderSetupUiEvent.BackClicked(ProviderSetupStep.AVAILABILITY)) },
        buttonText = stringResource(if (availability.isSaving) Res.string.provider_setup_saving else Res.string.provider_setup_continue),
        onContinue = { onEvent(ProviderSetupUiEvent.AvailabilityContinueClicked) },
        continueEnabled = editable && !state.initializationFailed
    ) {
        ProviderSetupStatus(state, availability.error, onEvent)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.provider_setup_available),
                modifier = Modifier.weight(1f)
            )
            Switch(
                availability.available,
                { onEvent(ProviderSetupUiEvent.AvailableChanged(it)) },
                enabled = editable
            )
        }
        Hint(stringResource(Res.string.provider_setup_availability_hint))
        Section(stringResource(Res.string.provider_setup_schedule))
        Hint(stringResource(Res.string.provider_setup_schedule_hint))
        availability.days.forEach { day ->
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(
                        when (day.day) {
                            ProviderWeekday.MONDAY -> Res.string.provider_setup_monday
                            ProviderWeekday.TUESDAY -> Res.string.provider_setup_tuesday
                            ProviderWeekday.WEDNESDAY -> Res.string.provider_setup_wednesday
                            ProviderWeekday.THURSDAY -> Res.string.provider_setup_thursday
                            ProviderWeekday.FRIDAY -> Res.string.provider_setup_friday
                            ProviderWeekday.SATURDAY -> Res.string.provider_setup_saturday
                            ProviderWeekday.SUNDAY -> Res.string.provider_setup_sunday
                        }
                    ), modifier = Modifier.weight(1f)
                )
                Switch(
                    day.enabled,
                    { onEvent(ProviderSetupUiEvent.DayChanged(day.day, it)) },
                    enabled = editable
                )
            }
            if (day.enabled) {
                day.ranges.forEachIndexed { index, range ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            range.start,
                            {
                                onEvent(
                                    ProviderSetupUiEvent.TimeChanged(
                                        day.day,
                                        index,
                                        it,
                                        range.end
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text(stringResource(Res.string.provider_setup_start)) },
                            singleLine = true,
                            enabled = editable
                        )
                        OutlinedTextField(
                            range.end,
                            {
                                onEvent(
                                    ProviderSetupUiEvent.TimeChanged(
                                        day.day,
                                        index,
                                        range.start,
                                        it
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text(stringResource(Res.string.provider_setup_end)) },
                            singleLine = true,
                            enabled = editable
                        )
                    }
                    TextButton(onClick = {
                        onEvent(
                            ProviderSetupUiEvent.RemoveTimeRange(
                                day.day,
                                index
                            )
                        )
                    }, enabled = editable) {
                        Text(stringResource(Res.string.provider_setup_remove))
                    }
                }
                TextButton(
                    onClick = { onEvent(ProviderSetupUiEvent.AddTimeRange(day.day)) },
                    enabled = editable
                ) {
                    Text(stringResource(Res.string.provider_setup_add_range))
                }
            }
        }
    }
}
