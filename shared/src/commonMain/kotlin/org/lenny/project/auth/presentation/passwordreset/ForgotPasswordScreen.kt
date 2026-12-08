package org.lenny.project.auth.presentation.passwordreset

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.login_email_label
import lenny.shared.generated.resources.login_email_placeholder
import lenny.shared.generated.resources.signup_email_error
import lenny.shared.generated.resources.reset_title
import lenny.shared.generated.resources.reset_email_description
import lenny.shared.generated.resources.reset_code_description
import lenny.shared.generated.resources.reset_code_title
import lenny.shared.generated.resources.reset_password_description
import lenny.shared.generated.resources.reset_continue
import lenny.shared.generated.resources.reset_send_code
import lenny.shared.generated.resources.reset_sending
import lenny.shared.generated.resources.reset_code_label
import lenny.shared.generated.resources.reset_code_error
import lenny.shared.generated.resources.reset_new_password
import lenny.shared.generated.resources.reset_password_hint
import lenny.shared.generated.resources.reset_password_error
import lenny.shared.generated.resources.reset_confirm_password
import lenny.shared.generated.resources.reset_confirmation_error
import lenny.shared.generated.resources.reset_action
import lenny.shared.generated.resources.reset_working
import lenny.shared.generated.resources.reset_resend
import lenny.shared.generated.resources.reset_resend_countdown
import lenny.shared.generated.resources.reset_change_email
import lenny.shared.generated.resources.reset_success_title
import lenny.shared.generated.resources.reset_success_description
import lenny.shared.generated.resources.reset_return_login
import lenny.shared.generated.resources.reset_invalid_input
import lenny.shared.generated.resources.reset_invalid_code
import lenny.shared.generated.resources.reset_rate_limited
import lenny.shared.generated.resources.reset_network_error
import lenny.shared.generated.resources.reset_unavailable
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.AuthLayout
import org.lenny.project.auth.AuthTextField
import org.lenny.project.auth.ErrorMessage
import org.lenny.project.auth.FieldLabel
import org.lenny.project.auth.OtpInput
import org.lenny.project.auth.PrimaryButton
import org.lenny.project.auth.domain.model.PasswordResetError
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.text_gray

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ForgotPasswordScreen(
    onReturnToLogin: () -> Unit,
    viewModel: ForgotPasswordViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentReturnToLogin by rememberUpdatedState(onReturnToLogin)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    ForgotPasswordEffect.ReturnToLogin -> currentReturnToLogin()
                }
            }
        }
    }
    BackHandler { viewModel.onEvent(ForgotPasswordUiEvent.Back) }
    ForgotPasswordContent(state = state, onEvent = viewModel::onEvent)
}

