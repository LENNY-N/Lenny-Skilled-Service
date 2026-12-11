package org.lenny.project.auth.presentation.login

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.login_action
import lenny.shared.generated.resources.login_create_account
import lenny.shared.generated.resources.login_description
import lenny.shared.generated.resources.login_email_label
import lenny.shared.generated.resources.login_email_placeholder
import lenny.shared.generated.resources.login_forgot_password
import lenny.shared.generated.resources.login_heading
import lenny.shared.generated.resources.login_invalid_credentials
import lenny.shared.generated.resources.login_invalid_input
import lenny.shared.generated.resources.login_logging_in
import lenny.shared.generated.resources.login_network_error
import lenny.shared.generated.resources.login_no_account
import lenny.shared.generated.resources.login_password_label
import lenny.shared.generated.resources.login_password_placeholder
import lenny.shared.generated.resources.login_title
import lenny.shared.generated.resources.login_unexpected_error
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.phone_already_registered
import lenny.shared.generated.resources.signup_email_error
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.AuthFooter
import org.lenny.project.auth.AuthLayout
import org.lenny.project.auth.AuthTextField
import org.lenny.project.auth.ErrorMessage
import org.lenny.project.auth.FieldLabel
import org.lenny.project.auth.PrimaryButton
import org.lenny.project.auth.domain.model.LoginResult
import org.lenny.project.auth.domain.validation.isValidEmail
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.text_gray

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit,
    onLoginSuccess: (LoginResult.Success) -> Unit,
    viewModel: LoginViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, state.navigation) {
        when (val nav = viewModel.takeNavigation()) {
            LoginNavigation.CreateAccount -> onCreateAccount()
            LoginNavigation.ForgotPassword -> onForgotPassword()
            is LoginNavigation.Success -> onLoginSuccess(nav.result)
            null -> Unit
        }
    }

    val isBusy = state.isInteractionLocked
    val emailError = state.showValidationErrors && !isValidEmail(state.email)
    val passwordError = state.showValidationErrors && state.password.isBlank()

    AuthLayout(
        title = stringResource(Res.string.login_title),
        heading = stringResource(Res.string.login_heading),
        description = stringResource(Res.string.login_description),
        onBack = onBack
    ) {
        FieldLabel(stringResource(Res.string.login_email_label))

        AuthTextField(
            value = state.email,
            onValueChange = { viewModel.onEvent(LoginEvent.EmailChanged(it)) },
            placeholder = stringResource(Res.string.login_email_placeholder),
            icon = Res.drawable.email_icon,
            keyboardType = KeyboardType.Email,
            isError = emailError,
            enabled = !isBusy
        )

        if (emailError) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.signup_email_error),
                color = errorRed,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(18.dp))

        FieldLabel(
            label = stringResource(Res.string.login_password_label),
            trailing = stringResource(Res.string.login_forgot_password),
            onTrailingClick = {
                if (!isBusy) viewModel.onEvent(LoginEvent.ForgotPasswordClicked)
            }
        )

        AuthTextField(
            value = state.password,
            onValueChange = { viewModel.onEvent(LoginEvent.PasswordChanged(it)) },
            placeholder = stringResource(Res.string.login_password_placeholder),
            icon = Res.drawable.password_icon,
            isPassword = true,
            isError = passwordError,
            enabled = !isBusy
        )

        val failureMessage = when (state.failure) {
            LoginResult.Failure.INVALID_CREDENTIALS,
            LoginResult.Failure.ACCOUNT_NOT_FOUND -> Res.string.login_invalid_credentials
            LoginResult.Failure.INVALID_INPUT -> Res.string.login_invalid_input
            LoginResult.Failure.CONTACT_ALREADY_REGISTERED -> Res.string.phone_already_registered
            LoginResult.Failure.NETWORK_FAILURE -> Res.string.login_network_error
            LoginResult.Failure.UNEXPECTED_ERROR -> Res.string.login_unexpected_error
            null -> null
        }

        if (failureMessage != null) {
            Spacer(Modifier.height(10.dp))
            ErrorMessage(stringResource(failureMessage))
        }

        Spacer(Modifier.height(23.dp))

        PrimaryButton(
            title = stringResource(
                if (state.isSubmitting) Res.string.login_logging_in else Res.string.login_action
            ),
            onClick = { viewModel.onEvent(LoginEvent.Submit) },
            enabled = !isBusy,
            isLoading = state.isSubmitting
        )

        Spacer(Modifier.height(35.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.login_no_account),
                fontSize = 12.sp,
                color = text_gray
            )

            Text(
                text = stringResource(Res.string.login_create_account),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
                modifier = Modifier.clickable(
                    enabled = !isBusy,
                    onClick = { viewModel.onEvent(LoginEvent.CreateAccountClicked) }
                )
            )
        }

        AuthFooter()
    }
}
