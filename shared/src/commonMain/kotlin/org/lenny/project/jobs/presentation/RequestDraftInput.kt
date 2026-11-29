package org.lenny.project.jobs.presentation

import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import org.lenny.project.home.JobDraft
import org.lenny.project.jobs.domain.model.ServiceRequestInput
import org.lenny.project.jobs.domain.model.MIN_SERVICE_DESCRIPTION_LENGTH
import org.lenny.project.jobs.domain.model.MAX_SERVICE_ADDRESS_LENGTH
import org.lenny.project.jobs.domain.model.isGoogleMapsLink
import org.lenny.project.jobs.domain.model.serviceLocationAddress
import org.lenny.project.jobs.domain.model.serviceLocationLink

internal fun JobDraft.toServiceRequestInput(onInvalid: (String) -> Unit = {}): ServiceRequestInput? {
    fun invalid(reason: String): ServiceRequestInput? {
        onInvalid(reason)
        return null
    }
    val date = when (preferredDate) {
        "Today" -> addisDate()
        "Tomorrow" -> addisDate(1)
        else -> preferredDate.takeIf { validServiceDate(it) } ?: return invalid("preferredDate is not a valid date")
    }
    val requestTitle = title.trim().ifBlank { service.trim() }.ifBlank { null }
    if (requestTitle != null && requestTitle.length !in 2..160) return invalid("title must contain 2 to 160 characters")
    val serviceDescription = description.trim()
    if (serviceDescription.length < MIN_SERVICE_DESCRIPTION_LENGTH) {
        return invalid("description is shorter than $MIN_SERVICE_DESCRIPTION_LENGTH characters")
    }

    val district = area.substringBefore(',').trim()
    if (categoryId.isBlank()) return invalid("categoryId is missing")
    if (district.isBlank()) return invalid("generalArea is missing")
    val address = serviceLocationAddress(exactLocation)
    val link = locationUrl?.trim()?.takeIf(String::isNotBlank) ?: serviceLocationLink(exactLocation)
    if (address.length > MAX_SERVICE_ADDRESS_LENGTH) return invalid("exactLocation is too long")
    if (link != null && !isGoogleMapsLink(link)) return invalid("locationUrl is invalid")
    if (address.isBlank() && link == null) return invalid("a service address or locationUrl is required")
    if (date < addisDate()) return invalid("preferredDate is in the past")

    val times = timeWindow.split('\u2013', '-').map { preferredTime(it.trim()) }
    val start = times.getOrNull(0)
    val end = times.getOrNull(1)
    val min = budgetMin.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
    val max = budgetMax.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
    if (budgetMin.isNotBlank() && min == null) return invalid("budgetMin is invalid")
    if (budgetMax.isNotBlank() && max == null) return invalid("budgetMax is invalid")
    if (start != null && end != null && start >= end) return invalid("preferredEndTime must follow preferredStartTime")
    return ServiceRequestInput(
        title = requestTitle,
        categoryId = categoryId,
        description = serviceDescription,
        generalArea = district,
        exactLocation = address,
        locationUrl = link,
        preferredDate = date,
        preferredStartTime = start.takeIf { end != null },
        preferredEndTime = end.takeIf { start != null },
        budgetMin = min,
        budgetMax = max,
        urgency = urgency.uppercase().takeIf { it in setOf("NORMAL", "URGENT", "FLEXIBLE") },
        specialInstructions = instructions.trim().ifBlank { null }
    )
}

internal fun addisDate(daysAhead: Int = 0): String =
    (Clock.System.now() + 3.hours + daysAhead.days).toString().substringBefore('T')

internal fun validServiceDate(date: String): Boolean =
    runCatching { Instant.parse("${date}T00:00:00Z").toString().startsWith("${date}T") }.getOrDefault(false)

private val preferredTimePattern = Regex("""(\d{1,2}):(\d{2}) ([AP]M)""")
private val preferred24TimePattern = Regex("""(\d{2}):(\d{2})(?::(\d{2}))?""")

private fun preferredTime(value: String): String? {
    preferred24TimePattern.matchEntire(value)?.groupValues?.let { parts ->
        val hour = parts[1].toInt().takeIf { it in 0..23 } ?: return null
        val minutes = parts[2].toInt().takeIf { it in 0..59 } ?: return null
        val seconds = parts[3].takeIf { it.isNotEmpty() }?.toInt()?.takeIf { it in 0..59 } ?: 0
        return "${hour.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
    val parts = preferredTimePattern.matchEntire(value)?.groupValues ?: return null
    val hour = parts[1].toInt().takeIf { it in 1..12 } ?: return null
    val minutes = parts[2].toInt().takeIf { it in 0..59 } ?: return null
    val hours24 = hour % 12 + if (parts[3] == "PM") 12 else 0
    return "${hours24.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}:00"
}
