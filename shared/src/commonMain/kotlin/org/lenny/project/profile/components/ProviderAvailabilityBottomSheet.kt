package org.lenny.project.profile.components
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Compose Multiplatform resources
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.profile.presentation.ProfileAccountController
import org.lenny.project.profile.presentation.ProfileAccountUiEvent
import org.lenny.project.profile.presentation.ProfileAccountUiState
import org.lenny.project.profile.presentation.ProfileSectionStatus
import org.lenny.project.profile.presentation.resource
import org.lenny.project.setup.domain.model.ProviderTimeRange

// Your domain models
import org.lenny.project.setup.domain.model.ProviderWeekday
import org.lenny.project.setup.domain.model.ProviderWeeklyAvailability

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileAvailabilityBottomSheet(
    state: ProfileAccountUiState,
    controller: ProfileAccountController,
    onClose: () -> Unit
) {
    val section = state.availability
    val value = section.draft

    val editable = !section.isSaving

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    fun change(updated: ProviderWeeklyAvailability) {
        controller.onEvent(
            ProfileAccountUiEvent.AvailabilityChanged(updated)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .imePadding()
        ) {

            // Header
            Text(
                text = stringResource(Res.string.profile_schedule),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(
                    horizontal = 24.dp,
                    vertical = 12.dp
                )
            )

            HorizontalDivider()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileSectionStatus(section) {
                    controller.onEvent(ProfileAccountUiEvent.Retry)
                }

                if (value != null) {

                    // Global availability
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                Res.string.profile_available
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        Switch(
                            checked = value.available,
                            onCheckedChange = {
                                change(value.copy(available = it))
                            },
                            enabled = editable
                        )
                    }

                    HorizontalDivider()

                    // Weekly availability
                    ProviderWeekday.entries.forEach { day ->

                        val dayRanges = value.ranges
                            .withIndex()
                            .filter { it.value.dayOfWeek == day }

                        val dayEnabled = dayRanges.isNotEmpty()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(day.resource()),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )

                            Switch(
                                checked = dayEnabled,
                                onCheckedChange = { enabled ->
                                    val updatedRanges =
                                        if (enabled) {
                                            value.ranges + ProviderTimeRange(
                                                dayOfWeek = day,
                                                startTime = "09:00",
                                                endTime = "17:00"
                                            )
                                        } else {
                                            value.ranges.filterNot {
                                                it.dayOfWeek == day
                                            }
                                        }

                                    change(
                                        value.copy(ranges = updatedRanges)
                                    )
                                },
                                enabled = editable &&
                                        (dayEnabled || value.ranges.size < 100)
                            )
                        }

                        if (dayEnabled) {

                            dayRanges.forEach { indexed ->
                                val index = indexed.index
                                val range = indexed.value

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {

                                    OutlinedTextField(
                                        value = range.startTime,
                                        onValueChange = { time ->
                                            change(
                                                value.copy(
                                                    ranges = value.ranges
                                                        .mapIndexed { i, r ->
                                                            if (i == index) {
                                                                r.copy(
                                                                    startTime = time
                                                                )
                                                            } else r
                                                        }
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = {
                                            Text(
                                                stringResource(
                                                    Res.string.profile_start_time
                                                )
                                            )
                                        },
                                        singleLine = true,
                                        enabled = editable
                                    )

                                    OutlinedTextField(
                                        value = range.endTime,
                                        onValueChange = { time ->
                                            change(
                                                value.copy(
                                                    ranges = value.ranges
                                                        .mapIndexed { i, r ->
                                                            if (i == index) {
                                                                r.copy(
                                                                    endTime = time
                                                                )
                                                            } else r
                                                        }
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = {
                                            Text(
                                                stringResource(
                                                    Res.string.profile_end_time
                                                )
                                            )
                                        },
                                        singleLine = true,
                                        enabled = editable
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        change(
                                            value.copy(
                                                ranges = value.ranges
                                                    .filterIndexed { i, _ ->
                                                        i != index
                                                    }
                                            )
                                        )
                                    },
                                    enabled = editable
                                ) {
                                    Text(
                                        stringResource(
                                            Res.string.profile_remove_range
                                        )
                                    )
                                }
                            }

                            TextButton(
                                onClick = {
                                    change(
                                        value.copy(
                                            ranges = value.ranges +
                                                    ProviderTimeRange(
                                                        dayOfWeek = day,
                                                        startTime = "09:00",
                                                        endTime = "17:00"
                                                    )
                                        )
                                    )
                                },
                                enabled = editable &&
                                        value.ranges.size < 100
                            ) {
                                Icon(
                                    painterResource(
                                        Res.drawable.add_icon
                                    ),
                                    contentDescription = null
                                )

                                Spacer(Modifier.width(6.dp))

                                Text(
                                    stringResource(
                                        Res.string.profile_add_range
                                    )
                                )
                            }
                        }

                        HorizontalDivider()
                    }
                }
            }

            // Fixed bottom action
            HorizontalDivider()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                SaveButton(
                    section.isSaving,
                    section.isDirty
                ) {
                    controller.onEvent(
                        ProfileAccountUiEvent.SaveAvailability
                    )
                }
            }
        }
    }
}
