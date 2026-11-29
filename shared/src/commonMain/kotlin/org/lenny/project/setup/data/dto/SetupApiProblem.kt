package org.lenny.project.setup.data.dto

import kotlinx.serialization.json.*
import org.lenny.project.setup.domain.model.SetupRequestException

internal fun parseSetupApiProblem(status: Int, body: String): SetupRequestException {
    val obj = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull()
    fun text(key: String) = (obj?.get(key) as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)
    val fields = (obj?.get("errors") as? JsonObject)?.mapValues { (_, value) ->
        when (value) {
            is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            is JsonPrimitive -> listOfNotNull(value.contentOrNull)
            else -> emptyList()
        }.filter(String::isNotBlank)
    }?.filterValues { it.isNotEmpty() }.orEmpty()
    return SetupRequestException(status, text("code"), text("detail"), text("title"), fields)
}
