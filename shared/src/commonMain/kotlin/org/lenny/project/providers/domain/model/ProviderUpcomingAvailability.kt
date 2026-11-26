package org.lenny.project.providers.domain.model

import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.lenny.project.jobs.domain.model.ProviderBookingHours

internal data class ProviderUpcomingSlot(
    val localDate: String,
    val weekday: String,
    val startTime: String,
    val endTime: String
)

private val weekdays = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")

internal fun upcomingAvailability(
    hours: List<ProviderBookingHours>,
    now: Instant = Clock.System.now()
): List<ProviderUpcomingSlot> {
    val localNow = now + 3.hours
    val today = Instant.parse(localNow.toString().substringBefore('T') + "T00:00:00Z")
    // 1970-01-01 was a Thursday.
    val dayIndex = ((today.epochSeconds / 86_400 + 3) % 7 + 7).toInt() % 7

    return hours.mapNotNull { range ->
        val weekday = weekdays.indexOf(range.day.uppercase())
        if (weekday < 0) return@mapNotNull null
        val offset = (weekday - dayIndex + 7) % 7
        val start = range.startTime.take(5)
        val end = range.endTime.take(5)
        val date = (today + offset.days).toString().substringBefore('T')
        val startsAt = runCatching { Instant.parse("${date}T${start}:00Z") }.getOrNull() ?: return@mapNotNull null
        val endsAt = runCatching { Instant.parse("${date}T${end}:00Z") }.getOrNull() ?: return@mapNotNull null
        if (endsAt <= startsAt) return@mapNotNull null

        val nextDate = if (endsAt <= localNow) (today + (offset + 7).days).toString().substringBefore('T')
        else date
        ProviderUpcomingSlot(nextDate, weekdays[weekday], start, end)
    }.distinct().sortedWith(compareBy({ it.localDate }, { it.startTime }))
}
