package org.lenny.project.utils

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import org.lenny.project.jobs.domain.model.customerDialerUrl
import org.lenny.project.jobs.domain.model.isGoogleMapsLink

@Composable
actual fun rememberBookingLinkLauncher(): (String) -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        { value ->
            runCatching {
                val isPhone = value.startsWith("tel:") && customerDialerUrl(value.removePrefix("tel:")) == value
                require(isPhone || isGoogleMapsLink(value))
                val intent = Intent(if (isPhone) Intent.ACTION_DIAL else Intent.ACTION_VIEW, Uri.parse(value))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }
}
