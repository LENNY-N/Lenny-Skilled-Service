package org.lenny.project.navigation.appNavigation



import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import org.lenny.project.utils.components.LoadingOverlay
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.loading_restoring_session
import lenny.shared.generated.resources.logout_loading
import lenny.shared.generated.resources.logout_failed
import lenny.shared.generated.resources.navigation_retry
import lenny.shared.generated.resources.session_setup_check_failed
import lenny.shared.generated.resources.session_setup_retry

data class PushChatDestination(val accountId: String, val conversationId: String)

@Composable
fun AppNavigation(
    viewModel: AppNavigationViewModel = koinViewModel(),
    pushChat: PushChatDestination? = null,
    onPushChatConsumed: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {

        AppNavigationUiState.Loading -> {
            LoadingOverlay(
                isLoading = true,
                modifier = Modifier.fillMaxSize(),
                message = stringResource(Res.string.loading_restoring_session)
            ) {
//                SplashScreen()
            }
        }

        AppNavigationUiState.LoggingOut -> {
            LoadingOverlay(
                isLoading = true,
                modifier = Modifier.fillMaxSize(),
                message = stringResource(Res.string.logout_loading)
            ) {
                SplashScreen()
            }
        }

        is AppNavigationUiState.Unauthenticated -> {
            if (state.showOnboarding) {
                OnboardingScreen(
                    onFinished = viewModel::onOnboardingFinished,
                    onSignIn = viewModel::onOnboardingSignIn
                )
            } else {
                AuthNavigation(
                    navigateOut = viewModel::onAuthenticated,
                    startInLogin = state.startInLogin
                )
            }
        }
        is AppNavigationUiState.Authenticated -> {
            Column(Modifier.fillMaxSize()) {
                if (state.setupCheckFailed) {
                    Text(stringResource(Res.string.session_setup_check_failed), Modifier.padding(horizontal = 16.dp))
                    TextButton(onClick = viewModel::retrySetupCheck) {
                        Text(stringResource(Res.string.session_setup_retry))
                    }
                }
                val isHome = state.startDestination in setOf(
                    HomeStartDestination.CUSTOMER_HOME,
                    HomeStartDestination.PROVIDER_HOME
                )

                LaunchedEffect(state.accountId, pushChat) {
                    if (pushChat != null && pushChat.accountId != state.accountId) onPushChatConsumed()
                }

                key(state.accountId, state.role, isHome)   {
                    print("Start Destination ${state.startDestination}")
                    HomeNavigation(
                        startDestination = state.startDestination,
                        onLogout = viewModel::onLogout,
                        onSetupComplete = viewModel::resolveDestination,
                        modifier = Modifier.weight(1f),
                        pushConversationId = pushChat?.takeIf { isHome && it.accountId == state.accountId }?.conversationId,
                        onPushChatConsumed = onPushChatConsumed,
                    )
                }
            }
        }

        is AppNavigationUiState.Error -> {
            NavigationErrorScreen(
                message = if (state.retryLogout) stringResource(Res.string.logout_failed) else state.message,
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
            Text(stringResource(Res.string.navigation_retry))
        }
    }
}
