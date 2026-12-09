package org.lenny.project.setup.components

data class TimeRange(val start: String = "08:00 AM", val end: String = "05:00 PM")
data class DayAvailability(val enabled: Boolean, val ranges: List<TimeRange>)
data class Qualification(val title: String, val issuer: String)
data class PreviousWork(val title: String, val description: String)

enum class Gender {
    MALE,
    FEMALE
}

internal fun String.toSetupGender(): Gender? =
    Gender.entries.firstOrNull { it.name.equals(trim(), ignoreCase = true) }
