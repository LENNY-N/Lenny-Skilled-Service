package org.lenny.project.messaging.presentation

import kotlin.time.Instant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal actual fun formatLocalMessageTime(instant: Instant): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(instant.toEpochMilliseconds()))
