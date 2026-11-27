package org.lenny.project.jobs.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.lenny.project.jobs.domain.model.BookingActionItem
import org.lenny.project.jobs.domain.model.BookingActionKind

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
    val availableActions: List<JsonElement> = emptyList()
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
