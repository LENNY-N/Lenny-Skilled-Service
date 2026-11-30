package org.lenny.project.messaging.presentation

import kotlin.time.Instant

internal expect fun formatLocalMessageTime(instant: Instant): String
