package org.lenny.project.jobs.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.time.Instant
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.calendar_icon_2
import lenny.shared.generated.resources.jobs_reschedule_accept
import lenny.shared.generated.resources.jobs_reschedule_action
import lenny.shared.generated.resources.jobs_reschedule_can_propose_hint
import lenny.shared.generated.resources.jobs_reschedule_cancel
import lenny.shared.generated.resources.jobs_reschedule_date_label
import lenny.shared.generated.resources.jobs_reschedule_date_placeholder
import lenny.shared.generated.resources.jobs_reschedule_decline
import lenny.shared.generated.resources.jobs_reschedule_error_generic
import lenny.shared.generated.resources.jobs_reschedule_error_invalid_datetime
import lenny.shared.generated.resources.jobs_reschedule_error_reason_too_long
import lenny.shared.generated.resources.jobs_reschedule_expires_at
import lenny.shared.generated.resources.jobs_reschedule_proposed_by_customer
import lenny.shared.generated.resources.jobs_reschedule_proposed_by_provider
import lenny.shared.generated.resources.jobs_reschedule_proposed_by_system
import lenny.shared.generated.resources.jobs_reschedule_reason_label
import lenny.shared.generated.resources.jobs_reschedule_reason_placeholder
import lenny.shared.generated.resources.jobs_reschedule_sheet_subtitle
import lenny.shared.generated.resources.jobs_reschedule_sheet_title
import lenny.shared.generated.resources.jobs_reschedule_status_accepted
import lenny.shared.generated.resources.jobs_reschedule_status_declined
import lenny.shared.generated.resources.jobs_reschedule_status_expired
import lenny.shared.generated.resources.jobs_reschedule_status_pending
import lenny.shared.generated.resources.jobs_reschedule_status_withdrawn
import lenny.shared.generated.resources.jobs_reschedule_submit
import lenny.shared.generated.resources.jobs_reschedule_time_label
import lenny.shared.generated.resources.jobs_reschedule_time_placeholder
import lenny.shared.generated.resources.jobs_reschedule_withdraw
import lenny.shared.generated.resources.weekly_reschedule_pending_series_notice
import lenny.shared.generated.resources.weekly_reschedule_series_notice
import lenny.shared.generated.resources.time_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.home.AppDatePickerDialog
import org.lenny.project.home.AppTimePickerDialog
import org.lenny.project.home.ServiceClickableField
import org.lenny.project.jobs.domain.model.BookingReschedule
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.jobs.domain.model.RescheduleActor
import org.lenny.project.jobs.domain.model.RescheduleDecision
import org.lenny.project.jobs.domain.model.RescheduleStatus
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

internal const val MAX_RESCHEDULE_REASON_LENGTH = 500
private val DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")
private val TIME_24_REGEX = Regex("""([01]\d|2[0-3]):([0-5]\d)""")
private val TIME_12_REGEX = Regex("""(\d{1,2}):([0-5]\d)\s*([AP]M)""", RegexOption.IGNORE_CASE)

enum class RescheduleErrorReason {
    INVALID_DATE_TIME,
    REASON_TOO_LONG,
    SERVER,
    GENERIC
}

data class RescheduleUiState(
    val isSheetOpen: Boolean = false,
    val selectedDate: String = "",
    val selectedTime: String = "",
    val reason: String = "",
    val isSubmitting: Boolean = false,
    val errorReason: RescheduleErrorReason? = null,
    val serverErrorDetail: String? = null
)

