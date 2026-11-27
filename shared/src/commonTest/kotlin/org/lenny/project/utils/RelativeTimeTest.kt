package org.lenny.project.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class RelativeTimeTest {
    private val now = Instant.parse("2026-11-26T12:00:00Z")

    @Test
    fun parsesIsoTimestampsWithOffsetsSpacesAndFractionalSeconds() {
        assertEquals(
            Instant.parse("2026-11-26T11:30:00Z"),
            parseIsoTimestampOrNull("2026-11-26T11:30:00Z")
        )
        assertEquals(
            Instant.parse("2026-11-26T11:30:00.123456Z"),
            parseIsoTimestampOrNull("2026-11-26T14:30:00.123456+03:00")
        )
        assertEquals(
            Instant.parse("2026-11-26T11:30:00Z"),
            parseIsoTimestampOrNull("2026-11-26 11:30:00")
        )
        assertNull(parseIsoTimestampOrNull("2026-11-26"))
        assertNull(parseIsoTimestampOrNull("2h ago"))
        assertNull(parseIsoTimestampOrNull("   "))
    }

    @Test
    fun computesRelativeBucketsAcrossSecondsMinutesHoursDaysWeeksMonthsYears() {
        assertEquals(RelativeTimeValue.JustNow, relativeTimeValue("2026-11-26T12:00:05Z", now))
        assertEquals(RelativeTimeValue.JustNow, relativeTimeValue("2026-11-26T11:59:15Z", now))
        assertEquals(RelativeTimeValue.MinutesAgo(1), relativeTimeValue("2026-11-26T11:59:00Z", now))
        assertEquals(RelativeTimeValue.MinutesAgo(30), relativeTimeValue("2026-11-26T11:30:00Z", now))
        assertEquals(RelativeTimeValue.HoursAgo(2), relativeTimeValue("2026-11-26T10:00:00Z", now))
        assertEquals(RelativeTimeValue.DaysAgo(1), relativeTimeValue("2026-11-25T12:00:00Z", now))
        assertEquals(RelativeTimeValue.WeeksAgo(2), relativeTimeValue("2026-11-12T12:00:00Z", now))
        assertEquals(RelativeTimeValue.MonthsAgo(2), relativeTimeValue("2026-09-20T12:00:00Z", now))
        assertEquals(RelativeTimeValue.YearsAgo(1), relativeTimeValue("2025-11-20T12:00:00Z", now))
    }

    @Test
    fun schedulesNextRefreshAtBucketBoundaries() {
        val thirtySecondsAgo = Instant.parse("2026-11-26T11:59:30Z")
        assertEquals(30_050L, nextRelativeTimeUpdateDelayMs(thirtySecondsAgo, now))

        val tenMinutesAndFifteenSecondsAgo = Instant.parse("2026-11-26T11:49:45Z")
        assertEquals(45_050L, nextRelativeTimeUpdateDelayMs(tenMinutesAndFifteenSecondsAgo, now))

        val twoHoursAndTwentyMinutesAgo = Instant.parse("2026-11-26T09:40:00Z")
        assertEquals(2_400_050L, nextRelativeTimeUpdateDelayMs(twoHoursAndTwentyMinutesAgo, now))
    }

    @Test
    fun parsesClockTimePartsFor24HourStrings() {
        assertEquals(8 to "00", parseClockTimeParts("08:00:00"))
        assertEquals(14 to "30", parseClockTimeParts("14:30"))
        assertEquals(0 to "05", parseClockTimeParts("00:05:00"))
        assertNull(parseClockTimeParts("2026-12-05"))
        assertNull(parseClockTimeParts("25:00"))
        assertNull(parseClockTimeParts("Flexible"))
    }

    @Test
    fun formatsIsoDatesWithShortMonthAndConditionalYear() {
        assertEquals("Nov 26", formatIsoDateForDisplay("2026-11-26", currentYear = 2026))
        assertEquals("Oct 8", formatIsoDateForDisplay("2026-10-08", currentYear = 2026))
        assertEquals("Oct 20, 2025", formatIsoDateForDisplay("2025-10-20", currentYear = 2026))
        assertEquals("Jan 5, 2027", formatIsoDateForDisplay("2027-01-05", currentYear = 2026))
        assertNull(formatIsoDateForDisplay("Tomorrow", currentYear = 2026))
        assertNull(formatIsoDateForDisplay("2026-13-01", currentYear = 2026))
    }
}
