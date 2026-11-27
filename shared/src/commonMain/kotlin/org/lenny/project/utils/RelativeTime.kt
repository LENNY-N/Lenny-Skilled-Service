package org.lenny.project.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.delay
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.public_provider_time_am
import lenny.shared.generated.resources.public_provider_time_pm
import lenny.shared.generated.resources.public_provider_time_range
import lenny.shared.generated.resources.ui_time_days_ago
import lenny.shared.generated.resources.ui_time_hours_ago
import lenny.shared.generated.resources.ui_time_minutes_ago
import lenny.shared.generated.resources.ui_time_months_ago
import lenny.shared.generated.resources.ui_time_weeks_ago
import lenny.shared.generated.resources.ui_time_years_ago
import lenny.shared.generated.resources.utils_just_now
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal sealed interface RelativeTimeValue {
    data object JustNow : RelativeTimeValue
    data class MinutesAgo(val count: Int) : RelativeTimeValue
    data class HoursAgo(val count: Int) : RelativeTimeValue
    data class DaysAgo(val count: Int) : RelativeTimeValue
    data class WeeksAgo(val count: Int) : RelativeTimeValue
    data class MonthsAgo(val count: Int) : RelativeTimeValue
    data class YearsAgo(val count: Int) : RelativeTimeValue
    data class Raw(val text: String) : RelativeTimeValue
}

private val bareDateTimeRegex = Regex("""^\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}(:\d{2}(\.\d+)?)?$""")
private val spaceDateTimeWithZoneRegex = Regex("""^(\d{4}-\d{2}-\d{2}) (\d{2}:\d{2}.*)$""")
private val isoDateRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
private val timePartRegex = Regex("""^(\d{1,2}):(\d{2})(?::\d{2})?$""")
private val shortMonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

internal fun parseIsoTimestampOrNull(raw: String): Instant? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val normalized = when {
        bareDateTimeRegex.matches(trimmed) -> trimmed.replace(' ', 'T') + "Z"
        else -> spaceDateTimeWithZoneRegex.matchEntire(trimmed)
            ?.let { "${it.groupValues[1]}T${it.groupValues[2]}" }
            ?: trimmed
    }
    return runCatching { Instant.parse(normalized) }.getOrNull()
}

internal fun relativeTimeValue(
    raw: String,
    now: Instant = Clock.System.now()
): RelativeTimeValue {
    val trimmed = raw.trim()
    val timestamp = parseIsoTimestampOrNull(trimmed) ?: return RelativeTimeValue.Raw(trimmed)
    val elapsed = now - timestamp
    val totalSeconds = elapsed.inWholeSeconds
    if (totalSeconds < 60L) return RelativeTimeValue.JustNow

    val totalMinutes = elapsed.inWholeMinutes
    if (totalMinutes < 60L) return RelativeTimeValue.MinutesAgo(totalMinutes.toInt())

    val totalHours = elapsed.inWholeHours
    if (totalHours < 24L) return RelativeTimeValue.HoursAgo(totalHours.toInt())

    val totalDays = elapsed.inWholeDays.toInt()
    return when {
        totalDays < 7 -> RelativeTimeValue.DaysAgo(totalDays)
        totalDays < 30 -> RelativeTimeValue.WeeksAgo((totalDays / 7).coerceAtLeast(1))
        totalDays < 365 -> RelativeTimeValue.MonthsAgo((totalDays / 30).coerceAtLeast(1))
        else -> RelativeTimeValue.YearsAgo((totalDays / 365).coerceAtLeast(1))
    }
}

internal fun nextRelativeTimeUpdateDelayMs(timestamp: Instant, now: Instant): Long {
    val elapsed = now - timestamp
    val elapsedMs = elapsed.inWholeMilliseconds
    return when {
        elapsed < 0.seconds -> ((-elapsedMs) + 1_000L).coerceIn(1_000L, 60_000L)
        elapsed < 60.seconds -> (60_000L - elapsedMs + 50L).coerceAtLeast(1_000L)
        elapsed < 60.minutes -> (60_000L - (elapsedMs % 60_000L) + 50L).coerceAtLeast(1_000L)
        elapsed < 24.hours -> (3_600_000L - (elapsedMs % 3_600_000L) + 50L).coerceAtLeast(1_000L)
        else -> (86_400_000L - (elapsedMs % 86_400_000L) + 50L).coerceIn(1_000L, 3_600_000L)
    }
}

