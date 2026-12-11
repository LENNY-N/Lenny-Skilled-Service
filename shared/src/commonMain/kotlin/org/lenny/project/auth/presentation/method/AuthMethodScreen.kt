package org.lenny.project.auth.presentation.method





import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.*
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.presentation.login.LoginViewModel
import org.lenny.project.auth.presentation.login.LoginNavigation
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import org.lenny.project.auth.presentation.signup.SignUpNavigation
import org.lenny.project.auth.presentation.google.*
import org.lenny.project.auth.domain.model.AccountRole
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.google_icon
import lenny.shared.generated.resources.mail_icon
import lenny.shared.generated.resources.phone_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.components.AuthDivider
import org.lenny.project.auth.components.AuthFooter
import org.lenny.project.auth.components.AuthHeader
import org.lenny.project.auth.components.AuthMethodItem
import org.lenny.project.theme.background
import org.lenny.project.utils.TopBar


enum class AuthMode {
    SIGN_UP,
    LOGIN
}

@Composable
fun AuthMethodScreen(
    mode: AuthMode,
    onGoogleClick: () -> Unit,
    onEmailClick: () -> Unit,
    onPhoneClick: () -> Unit,
    onSwitchMode: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
    googleError: GoogleSignInError? = null,
    onDismissError: () -> Unit = {}
) {
    val isSignUp = mode == AuthMode.SIGN_UP

    val title = if (isSignUp) stringResource(Res.string.signup_title) else stringResource(Res.string.login_title)

    val heading = if (isSignUp)
        stringResource(Res.string.signup_heading)
    else
        stringResource(Res.string.auth_welcome_back)

    val subtitle = if (isSignUp)
        stringResource(Res.string.auth_choose_how_you_would_like_to_sign_up_and_start_nbooking_vetted_services)
    else
        stringResource(Res.string.auth_choose_how_you_would_like_to_sign_in_to_your_nverified_account)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
    ) {
        TopBar(
            title = title,
            onBack = { if (!isBusy) onBack() }
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-25).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthHeader(
                title = heading,
                subtitle = subtitle
            )

            Spacer(Modifier.height(30.dp))

            AuthMethodItem(
                title = stringResource(if (isBusy) Res.string.google_progress else Res.string.google_continue),
                symbol = Res.drawable.google_icon,
                isGoogle = true,
                onClick = onGoogleClick,
                enabled = !isBusy,
                isLoading = isBusy
            )

            googleError?.let { error ->
                Text(stringResource(when (error) {
                    GoogleSignInError.NOT_CONFIGURED -> Res.string.google_not_configured
                    GoogleSignInError.NO_ACCOUNT -> Res.string.google_no_account
                    GoogleSignInError.MISSING_TOKEN -> Res.string.google_missing_token
                    GoogleSignInError.NETWORK -> Res.string.google_network_error
                    GoogleSignInError.ACCOUNT_NOT_FOUND -> Res.string.google_account_not_found
                    GoogleSignInError.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL ->
                        Res.string.google_account_exists_with_email
                    GoogleSignInError.BACKEND -> Res.string.google_backend_error
                    GoogleSignInError.SDK_FAILURE -> Res.string.google_sdk_error
                }), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onDismissError) { Text(stringResource(Res.string.google_dismiss)) }
            }

            Spacer(Modifier.height(18.dp))

            AuthDivider()

            Spacer(Modifier.height(18.dp))

            AuthMethodItem(
                title = if (isSignUp)
                    stringResource(Res.string.auth_sign_up_with_email)
                else
                    stringResource(Res.string.auth_sign_in_with_email),
                symbol = Res.drawable.mail_icon,
                onClick = onEmailClick,
                enabled = !isBusy
            )

            Spacer(Modifier.height(10.dp))

            AuthMethodItem(
                title = if (isSignUp)
                    stringResource(Res.string.auth_sign_up_with_phone_number)
                else
                    stringResource(Res.string.auth_sign_in_with_phone_number),
                symbol = Res.drawable.phone_icon,
                onClick = onPhoneClick,
                enabled = !isBusy
            )
        }

        AuthFooter(
            prefix = if (isSignUp)
                stringResource(Res.string.signup_have_account)
            else
                stringResource(Res.string.auth_don_t_have_an_account),
            action = if (isSignUp)
                stringResource(Res.string.login_title)
            else
                stringResource(Res.string.login_create_account),
            onClick = { if (!isBusy) onSwitchMode() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 28.dp)
        )
    }
}

@Composable
fun GoogleAuthMethodScreen(
    mode: AuthMode,
    role: AccountRole?,
    onAuthenticated: () -> Unit,
    onEmailClick: () -> Unit,
    onPhoneClick: () -> Unit,
    onSwitchMode: () -> Unit,
    onBack: () -> Unit
) {
    if (mode == AuthMode.LOGIN) {
        val vm: LoginViewModel = koinViewModel()
        val state by vm.state.collectAsStateWithLifecycle()
        val launcher = rememberGoogleSignInLauncher(
            onIdToken = { vm.onGoogleEvent(GoogleSignInEvent.IdTokenReceived(it)) },
            onCancelled = { vm.onGoogleEvent(GoogleSignInEvent.Cancelled) },
            onError = { vm.onGoogleEvent(GoogleSignInEvent.Failed(it)) }
        )
        LaunchedEffect(state.navigation) {
            if (state.navigation is LoginNavigation.Success) {
                vm.takeNavigation()
                onAuthenticated()
            }
        }
        AuthMethodScreen(mode, { if (vm.onGoogleEvent(GoogleSignInEvent.Clicked)) launcher() }, onEmailClick,
            onPhoneClick, onSwitchMode, onBack, isBusy = state.isInteractionLocked,
            googleError = state.googleError, onDismissError = { vm.onGoogleEvent(GoogleSignInEvent.ErrorDismissed) })
    } else {
        val vm: SignUpViewModel = koinViewModel()
        val state by vm.state.collectAsStateWithLifecycle()
        val launcher = rememberGoogleSignInLauncher(
            onIdToken = { vm.onGoogleEvent(GoogleSignInEvent.IdTokenReceived(it, role)) },
            onCancelled = { vm.onGoogleEvent(GoogleSignInEvent.Cancelled) },
            onError = { vm.onGoogleEvent(GoogleSignInEvent.Failed(it)) }
        )
        LaunchedEffect(state.navigation) {
            if (state.navigation is SignUpNavigation.Registered) {
                vm.takeNavigation()
                onAuthenticated()
            }
        }
        AuthMethodScreen(mode, { if (vm.onGoogleEvent(GoogleSignInEvent.Clicked)) launcher() }, onEmailClick,
            onPhoneClick, onSwitchMode, onBack, isBusy = state.isInteractionLocked,
            googleError = state.googleError, onDismissError = { vm.onGoogleEvent(GoogleSignInEvent.ErrorDismissed) })
    }
}
