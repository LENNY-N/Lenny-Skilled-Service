package org.lenny.project.setup.presentation.availability

data class TimeRange(val start: String = "08:00 AM", val end: String = "05:00 PM")
data class DayAvailability(val enabled: Boolean, val ranges: List<TimeRange>)
