package org.lenny.project.messaging

import java.util.Locale
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import org.lenny.project.messaging.presentation.formatMessageClockTime

class MessageTimeTest {
    @Test fun usesDeviceTimezoneIncludingDayRolloverAndDaylightSaving() {
        val originalZone = TimeZone.getDefault()
        val originalLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            TimeZone.setDefault(TimeZone.getTimeZone("Africa/Addis_Ababa"))
            assertEquals("2:05 AM", formatMessageClockTime(Instant.parse("2026-11-30T23:05:00Z")))
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            assertEquals("8:05 AM", formatMessageClockTime(Instant.parse("2026-07-01T12:05:00Z")))
            assertEquals("7:05 AM", formatMessageClockTime(Instant.parse("2026-12-01T12:05:00Z")))
            assertEquals("", formatMessageClockTime(Instant.DISTANT_PAST))
        } finally {
            TimeZone.setDefault(originalZone)
            Locale.setDefault(originalLocale)
        }
    }
}
