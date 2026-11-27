package org.lenny.project.utils

import androidx.compose.runtime.Composable

/** Opens Google Maps/browser or the system dialer. Returns false when opening fails. */
@Composable
expect fun rememberBookingLinkLauncher(): (String) -> Boolean
