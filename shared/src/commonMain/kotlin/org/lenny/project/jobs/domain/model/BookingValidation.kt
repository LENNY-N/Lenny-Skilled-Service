package org.lenny.project.jobs.domain.model

import kotlin.time.Clock
import kotlin.time.Instant

private val weekdays = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")

internal fun bookingDateWeekday(date: String): String? {
    val day = parseInstant("${date}T00:00:00Z") ?: return null
    if (!day.toString().startsWith("${date}T")) return null
    return weekdays[((day.epochSeconds / 86_400 + 3) % 7 + 7).toInt() % 7]
}

internal fun bookingWindow(
    date: String,
    start: String,
    end: String,
    hours: List<ProviderBookingHours>,
    now: Instant = Clock.System.now()
): BookingWindow? {
    val weekday = bookingDateWeekday(date) ?: return null
    if (start.length != 5 || end.length != 5) return null
    val from = bookingSeconds(start) ?: return null
    val until = bookingSeconds(end) ?: return null
    if (from >= until || hours.none {
        val rangeStart = bookingSeconds(it.startTime)
        val rangeEnd = bookingSeconds(it.endTime)
        it.day.equals(weekday, ignoreCase = true) &&
            rangeStart != null && rangeEnd != null && from >= rangeStart && until <= rangeEnd
    }) return null

    val window = BookingWindow(
        scheduledStart = "${date}T${start.take(5)}:00+03:00",
        scheduledEnd = "${date}T${end.take(5)}:00+03:00"
    )
    return window.takeIf { parseInstant(it.scheduledStart)?.let { instant -> instant > now } == true }
}

private fun parseInstant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()

private fun bookingSeconds(value: String): Int? {
    val parts = value.split(':')
    if (parts.size !in 2..3 || parts.any { it.length != 2 }) return null
    val hour = parts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val minute = parts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    val second = if (parts.size == 3) parts[2].toIntOrNull()?.takeIf { it in 0..59 } ?: return null else 0
    return hour * 3_600 + minute * 60 + second
}
