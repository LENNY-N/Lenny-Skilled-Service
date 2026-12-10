package org.lenny.project.providers

import org.lenny.project.home.FilterState
import org.lenny.project.home.Provider
import org.lenny.project.jobs.domain.model.ProviderBookingHours
import org.lenny.project.setup.components.Gender
import kotlin.test.*

class ProviderFiltersTest {
    private val provider = Provider("provider", "Dawit", "Plumbing", 4.5f, 12, Float.NaN,
        "Bole", hourlyRate = 600, serviceAreas = listOf("Bole", "Kirkos"), experienceYears = 5)

    @Test fun filtersAllServiceAreasRatherThanOnlyTheDisplayArea() {
        assertTrue(provider.matchesFilters(FilterState(selectedAreas = setOf("kirkos"))))
        assertFalse(provider.matchesFilters(FilterState(selectedAreas = setOf("Arada"))))
    }

    @Test fun appliesSelectedRateExperienceAndRatingWithoutHiddenDefaultCaps() {
        assertTrue(provider.copy(hourlyRate = 5000).matchesFilters(FilterState()))
        assertTrue(provider.matchesFilters(FilterState(startingRate = "ETB 600+", minRating = 4.5f, experienceLevel = "5+ years")))
        assertFalse(provider.matchesFilters(FilterState(startingRate = "Under ETB 400")))
        assertFalse(provider.matchesFilters(FilterState(minRating = 4.8f)))
        assertFalse(provider.matchesFilters(FilterState(experienceLevel = "10+ years")))
        assertFalse(provider.copy(hourlyRate = -1).matchesFilters(FilterState(startingRate = "Under ETB 400")))
    }

    @Test fun usesActualTomorrowScheduleAndCurrentAvailability() {
        val scheduled = provider.copy(bookingHours = listOf(ProviderBookingHours(addisWeekday(1), "09:00", "12:00")))
        assertTrue(scheduled.matchesFilters(FilterState(availability = "Tomorrow")))
        assertFalse(scheduled.copy(isAvailable = false).matchesFilters(FilterState(availability = "Tomorrow")))
        assertFalse(scheduled.copy(bookingHours = listOf(ProviderBookingHours(addisWeekday(2), "09:00", "12:00")))
            .matchesFilters(FilterState(availability = "Tomorrow")))
    }

    @Test fun filtersByGenderWhenSelected() {
        val maleProvider = provider.copy(gender = Gender.MALE)
        val femaleProvider = provider.copy(gender = Gender.FEMALE)
        val undisclosedProvider = provider.copy(gender = null)

        assertTrue(maleProvider.matchesFilters(FilterState(gender = null)))
        assertTrue(femaleProvider.matchesFilters(FilterState(gender = null)))
        assertTrue(undisclosedProvider.matchesFilters(FilterState(gender = null)))

        assertTrue(maleProvider.matchesFilters(FilterState(gender = Gender.MALE)))
        assertFalse(femaleProvider.matchesFilters(FilterState(gender = Gender.MALE)))
        assertFalse(undisclosedProvider.matchesFilters(FilterState(gender = Gender.MALE)))

        assertTrue(femaleProvider.matchesFilters(FilterState(gender = Gender.FEMALE)))
        assertFalse(maleProvider.matchesFilters(FilterState(gender = Gender.FEMALE)))
        assertFalse(undisclosedProvider.matchesFilters(FilterState(gender = Gender.FEMALE)))
    }
}
