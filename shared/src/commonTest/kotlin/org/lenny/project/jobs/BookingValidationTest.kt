package org.lenny.project.jobs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import org.lenny.project.jobs.domain.model.BookingWindow
import org.lenny.project.jobs.domain.model.ProviderBookingHours
import org.lenny.project.jobs.domain.model.bookingDateWeekday
import org.lenny.project.jobs.domain.model.bookingWindow

class BookingValidationTest {
    private val now = Instant.parse("2026-12-04T12:00:00Z")
    private val saturdayHours = listOf(
        ProviderBookingHours("SATURDAY", "09:00:00", "12:00:00"),
        ProviderBookingHours("SATURDAY", "13:00:00", "16:00:00")
    )

    @Test fun keepsTheSelectedLocalDateAndUsesTheAddisAbabaOffset() {
        assertEquals(
            BookingWindow("2026-12-05T09:00:00+03:00", "2026-12-05T12:00:00+03:00"),
            bookingWindow("2026-12-05", "09:00", "12:00", saturdayHours, now)
        )
    }

    @Test fun rejectsAnUnavailableDayAndAWindowAcrossAnAvailabilityGap() {
        assertNull(bookingWindow("2026-12-06", "09:00", "10:00", saturdayHours, now))
        assertNull(bookingWindow("2026-12-05", "11:00", "14:00", saturdayHours, now))
    }

    @Test fun rejectsDatesAndTimesThatCannotBeBooked() {
        assertNull(bookingWindow("2026-02-30", "09:00", "10:00", saturdayHours, now))
        assertNull(bookingWindow("2026-11-28", "09:00", "10:00", saturdayHours, now))
        assertNull(bookingWindow("2026-12-05", "09:30", "09:00", saturdayHours, now))
        assertNull(bookingWindow("2026-12-05", "09:00", "12:00", emptyList(), now))
    }

    @Test fun resolvesValidDateWeekdaysAndRejectsInvalidDates() {
        assertEquals("SATURDAY", bookingDateWeekday("2026-12-05"))
        assertEquals("SUNDAY", bookingDateWeekday("2026-12-06"))
        assertNull(bookingDateWeekday("2026-02-30"))
        assertNull(bookingDateWeekday(""))
    }
}