internal fun buildAddisScheduledStartIso(date: String, time: String): String? {
    val trimmedDate = date.trim()
    val rawTime = time.trim()
    if (!DATE_REGEX.matches(trimmedDate) || rawTime.isEmpty()) return null
    val startPart = rawTime
        .substringBefore('–')
        .substringBefore('-')
        .trim()
    val hhmm = when {
        startPart.equals("Flexible", ignoreCase = true) -> "09:00"
        TIME_24_REGEX.matches(startPart) -> startPart
        else -> {
            val match = TIME_12_REGEX.matchEntire(startPart) ?: return null
            val hour12 = match.groupValues[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            val minute = match.groupValues[2]
            val isPm = match.groupValues[3].equals("PM", ignoreCase = true)
            val hour24 = (hour12 % 12) + if (isPm) 12 else 0
            "${hour24.toString().padStart(2, '0')}:$minute"
        }
    }
    return runCatching {
        Instant.parse("${trimmedDate}T${hhmm}:00+03:00").toString()
    }.getOrNull()
}

internal fun Throwable.toRescheduleError(): Pair<RescheduleErrorReason, String?> {
    val detail = (this as? MarketplaceApiException)?.detail?.trim()?.takeIf { it.isNotEmpty() }
    return if (detail != null) RescheduleErrorReason.SERVER to detail
    else RescheduleErrorReason.GENERIC to null
}

@Composable
internal fun BookingRescheduleCard(
    reschedule: BookingReschedule?,
    canProposeReschedule: Boolean,
    isBusy: Boolean,
    onProposeClick: () -> Unit,
    onRespond: (rescheduleId: String, decision: RescheduleDecision) -> Unit,
    modifier: Modifier = Modifier,
    sessionCount: Int = 1
) {
    if (reschedule == null && !canProposeReschedule) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (reschedule != null) {
                val (statusLabel, statusColor) = when (reschedule.status) {
                    RescheduleStatus.PENDING -> stringResource(Res.string.jobs_reschedule_status_pending) to primary
                    RescheduleStatus.ACCEPTED -> stringResource(Res.string.jobs_reschedule_status_accepted) to Color(0xFF16A34A)
                    RescheduleStatus.DECLINED -> stringResource(Res.string.jobs_reschedule_status_declined) to errorRed
                    RescheduleStatus.WITHDRAWN -> stringResource(Res.string.jobs_reschedule_status_withdrawn) to secondaryText
                    RescheduleStatus.EXPIRED -> stringResource(Res.string.jobs_reschedule_status_expired) to secondaryText
                }
                val actorLabel = when (reschedule.proposedBy) {
                    RescheduleActor.CUSTOMER -> stringResource(Res.string.jobs_reschedule_proposed_by_customer)
                    RescheduleActor.PROVIDER -> stringResource(Res.string.jobs_reschedule_proposed_by_provider)
                    RescheduleActor.SYSTEM -> stringResource(Res.string.jobs_reschedule_proposed_by_system)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actorLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = statusLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val scheduleText = listOf(reschedule.scheduledDateText, reschedule.scheduledTimeRangeText)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (scheduleText.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.calendar_icon),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = scheduleText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                    }
                }

                val reasonText = reschedule.reason?.trim().orEmpty()
                if (reasonText.isNotEmpty()) {
                    Text(
                        text = reasonText,
                        fontSize = 13.sp,
                        color = secondaryText
                    )
                }

                if (reschedule.status == RescheduleStatus.PENDING && sessionCount > 1) {
                    Text(
                        text = stringResource(Res.string.weekly_reschedule_pending_series_notice, sessionCount),
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }

                if (reschedule.status == RescheduleStatus.PENDING && reschedule.expiresAtLocalText.isNotBlank()) {
                    Text(
                        text = stringResource(Res.string.jobs_reschedule_expires_at, reschedule.expiresAtLocalText),
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }

                if (reschedule.allowedDecisions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (RescheduleDecision.DECLINE in reschedule.allowedDecisions) {
                            OutlinedButton(
                                onClick = { onRespond(reschedule.id, RescheduleDecision.DECLINE) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, errorRed.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = errorRed)
                            ) {
                                Text(stringResource(Res.string.jobs_reschedule_decline), fontSize = 13.sp)
                            }
                        }
                        if (RescheduleDecision.WITHDRAW in reschedule.allowedDecisions) {
                            OutlinedButton(
                                onClick = { onRespond(reschedule.id, RescheduleDecision.WITHDRAW) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, border),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = text)
                            ) {
                                Text(stringResource(Res.string.jobs_reschedule_withdraw), fontSize = 13.sp)
                            }
                        }
                        if (RescheduleDecision.ACCEPT in reschedule.allowedDecisions) {
                            Button(
                                onClick = { onRespond(reschedule.id, RescheduleDecision.ACCEPT) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = Color.White)
                            ) {
                                Text(stringResource(Res.string.jobs_reschedule_accept), fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else if (canProposeReschedule) {
                Text(
                    text = stringResource(Res.string.jobs_reschedule_can_propose_hint),
                    fontSize = 13.sp,
                    color = secondaryText
                )
            }

            if (canProposeReschedule) {
                OutlinedButton(
                    onClick = onProposeClick,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primary)
                ) {
                    Text(
                        text = stringResource(Res.string.jobs_reschedule_action),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookingRescheduleSheet(
    state: RescheduleUiState,
    onDateChanged: (String) -> Unit,
    onTimeChanged: (String) -> Unit,
    onReasonChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    sessionCount: Int = 1
) {
    if (!state.isSheetOpen) return
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDate = state.selectedDate,
            onDateSelected = { picked ->
                onDateChanged(picked)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        AppTimePickerDialog(
            initialTimeWindow = state.selectedTime,
            onTimeWindowSelected = { selectedWindow ->
                onTimeChanged(selectedWindow)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(Res.string.jobs_reschedule_sheet_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )
            Text(
                text = stringResource(Res.string.jobs_reschedule_sheet_subtitle),
                fontSize = 13.sp,
                color = secondaryText
            )
            if (sessionCount > 1) {
                Text(
                    text = stringResource(Res.string.weekly_reschedule_series_notice, sessionCount),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.jobs_reschedule_date_label),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = text
                )
                ServiceClickableField(
                    value = state.selectedDate.ifBlank {
                        stringResource(Res.string.jobs_reschedule_date_placeholder)
                    },
                    icon = Res.drawable.calendar_icon_2,
                    onClick = { if (!state.isSubmitting) showDatePicker = true }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.jobs_reschedule_time_label),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = text
                )
                ServiceClickableField(
                    value = state.selectedTime.ifBlank {
                        stringResource(Res.string.jobs_reschedule_time_placeholder)
                    },
                    icon = Res.drawable.time_icon,
                    onClick = { if (!state.isSubmitting) showTimePicker = true }
                )
            }

            OutlinedTextField(
                value = state.reason,
                onValueChange = { if (it.length <= MAX_RESCHEDULE_REASON_LENGTH) onReasonChanged(it) },
                enabled = !state.isSubmitting,
                label = { Text(stringResource(Res.string.jobs_reschedule_reason_label)) },
                placeholder = { Text(stringResource(Res.string.jobs_reschedule_reason_placeholder)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            val errorText = when (state.errorReason) {
                RescheduleErrorReason.INVALID_DATE_TIME -> stringResource(Res.string.jobs_reschedule_error_invalid_datetime)
                RescheduleErrorReason.REASON_TOO_LONG -> stringResource(Res.string.jobs_reschedule_error_reason_too_long)
                RescheduleErrorReason.SERVER -> state.serverErrorDetail ?: stringResource(Res.string.jobs_reschedule_error_generic)
                RescheduleErrorReason.GENERIC -> stringResource(Res.string.jobs_reschedule_error_generic)
                null -> null
            }
            if (errorText != null) {
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(Res.string.jobs_reschedule_cancel))
                }
                Button(
                    onClick = onSubmit,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = Color.White)
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(stringResource(Res.string.jobs_reschedule_submit))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
