package org.lenny.project.jobs.domain.model

import io.ktor.http.encodeURLParameter
import io.ktor.http.Url

const val MAX_SERVICE_ADDRESS_LENGTH = 1000
const val MAX_SERVICE_LOCATION_URL_LENGTH = 2048

/** Links are opened externally, never fetched by Lenny. */
fun isGoogleMapsLink(value: String): Boolean {
    val text = value.trim()
    if (text.length > MAX_SERVICE_LOCATION_URL_LENGTH || !text.startsWith("https://") || text.any(Char::isWhitespace)) return false
    val url = runCatching { Url(text) }.getOrNull() ?: return false
    if (!url.user.isNullOrEmpty() || !url.password.isNullOrEmpty() || url.port != 443) return false
    return when (url.host.lowercase()) {
        "maps.app.goo.gl" -> url.encodedPath.trim('/').isNotEmpty()
        "goo.gl" -> url.encodedPath.startsWith("/maps/") && url.encodedPath.removePrefix("/maps/").isNotBlank()
        "google.com", "www.google.com" -> url.encodedPath == "/maps" || url.encodedPath.startsWith("/maps/")
        "maps.google.com" -> url.encodedPath.trim('/').isNotEmpty() || url.parameters.names().isNotEmpty()
        else -> false
    }
}

fun serviceLocationLink(value: String): String? = value.lineSequence().map(String::trim).firstOrNull(::isGoogleMapsLink)

fun serviceLocationWithLink(address: String, link: String): String =
    listOf(address.trim(), link.trim().takeIf(::isGoogleMapsLink).orEmpty()).filter(String::isNotBlank).joinToString("\n")

/** Keeps older coordinate-based Maps links readable alongside shared location URLs. */
data class ServiceLocationPin(val latitude: Double, val longitude: Double) {
    val isValid: Boolean
        get() = latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0

    val coordinates: String get() = "$latitude,$longitude"
    val mapsUrl: String get() = "https://www.google.com/maps/search/?api=1&query=$coordinates"
}

private val coordinatePattern = """(-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?)"""
private val pinLine = Regex("""https://www\.google\.com/maps/search/\?api=1&query=$coordinatePattern,$coordinatePattern""")

fun serviceLocationPin(value: String): ServiceLocationPin? = value.lineSequence().mapNotNull { line ->
    val match = pinLine.matchEntire(line.trim()) ?: return@mapNotNull null
    val latitude = match.groupValues[1].toDoubleOrNull() ?: return@mapNotNull null
    val longitude = match.groupValues[2].toDoubleOrNull() ?: return@mapNotNull null
    ServiceLocationPin(latitude, longitude).takeIf { it.isValid }
}.firstOrNull()

fun serviceLocationAddress(value: String): String = value.lineSequence()
    .filterNot { isGoogleMapsLink(it) }.joinToString("\n").trim()

fun serviceLocationValue(address: String, pin: ServiceLocationPin?): String =
    listOfNotNull(address.trim().takeIf(String::isNotBlank), pin?.takeIf { it.isValid }?.mapsUrl).joinToString("\n")

fun serviceLocationMapsUrl(location: String, generalArea: String, directions: Boolean, locationUrl: String? = null): String? {
    val link = locationUrl?.takeIf(::isGoogleMapsLink) ?: serviceLocationLink(location)
    val pin = serviceLocationPin(link ?: location)
    // Shared short links are opaque. Maps resolves the destination when opened.
    if (link != null && (!directions || pin == null)) return link
    val destination = pin?.coordinates
        ?: serviceLocationAddress(location).takeIf(String::isNotBlank)?.let { address ->
            listOf(address, generalArea.trim()).filter(String::isNotBlank).joinToString(", ")
        } ?: return null
    val encoded = destination.encodeURLParameter()
    return if (directions) "https://www.google.com/maps/dir/?api=1&destination=$encoded"
    else "https://www.google.com/maps/search/?api=1&query=$encoded"
}

fun customerDialerUrl(phone: String?): String? {
    val value = phone?.trim()?.takeIf { it.matches(Regex("""\+?[0-9 ()\-.]+""")) } ?: return null
    val digits = value.filter(Char::isDigit)
    if (digits.length !in 7..15) return null
    return "tel:${if (value.startsWith('+')) "+" else ""}$digits"
}
