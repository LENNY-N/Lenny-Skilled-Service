package org.lenny.project.jobs.domain.model

import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.lenny.project.home.JobStatus

enum class BookingActionKind {
    START,
    REPORT_COMPLETE,
    CONFIRM_COMPLETION,
    CANCEL
}

enum class RescheduleStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    WITHDRAWN,
    EXPIRED;

    companion object {
        fun fromApi(raw: String): RescheduleStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PENDING
    }
}

enum class RescheduleDecision {
    ACCEPT,
    DECLINE,
    WITHDRAW;

    companion object {
        fun fromApiOrNull(raw: String): RescheduleDecision? =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class RescheduleActor {
    CUSTOMER,
    PROVIDER,
    SYSTEM;

    companion object {
        fun fromApi(raw: String): RescheduleActor =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

data class BookingReschedule(
    val id: String,
    val status: RescheduleStatus,
    val proposedBy: RescheduleActor,
    val allowedDecisions: List<RescheduleDecision> = emptyList(),
    val scheduledStart: String,
    val scheduledEnd: String,
    val reason: String? = null,
    val createdAt: String = "",
    val expiresAt: String = "",
    val decidedAt: String? = null
) {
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

    val expiresAtLocalText: String
        get() {
            val local = toAddisLocalIso(expiresAt)
            val date = local.substringBefore('T').trim()
            val time = local.substringAfter('T', "").take(5)
            return listOf(date, time).filter { it.isNotBlank() }.joinToString(" · ")
        }
}

data class BookingActionItem(
    val kind: BookingActionKind,
    val path: String? = null
)

data class BookingSession(
    val id: String = "",
    val sessionNumber: Int,
    val status: String = "",
    val scheduledStart: String,
    val scheduledEnd: String = ""
) {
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

    val statusOptionLabel: String
        get() = when (status.uppercase()) {
            "IN_PROGRESS" -> "In Progress"
            "COMPLETED" -> "Completed"
            "CANCELLED", "CANCELED" -> "Cancelled"
            "SCHEDULED" -> "Scheduled"
            "CONFIRMED" -> "Confirmed"
            "COMPLETION_PENDING" -> "Waiting for confirmation"
            "UNDER_REVIEW" -> "Under review"
            else -> status.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
}

data class BookingActionResult(
    val status: String,
    val availableActions: List<BookingActionItem> = emptyList()
)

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
    val specialInstructions: String = "",
    val locationUrl: String? = null,
    val cancellationReason: String? = null,
    val availableActions: List<BookingActionItem> = emptyList(),
    val canProposeReschedule: Boolean = false,
    val reschedule: BookingReschedule? = null,
    val sessions: List<BookingSession> = emptyList()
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

    val isWaitingForConfirmation: Boolean
        get() = status.uppercase() == "COMPLETION_PENDING"

    val statusOptionLabel: String
        get() = when (status.uppercase()) {
            "COMPLETION_PENDING" -> "Waiting for confirmation"
            "UNDER_REVIEW" -> "Under review"
            "CANCELLED", "CANCELED" -> "Cancelled"
            else -> when (jobStatus) {
                JobStatus.CONFIRMED -> "Confirmed"
                JobStatus.SCHEDULED -> "Scheduled"
                JobStatus.IN_PROGRESS -> "In Progress"
                JobStatus.COMPLETED -> "Completed"
            }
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
