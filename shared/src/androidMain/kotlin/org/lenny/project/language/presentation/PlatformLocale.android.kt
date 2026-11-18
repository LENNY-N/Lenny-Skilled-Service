package org.lenny.project.language.presentation

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
actual fun ProvidePlatformLocale(language: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val current = LocalConfiguration.current
    val configuration = remember(current, language) {
        val locale = Locale.forLanguageTag(language)
        Locale.setDefault(locale)
        Configuration(current).apply { setLocale(locale) }
    }
    // Keep the Activity in the wrapper chain for credentials and native pickers.
    val localizedContext = remember(context, configuration) {
        ContextThemeWrapper(context, context.theme).apply { applyOverrideConfiguration(configuration) }
    }
    CompositionLocalProvider(
        LocalConfiguration provides configuration,
        LocalContext provides localizedContext,
        content = content
    )
}