@Composable
internal fun rememberRelativeTimeText(rawTimestamp: String): String {
    val trimmed = rawTimestamp.trim()
    val timestamp = remember(trimmed) { parseIsoTimestampOrNull(trimmed) }
    if (timestamp == null) return trimmed

    var now by remember(timestamp) { mutableStateOf(Clock.System.now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        now = Clock.System.now()
    }
    LaunchedEffect(timestamp) {
        while (true) {
            val current = Clock.System.now()
            now = current
            delay(nextRelativeTimeUpdateDelayMs(timestamp, current))
        }
    }

    return when (val value = relativeTimeValue(trimmed, now)) {
        RelativeTimeValue.JustNow -> stringResource(Res.string.utils_just_now)
        is RelativeTimeValue.MinutesAgo -> pluralStringResource(Res.plurals.ui_time_minutes_ago, value.count, value.count)
        is RelativeTimeValue.HoursAgo -> pluralStringResource(Res.plurals.ui_time_hours_ago, value.count, value.count)
        is RelativeTimeValue.DaysAgo -> pluralStringResource(Res.plurals.ui_time_days_ago, value.count, value.count)
        is RelativeTimeValue.WeeksAgo -> pluralStringResource(Res.plurals.ui_time_weeks_ago, value.count, value.count)
        is RelativeTimeValue.MonthsAgo -> pluralStringResource(Res.plurals.ui_time_months_ago, value.count, value.count)
        is RelativeTimeValue.YearsAgo -> pluralStringResource(Res.plurals.ui_time_years_ago, value.count, value.count)
        is RelativeTimeValue.Raw -> value.text
    }
}

internal fun parseClockTimeParts(rawTime: String): Pair<Int, String>? {
    val match = timePartRegex.matchEntire(rawTime.trim()) ?: return null
    val hour = match.groupValues[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val minute = match.groupValues[2].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    return hour to minute.toString().padStart(2, '0')
}

@Composable
internal fun formatPreferredTime(rawTimeWindow: String): String {
    val trimmed = rawTimeWindow.trim()
    if (trimmed.isEmpty()) return ""

    val rangeParts = trimmed.split(" - ", " – ", "-", "–")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (rangeParts.size == 2) {
        val start = parseClockTimeParts(rangeParts[0])
        val end = parseClockTimeParts(rangeParts[1])
        if (start != null && end != null) {
            return stringResource(
                Res.string.public_provider_time_range,
                formatClockTime(start.first, start.second),
                formatClockTime(end.first, end.second)
            )
        }
    }

    parseClockTimeParts(trimmed)?.let { (hour, minute) ->
        return formatClockTime(hour, minute)
    }

    return localizedOptionLabel(trimmed)
}

@Composable
private fun formatClockTime(hour24: Int, minute: String): String {
    val clockHour = (hour24 % 12).takeUnless { it == 0 } ?: 12
    val format = if (hour24 < 12) Res.string.public_provider_time_am else Res.string.public_provider_time_pm
    return stringResource(format, clockHour, minute)
}

private fun currentAddisYear(): Int =
    (Clock.System.now() + 3.hours).toString().substring(0, 4).toIntOrNull() ?: 2026

internal fun formatIsoDateForDisplay(
    rawDate: String,
    currentYear: Int = currentAddisYear()
): String? {
    val match = isoDateRegex.matchEntire(rawDate.trim()) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val day = match.groupValues[3].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
    val monthName = shortMonthNames[month - 1]
    return if (year == currentYear) "$monthName $day" else "$monthName $day, $year"
}

@Composable
internal fun formatDisplayDate(rawDate: String): String {
    val trimmed = rawDate.trim()
    if (trimmed.isEmpty()) return ""
    return formatIsoDateForDisplay(trimmed) ?: localizedOptionLabel(trimmed)
}

@Composable
internal fun formatScheduleSummary(rawSchedule: String): String {
    val trimmed = rawSchedule.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed.split(" · ")
        .map { segment -> formatIsoDateForDisplay(segment) ?: formatPreferredTime(segment) }
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}