@Composable
fun ForgotPasswordContent(
    state: ForgotPasswordUiState,
    onEvent: (ForgotPasswordUiEvent) -> Unit
) {
    AuthLayout(
        title = stringResource(Res.string.reset_title),
        heading = stringResource(when (state.step) {
            PasswordResetStep.EMAIL -> Res.string.reset_title
            PasswordResetStep.OTP -> Res.string.reset_code_title
            PasswordResetStep.RESET -> Res.string.reset_new_password
            PasswordResetStep.SUCCESS -> Res.string.reset_success_title
        }),
        description = when (state.step) {
            PasswordResetStep.EMAIL -> stringResource(Res.string.reset_email_description)
            PasswordResetStep.OTP -> stringResource(Res.string.reset_code_description, state.email)
            PasswordResetStep.RESET -> stringResource(Res.string.reset_password_description)
            PasswordResetStep.SUCCESS -> stringResource(Res.string.reset_success_description)
        },
        onBack = { onEvent(ForgotPasswordUiEvent.Back) }
    ) {
        when (state.step) {
            PasswordResetStep.EMAIL -> {
                FieldLabel(stringResource(Res.string.login_email_label))
                AuthTextField(
                    value = state.email,
                    onValueChange = { onEvent(ForgotPasswordUiEvent.EmailChanged(it)) },
                    placeholder = stringResource(Res.string.login_email_placeholder),
                    icon = Res.drawable.email_icon,
                    isError = state.showValidationErrors && !state.emailValid,
                    keyboardType = KeyboardType.Email,
                    enabled = !state.isLoading
                )
                if (state.showValidationErrors && !state.emailValid) {
                    ErrorMessage(stringResource(Res.string.signup_email_error))
                }
            }
            PasswordResetStep.OTP -> {
                FieldLabel(stringResource(Res.string.reset_code_label))
                OtpInput(
                    code = state.code,
                    onCodeChange = { onEvent(ForgotPasswordUiEvent.CodeChanged(it)) },
                    enabled = !state.isLoading
                )
                if (state.showValidationErrors && !state.codeValid) {
                    ErrorMessage(stringResource(Res.string.reset_code_error))
                }
                TextButton(
                    onClick = { onEvent(ForgotPasswordUiEvent.ResendCode) },
                    enabled = state.canResend
                ) {
                    Text(if (state.resendSeconds > 0) {
                        stringResource(Res.string.reset_resend_countdown, state.resendSeconds)
                    } else stringResource(Res.string.reset_resend))
                }
                TextButton(
                    onClick = { onEvent(ForgotPasswordUiEvent.ChangeEmail) },
                    enabled = !state.isLoading
                ) { Text(stringResource(Res.string.reset_change_email)) }
            }
            PasswordResetStep.RESET -> {
                FieldLabel(stringResource(Res.string.reset_new_password))
                AuthTextField(
                    value = state.password,
                    onValueChange = { onEvent(ForgotPasswordUiEvent.PasswordChanged(it)) },
                    placeholder = stringResource(Res.string.reset_password_hint),
                    icon = Res.drawable.password_icon,
                    isPassword = true,
                    isError = state.showValidationErrors && !state.passwordValid,
                    enabled = !state.isLoading
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = stringResource(Res.string.reset_password_error),
                    color = if (state.showValidationErrors && !state.passwordValid) errorRed else text_gray,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(18.dp))
                FieldLabel(stringResource(Res.string.reset_confirm_password))
                AuthTextField(
                    value = state.confirmation,
                    onValueChange = { onEvent(ForgotPasswordUiEvent.ConfirmationChanged(it)) },
                    placeholder = stringResource(Res.string.reset_confirm_password),
                    icon = Res.drawable.password_icon,
                    isPassword = true,
                    isError = state.showValidationErrors && !state.confirmationValid,
                    enabled = !state.isLoading
                )
                if (state.showValidationErrors && !state.confirmationValid) {
                    ErrorMessage(stringResource(Res.string.reset_confirmation_error))
                }
            }
            PasswordResetStep.SUCCESS -> Unit
        }
        val error = when (state.error) {
            PasswordResetError.INVALID_INPUT -> Res.string.reset_invalid_input
            PasswordResetError.INVALID_CODE -> Res.string.reset_invalid_code
            PasswordResetError.RATE_LIMITED -> Res.string.reset_rate_limited
            PasswordResetError.NETWORK -> Res.string.reset_network_error
            PasswordResetError.UNAVAILABLE -> Res.string.reset_unavailable
            null -> null
        }
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorMessage(stringResource(error))
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            title = stringResource(when {
                state.operation == PasswordResetOperation.SENDING -> Res.string.reset_sending
                state.operation == PasswordResetOperation.RESETTING -> Res.string.reset_working
                state.step == PasswordResetStep.EMAIL -> Res.string.reset_send_code
                state.step == PasswordResetStep.OTP -> Res.string.reset_continue
                state.step == PasswordResetStep.RESET -> Res.string.reset_action
                else -> Res.string.reset_return_login
            }),
            onClick = {
                onEvent(when (state.step) {
                    PasswordResetStep.EMAIL -> ForgotPasswordUiEvent.SendCode
                    PasswordResetStep.OTP -> ForgotPasswordUiEvent.ContinueWithCode
                    PasswordResetStep.RESET -> ForgotPasswordUiEvent.ResetPassword
                    PasswordResetStep.SUCCESS -> ForgotPasswordUiEvent.ReturnToLogin
                })
            },
            enabled = !state.isLoading,
            isLoading = state.isLoading
        )
    }
}
