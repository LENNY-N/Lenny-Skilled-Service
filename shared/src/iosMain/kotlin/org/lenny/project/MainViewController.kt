package org.lenny.project

import androidx.compose.ui.window.ComposeUIViewController
import org.lenny.project.auth.di.initializeKoin
import platform.Foundation.NSBundle

fun MainViewController() = ComposeUIViewController(configure = {initializeKoin()}) {
    val baseUrl = NSBundle.mainBundle.objectForInfoDictionaryKey("LennyAPIBaseURL") as? String
    App(backendBaseUrl = baseUrl)
}
