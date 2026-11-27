@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.lenny.project.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.lenny.project.jobs.domain.model.customerDialerUrl
import org.lenny.project.jobs.domain.model.isGoogleMapsLink
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
actual fun rememberBookingLinkLauncher(): (String) -> Boolean = remember {
    { value ->
        val isPhone = value.startsWith("tel:") && customerDialerUrl(value.removePrefix("tel:")) == value
        val url = NSURL.URLWithString(value)
        (if ((isPhone || isGoogleMapsLink(value)) && url != null) {
            UIApplication.sharedApplication.openURL(url,
                options = emptyMap<Any?,Any>(),
                completionHandler = {
                        success->
                }
            )
        } else false) as Boolean
    }
}
