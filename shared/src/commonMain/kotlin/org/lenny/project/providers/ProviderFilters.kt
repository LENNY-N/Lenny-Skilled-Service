package org.lenny.project.providers

import kotlin.time.Clock
import org.lenny.project.home.FilterState
import org.lenny.project.home.Provider

internal fun addisWeekday(daysAhead: Int = 0): String {
    val day = (Clock.System.now().epochSeconds + 3 * 3600) / 86400 + daysAhead
    val weekdays = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
    return weekdays[((day + 3) % 7).toInt()]
}

fun Provider.matchesFilters(filters: FilterState): Boolean {
    val areas = (serviceAreas + area.split(',') + listOfNotNull(publicDistrict)).map { it.trim() }
    val areaMatches = filters.selectedAreas.isEmpty() || filters.selectedAreas.any { selected ->
        areas.any { it.equals(selected.trim(), ignoreCase = true) }
    }
    fun scheduled(day: String, fallback: Boolean) = isAvailable &&
        if (bookingHours.isEmpty()) fallback else bookingHours.any { it.day.equals(day, true) }
    val availabilityMatches = when (filters.availability) {
        "Today (< 24h)" -> scheduled(addisWeekday(), isAvailable)
        "Tomorrow" -> scheduled(addisWeekday(1), availableTomorrow)
        "This Weekend" -> isAvailable && if (bookingHours.isEmpty()) availableThisWeekend else
            bookingHours.any { it.day.uppercase() in setOf("SATURDAY", "SUNDAY") }
        "Flexible" -> isAvailable && flexibleAvailability
        else -> true
    }
    val experienceMatches = when (filters.experienceLevel) {
        "2+ years" -> experienceYears >= 2
        "5+ years" -> experienceYears >= 5
        "10+ years" -> experienceYears >= 10
        else -> true
    }
    val rateMatches = when (filters.startingRate) {
        "Under ETB 400" -> hourlyRate in 0 until 400
        "ETB 400 - 600" -> hourlyRate in 400..600
        "ETB 600+" -> hourlyRate >= 600
        else -> true
    }
    val distanceMatches = filters.maxDistanceKm >= FilterState().maxDistanceKm ||
        distanceKm.isFinite() && distanceKm <= filters.maxDistanceKm
    val maxRateMatches = filters.maxHourlyRate >= FilterState().maxHourlyRate ||
        hourlyRate >= 0 && hourlyRate <= filters.maxHourlyRate
    val genderMatches = filters.gender == null || gender == filters.gender
    return areaMatches && availabilityMatches && experienceMatches && rateMatches &&
        rating >= filters.minRating && distanceMatches && maxRateMatches && genderMatches &&
        (!filters.availableOnly || isAvailable)
}
