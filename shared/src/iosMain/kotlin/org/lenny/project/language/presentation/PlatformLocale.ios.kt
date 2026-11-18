package org.lenny.project.language.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

@Composable
actual fun ProvidePlatformLocale(language: String, content: @Composable () -> Unit) {
    remember(language) {
        NSUserDefaults.standardUserDefaults.setObject(listOf(language), forKey = "AppleLanguages")
    }
    content()
}
