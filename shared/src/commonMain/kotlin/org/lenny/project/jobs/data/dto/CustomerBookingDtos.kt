package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.lenny.project.jobs.domain.model.BookingActionItem
import org.lenny.project.jobs.domain.model.BookingActionKind
import org.lenny.project.jobs.domain.model.BookingReschedule
import org.lenny.project.jobs.domain.model.BookingSession
import org.lenny.project.jobs.domain.model.RescheduleActor
import org.lenny.project.jobs.domain.model.RescheduleDecision
import org.lenny.project.jobs.domain.model.RescheduleStatus

@Serializable
internal data class CustomerBookingResponse(
    val id: String,
    val requestId: String,
    val proposalId: String,
    val providerId: String,
    val status: String,
    val agreedPrice: Double,
    val currency: String = "ETB",
    val description: String = "",
    val generalArea: String = "",
    val exactLocation: String? = null,
    val locationUrl: String? = null,
    val scheduledStart: String,
    val scheduledEnd: String = "",
    val confirmedAt: String = "",
    val startedAt: String? = null,
    val providerReportedCompleteAt: String? = null,
    val completedAt: String? = null,
    val cancelledAt: String? = null,
    val cancellationReason: String? = null,
    val statusHistory: List<BookingStatusHistoryResponse> = emptyList(),
    val availableActions: List<JsonElement> = emptyList(),
    val canProposeReschedule: Boolean = false,
    val reschedule: BookingRescheduleResponse? = null,
    val sessions: List<BookingSessionResponse> = emptyList()
)

@Serializable
internal data class BookingSessionResponse(
    val id: String = "",
    val sessionNumber: Int? = null,
    val occurrenceNumber: Int? = null,
    val index: Int? = null,
    val status: String = "",
    val scheduledStart: String = "",
    val scheduledEnd: String = "",
    val scheduledLocalStart: String? = null,
    val scheduledLocalEnd: String? = null
)

internal fun BookingSessionResponse.toDomain(fallbackNumber: Int): BookingSession = BookingSession(
    id = id,
    sessionNumber = sessionNumber ?: occurrenceNumber ?: index ?: fallbackNumber,
    status = status,
    scheduledStart = scheduledLocalStart?.takeIf { it.isNotBlank() } ?: scheduledStart,
    scheduledEnd = scheduledLocalEnd?.takeIf { it.isNotBlank() } ?: scheduledEnd
)

@Serializable
internal data class BookingStatusHistoryResponse(
    val actorContext: String = "",
    val fromStatus: String? = null,
    val toStatus: String = "",
    val occurredAt: String = "",
    val reason: String? = null
)

@Serializable
internal data class BookingActionResponse(
    val id: String = "",
    val status: String = "",
    val availableActions: List<JsonElement> = emptyList()
)

@Serializable
internal data class CancelBookingRequest(
    val reason: String? = null
)

@Serializable
internal data class ProposeBookingRescheduleRequest(
    val scheduledStart: String,
    val reason: String? = null
)

@Serializable
internal data class RespondToBookingRescheduleRequest(
    val decision: String
)

@Serializable
internal data class BookingRescheduleResponse(
    val id: String,
    val status: String,
    val proposedBy: String,
    val allowedDecisions: List<String> = emptyList(),
    val scheduledStart: String,
    val scheduledEnd: String,
    val reason: String? = null,
    val createdAt: String = "",
    val expiresAt: String = "",
    val decidedAt: String? = null
)

internal fun BookingRescheduleResponse.toDomain(): BookingReschedule = BookingReschedule(
    id = id,
    status = RescheduleStatus.fromApi(status),
    proposedBy = RescheduleActor.fromApi(proposedBy),
    allowedDecisions = allowedDecisions.mapNotNull(RescheduleDecision::fromApiOrNull),
    scheduledStart = scheduledStart,
    scheduledEnd = scheduledEnd,
    reason = reason,
    createdAt = createdAt,
    expiresAt = expiresAt,
    decidedAt = decidedAt
)

internal fun parseAvailableActions(elements: List<JsonElement>): List<BookingActionItem> =
    elements.mapNotNull { element ->
        when (element) {
            is JsonPrimitive -> {
                val raw = element.contentOrNull?.trim().orEmpty()
                detectBookingActionKind(raw)?.let { BookingActionItem(it, raw.takeIf { s -> s.contains('/') }) }
            }
            is JsonObject -> {
                val path = listOf("path", "endpoint", "url", "href")
                    .firstNotNullOfOrNull { key -> (element[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotBlank) }
                val label = listOf("action", "type", "name", "key", "id")
                    .firstNotNullOfOrNull { key -> (element[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotBlank) }
                val kind = detectBookingActionKind(path.orEmpty()) ?: detectBookingActionKind(label.orEmpty())
                kind?.let { BookingActionItem(it, path) }
            }
            else -> null
        }
    }.distinctBy { it.kind }

private fun detectBookingActionKind(raw: String): BookingActionKind? {
    val normalized = raw.trim().lowercase()
    return when {
        normalized.endsWith("/start") || normalized == "start" || normalized == "start_work" -> BookingActionKind.START
        normalized.endsWith("/report-complete") || normalized == "report-complete" || normalized == "report_complete" || normalized == "report_work_complete" -> BookingActionKind.REPORT_COMPLETE
        normalized.endsWith("/confirm-completion") || normalized == "confirm-completion" || normalized == "confirm_completion" -> BookingActionKind.CONFIRM_COMPLETION
        normalized.endsWith("/cancel") || normalized == "cancel" || normalized == "cancel_booking" -> BookingActionKind.CANCEL
        else -> null
    }
}

/** Cancellation evidence takes precedence over a stale summary status. */
internal fun resolvedBookingStatus(
    status: String,
    cancelledAt: String?,
    cancellationReason: String?,
    statusHistory: List<BookingStatusHistoryResponse>
): String {
    val normalized = status.trim().uppercase()
    val latestHistoryStatus = statusHistory.maxByOrNull { it.occurredAt }?.toStatus?.trim()?.uppercase()
    return if (
        normalized in setOf("CANCELLED", "CANCELED") ||
        !cancelledAt.isNullOrBlank() ||
        !cancellationReason.isNullOrBlank() ||
        latestHistoryStatus in setOf("CANCELLED", "CANCELED")
    ) "CANCELLED" else normalized
}
