package org.lenny.project

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration
import org.lenny.project.auth.AuthFlowExample
import org.lenny.project.catalog.ScreenCatalogScreen
import org.lenny.project.catalog.ScreenCategory
import org.lenny.project.navigation.appNavigation.AppNavigation
import org.lenny.project.navigation.appNavigation.PushChatDestination
import org.lenny.project.language.presentation.AppLanguageEnvironment
import org.lenny.project.theme.presentation.AppThemeEnvironment

@Composable
@Preview
private fun AppPreview() {
    App()
}

@Composable
fun App(pushChat: PushChatDestination? = null, onPushChatConsumed: () -> Unit = {}) {
//
    var showCatalog by remember { mutableStateOf(true) }
    AppLanguageEnvironment {
//        ScreenCatalogScreen(
//            onExitCatalog = { showCatalog = false }
//        )
//        if (showCatalog) {
//            ScreenCatalogScreen(
//                onExitCatalog = {
//                    showCatalog = false
//                }
//            )
//        } else {
            AppThemeEnvironment {
                AppNavigation(pushChat = pushChat, onPushChatConsumed = onPushChatConsumed)
            }
//        }

//        if (baseUrl == null) {
//            AuthFlowExample()
//        } else {
//            val module = remember(baseUrl) { signUpModule(baseUrl) }
//            KoinApplication(configuration = koinConfiguration { modules(module) }) {
//                AuthFlowExample(signUpAvailable = true)
//            }
//        }
    }
}

//https://chatgpt.com/share/6af88dd1-42f4-83e9-b811-751b3c321b70
