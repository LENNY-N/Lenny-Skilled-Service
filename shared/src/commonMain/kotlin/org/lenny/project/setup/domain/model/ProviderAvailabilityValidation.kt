package org.lenny.project.setup.domain.model

fun normalizeProviderTime(value: String): String? {
    val trimmed = value.trim().uppercase()
    val match = Regex("^(\\d{1,2}):(\\d{2})(?::(\\d{2}))?(?: (AM|PM))?$").matchEntire(trimmed) ?: return null
    var hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    val second = match.groupValues[3].takeIf(String::isNotBlank)?.toIntOrNull() ?: 0
    val period = match.groupValues[4]
    if (minute !in 0..59 || second !in 0..59) return null
    if (period.isNotBlank()) {
        if (hour !in 1..12) return null
        hour = hour % 12 + if (period == "PM") 12 else 0
    } else if (hour !in 0..23) return null
    return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}:${second.toString().padStart(2, '0')}"
}

fun ProviderWeeklyAvailability.hasValidRanges(): Boolean {
    if (ranges.size > 100 || (available && ranges.isEmpty())) return false
    return ranges.groupBy { it.dayOfWeek }.all { (_, dayRanges) ->
        val normalized = dayRanges.map { range ->
            val start = normalizeProviderTime(range.startTime) ?: return false
            val end = normalizeProviderTime(range.endTime) ?: return false
            if (start >= end) return false
            start to end
        }.sortedBy { it.first }
        normalized.zipWithNext().all { (previous, next) -> previous.second <= next.first }
    }
}
