@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package org.lenny.project.auth.presentation.phone

import androidx.compose.runtime.*
import androidx.compose.ui.backhandler.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.presentation.login.LoginViewModel
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import org.lenny.project.auth.presentation.verification.VerifyCodeContent

@Composable
fun PhoneAuthenticationScreen(
    isSignUp: Boolean,
    role: AccountRole?,
    onBack: () -> Unit,
    onAuthenticated: () -> Unit
) {
    if (isSignUp) {
        val viewModel = koinViewModel<SignUpViewModel>()
        PhoneAuthenticationContent(
            viewModel.phoneState, viewModel.phoneAuthenticated, viewModel::onPhoneEvent,
            onBack, onAuthenticated, true, role
        )
    } else {
        val viewModel = koinViewModel<LoginViewModel>()
        PhoneAuthenticationContent(
            viewModel.phoneState, viewModel.phoneAuthenticated, viewModel::onPhoneEvent,
            onBack, onAuthenticated, false, null
        )
    }
}

@Composable
private fun PhoneAuthenticationContent(
    phoneState: StateFlow<PhoneAuthState>,
    authenticated: Flow<Unit>,
    onEvent: (PhoneAuthEvent) -> Unit,
    onBack: () -> Unit,
    onAuthenticated: () -> Unit,
    isSignUp: Boolean,
    role: AccountRole?
) {
    val state by phoneState.collectAsStateWithLifecycle()
    val navigate by rememberUpdatedState(onAuthenticated)
    val lifecycleOwner = LocalLifecycleOwner.current
    BackHandler(enabled = state.challenge != null) { onEvent(PhoneAuthEvent.ChangeNumber) }
    LaunchedEffect(authenticated, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            authenticated.collect { navigate() }
        }
    }
    if (state.challenge == null) {
        PhoneNumberContent(
            state = state,
            onPhoneChanged = { onEvent(PhoneAuthEvent.PhoneChanged(it)) },
            onSendCode = { onEvent(PhoneAuthEvent.SendCode(role)) },
            onBack = onBack,
            isSignUp = isSignUp
        )
    } else {
        VerifyCodeContent(
            state = state,
            onBack = { onEvent(PhoneAuthEvent.ChangeNumber) },
            onChangeNumber = { onEvent(PhoneAuthEvent.ChangeNumber) },
            onCodeChanged = { onEvent(PhoneAuthEvent.CodeChanged(it)) },
            onResendCode = { onEvent(PhoneAuthEvent.Resend) },
            onVerify = { onEvent(PhoneAuthEvent.Verify) }
        )
    }
}
