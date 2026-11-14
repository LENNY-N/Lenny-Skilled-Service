package org.lenny.project.navigation.appNavigation



import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.HomeNavigation
import org.lenny.project.navigation.authNavigation.AuthNavigation
import org.lenny.project.onboarding.OnboardingScreen
import org.lenny.project.onboarding.SplashScreen

@Composable
fun AppNavigation(
    viewModel: AppNavigationViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {

        AppNavigationUiState.Loading -> {
            SplashScreen()
        }

        is AppNavigationUiState.Unauthenticated -> {
            if (state.showOnboarding) {
                OnboardingScreen(
                    onFinished = viewModel::onOnboardingFinished
                )
            } else {
                AuthNavigation(
                    navigateOut = viewModel::onAuthenticated
                )
            }
        }
        is AppNavigationUiState.Authenticated -> {
            key(state.accountId, state.role) {
                HomeNavigation(
                    startDestination = state.startDestination,
                    onLogout = viewModel::onLogout,
                    onSetupComplete = viewModel::resolveDestination
                )
            }
        }

        is AppNavigationUiState.Error -> {
            NavigationErrorScreen(
                message = state.message,
                onRetry = viewModel::retry
            )
        }
    }
}

@Composable
private fun NavigationErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(
            16.dp,
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = message)

        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}