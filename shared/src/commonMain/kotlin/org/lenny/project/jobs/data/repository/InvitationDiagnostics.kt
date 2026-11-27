package org.lenny.project.jobs.data.repository

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.lenny.project.jobs.domain.model.ServiceRequestInput

private val repeatedWhitespace = Regex("\\s+")
private val bearerValue = Regex("""(?i)\bBearer\s+[^\s,;]+""")
private val jwtValue = Regex("""\beyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""")
private val validationFieldName = Regex("[A-Za-z][A-Za-z0-9_.\\[\\]-]{0,63}")
private const val INVITATION_REQUEST = "POST /api/v1/customers/me/requests"

internal fun invitationRejectionLog(
    status: Int,
    problem: JsonObject?,
    input: ServiceRequestInput,
    providerId: String?
): String {
    val privateValues = listOfNotNull(
        input.description,
        input.title,
        input.exactLocation,
        input.locationUrl,
        input.generalArea,
        input.specialInstructions,
        providerId,
        input.categoryId
    ).flatMap { listOf(it) + it.lines() }.map { it.oneLine() }
        .filter(String::isNotBlank).distinct().sortedByDescending(String::length)

    fun redact(value: String): String {
        val withoutCredentials = value.oneLine()
            .replace(bearerValue, "[redacted]")
            .replace(jwtValue, "[redacted]")
        return privateValues.fold(withoutCredentials) { text, privateValue ->
            text.replace(privateValue, "[redacted]", ignoreCase = true)
        }.take(300)
    }

    return buildString {
        append("LennyInvitation: $INVITATION_REQUEST phase=api_rejection status=$status")
        if (problem == null) {
            append(" response=unavailable_or_non_json")
            return@buildString
        }
        val code = problem.invitationErrorCode()
        val detail = problem["detail"].text() ?: problem["message"].text() ?: problem["title"].text()
        code?.let { append(" code=${redact(it)}") }
        detail?.let { append(" detail=${redact(it)}") }
        val fields = (problem["errors"] ?: problem["fieldErrors"] ?: problem["violations"])
            .validationErrors()
        fields.take(5).forEach { (field, message) ->
            if (validationFieldName.matches(field)) append(" $field=${redact(message)}")
        }
    }
}

internal fun parseInvitationProblem(body: String?): JsonObject? =
    body?.let { runCatching { Json.parseToJsonElement(it) as? JsonObject }.getOrNull() }

internal fun JsonObject?.invitationErrorCode(): String? =
    this?.get("code").text() ?: this?.get("errorCode").text()

internal fun logInvitationFailure(phase: String, error: Throwable, status: Int? = null) {
    val cause = error.cause?.let { " cause=${it::class.simpleName}" }.orEmpty()
    val responseStatus = status?.let { " status=$it" }.orEmpty()
    println("LennyInvitation: $INVITATION_REQUEST phase=$phase$responseStatus exception=${error::class.simpleName}$cause")
}

private fun String.oneLine(): String = trim().replace(repeatedWhitespace, " ")

private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull

private fun JsonElement?.validationErrors(): List<Pair<String, String>> = when (this) {
    is JsonObject -> entries.mapNotNull { (field, value) ->
        val message = value.text() ?: (value as? JsonArray)?.firstOrNull().text()
        message?.let { field to it }
    }
    is JsonArray -> mapNotNull { value ->
        val issue = value as? JsonObject ?: return@mapNotNull null
        val field = issue["field"].text() ?: issue["propertyPath"].text() ?: return@mapNotNull null
        val message = issue["message"].text() ?: issue["defaultMessage"].text() ?: return@mapNotNull null
        field to message
    }
    else -> emptyList()
}
