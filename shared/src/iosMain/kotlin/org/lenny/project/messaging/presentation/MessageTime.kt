package org.lenny.project.messaging.presentation

import kotlin.time.Instant
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
internal actual fun formatLocalMessageTime(instant: Instant): String =
    NSDateFormatter().apply {
        timeZone = NSTimeZone.localTimeZone
        dateFormat = "h:mm a"
    }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(instant.toEpochMilliseconds() / 1000.0))
