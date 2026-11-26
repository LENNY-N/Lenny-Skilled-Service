package org.lenny.project.jobs.domain.model

import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.lenny.project.home.JobStatus

/** Domain representation of a customer's booked job enriched with request and proposal metadata. */
data class CustomerBooking(
    val id: String,
    val requestId: String,
    val proposalId: String,
    val providerId: String,
    val status: String,
    val agreedPrice: Double,
    val currency: String = "ETB",
    val description: String = "",
    val generalArea: String = "",
    val exactLocation: String = "",
    val scheduledStart: String = "",
    val scheduledEnd: String = "",
    val title: String = "",
    val category: String = "",
    val conditions: String = "",
    val expectedTimeline: String = "",
    val specialInstructions: String = ""
) {
    val isActiveForCustomerHome: Boolean
        get() = status.uppercase() !in setOf("COMPLETED", "CANCELLED", "CANCELED")

    val jobStatus: JobStatus
        get() = when (status.uppercase()) {
            "IN_PROGRESS", "COMPLETION_PENDING", "UNDER_REVIEW" -> JobStatus.IN_PROGRESS
            "COMPLETED" -> JobStatus.COMPLETED
            "SCHEDULED" -> JobStatus.SCHEDULED
            else -> JobStatus.CONFIRMED
        }

    val statusOptionLabel: String
        get() = when (jobStatus) {
            JobStatus.CONFIRMED -> "Confirmed"
            JobStatus.SCHEDULED -> "Scheduled"
            JobStatus.IN_PROGRESS -> "In Progress"
            JobStatus.COMPLETED -> "Completed"
        }

    val localStartIso: String
        get() = toAddisLocalIso(scheduledStart)

    val localEndIso: String
        get() = toAddisLocalIso(scheduledEnd)

    val scheduledDateText: String
        get() = localStartIso.substringBefore('T').trim()

    val scheduledTimeRangeText: String
        get() {
            val start = localStartIso.substringAfter('T', "").take(5)
            val end = localEndIso.substringAfter('T', "").take(5)
            return when {
                start.isNotBlank() && end.isNotBlank() -> "$start – $end"
                start.isNotBlank() -> start
                else -> ""
            }
        }

    val scheduleSummary: String
        get() = listOf(scheduledDateText, scheduledTimeRangeText)
            .filter { it.isNotBlank() }
            .joinToString(" · ")

    val estimatedHours: Int
        get() {
            val start = runCatching { Instant.parse(scheduledStart.trim()) }.getOrNull()
            val end = runCatching { Instant.parse(scheduledEnd.trim()) }.getOrNull()
            if (start != null && end != null) {
                val hours = (end - start).inWholeHours.toInt()
                if (hours > 0) return hours
            }
            return 1
        }
}

private fun toAddisLocalIso(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return runCatching { (Instant.parse(trimmed) + 3.hours).toString() }
        .getOrDefault(trimmed)
}
