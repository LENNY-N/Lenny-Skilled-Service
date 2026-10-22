package org.lenny.project

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import org.lenny.project.auth.AuthFlowExample
import org.lenny.project.onboarding.OnboardingScreen
import org.lenny.project.onboarding.SplashScreen

@Composable
@Preview
fun App() {
    var showSplash by remember { mutableStateOf(false) }

    MaterialTheme {
//        if (showSplash) {
//            SplashScreen()
//        } else {
//            OnboardingScreen(
//                onFinished = {
//                    // Navigate to authentication
//                }
//            )
//        }
        AuthFlowExample()
    }
}
