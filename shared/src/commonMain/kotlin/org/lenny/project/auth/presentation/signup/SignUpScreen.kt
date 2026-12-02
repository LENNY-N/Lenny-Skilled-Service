package org.lenny.project.auth.presentation.signup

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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.signup_confirm_label
import lenny.shared.generated.resources.signup_confirm_placeholder
import lenny.shared.generated.resources.signup_contact_registered
import lenny.shared.generated.resources.signup_create_account
import lenny.shared.generated.resources.signup_creating_account
import lenny.shared.generated.resources.signup_description
import lenny.shared.generated.resources.signup_email_error
import lenny.shared.generated.resources.signup_email_label
import lenny.shared.generated.resources.signup_email_placeholder
import lenny.shared.generated.resources.signup_have_account
import lenny.shared.generated.resources.signup_heading
import lenny.shared.generated.resources.signup_invalid_input
import lenny.shared.generated.resources.signup_login
import lenny.shared.generated.resources.signup_network_error
import lenny.shared.generated.resources.signup_password_label
import lenny.shared.generated.resources.signup_password_mismatch
import lenny.shared.generated.resources.signup_password_placeholder
import lenny.shared.generated.resources.signup_password_requirement
import lenny.shared.generated.resources.signup_title
import lenny.shared.generated.resources.signup_unexpected_error
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.AuthFooter
import org.lenny.project.auth.AuthLayout
import org.lenny.project.auth.AuthTextField
import org.lenny.project.auth.ErrorMessage
import org.lenny.project.auth.FieldLabel
import org.lenny.project.auth.PrimaryButton
import org.lenny.project.auth.UserRole
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.text_gray

@Composable
fun SignUpScreen(
    userRole: UserRole,
    onBackClicked: () -> Unit,
    viewModel: SignUpViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigate by rememberUpdatedState(LocalSignUpNavigator.current)
    LaunchedEffect(viewModel, state.navigation) {
        if (state.navigation != null) viewModel.takeNavigation()?.let(navigate)
    }

    val isBusy = state.isInteractionLocked
    val showMismatch = !state.passwordsMatch && (state.showErrors || state.confirmPassword.isNotEmpty())

    AuthLayout(
        title = stringResource(Res.string.signup_title),
        heading = stringResource(Res.string.signup_heading),
        description = stringResource(Res.string.signup_description),
        onBack = onBackClicked
    ) {
        FieldLabel(stringResource(Res.string.signup_email_label))
        AuthTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChanged,
            placeholder = stringResource(Res.string.signup_email_placeholder),
            icon = Res.drawable.email_icon,
            keyboardType = KeyboardType.Email,
            isError = state.showErrors && !state.isEmailValid,
            enabled = !isBusy
        )
        if (state.showErrors && !state.isEmailValid) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.signup_email_error),
                color = errorRed,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(20.dp))
        FieldLabel(stringResource(Res.string.signup_password_label))
        AuthTextField(
            value = state.password,
            onValueChange = viewModel::onPasswordChanged,
            placeholder = stringResource(Res.string.signup_password_placeholder),
            icon = Res.drawable.password_icon,
            isPassword = true,
            isError = state.showErrors && !state.isPasswordValid,
            enabled = !isBusy
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = stringResource(Res.string.signup_password_requirement),
            color = if (state.showErrors && !state.isPasswordValid) errorRed else text_gray,
            fontSize = 10.sp
        )

        Spacer(Modifier.height(18.dp))
        FieldLabel(
            label = stringResource(Res.string.signup_confirm_label),
            trailing = if (showMismatch) stringResource(Res.string.signup_password_mismatch) else null
        )
        AuthTextField(
            value = state.confirmPassword,
            onValueChange = viewModel::onConfirmPasswordChanged,
            placeholder = stringResource(Res.string.signup_confirm_placeholder),
            icon = Res.drawable.password_icon,
            isPassword = true,
            isError = showMismatch,
            enabled = !isBusy
        )

        val failureMessage = when (state.failure) {
            SignUpResult.Failure.INVALID_INPUT ->
                if (state.showErrors) null else Res.string.signup_invalid_input
            SignUpResult.Failure.CONTACT_ALREADY_REGISTERED -> Res.string.signup_contact_registered
            SignUpResult.Failure.NETWORK_FAILURE -> Res.string.signup_network_error
            SignUpResult.Failure.UNEXPECTED_ERROR -> Res.string.signup_unexpected_error
            null -> null
        }
        if (failureMessage != null) {
            Spacer(Modifier.height(9.dp))
            ErrorMessage(stringResource(failureMessage))
        }

        Spacer(Modifier.height(22.dp))
        PrimaryButton(
            title = stringResource(
                if (state.isSubmitting) Res.string.signup_creating_account else Res.string.signup_create_account
            ),
            onClick = { viewModel.onSignUpClicked(userRole) },
            enabled = !isBusy,
            isLoading = state.isSubmitting
        )

        Spacer(Modifier.height(26.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.signup_have_account),
                fontSize = 12.sp,
                color = text_gray
            )
            Text(
                text = stringResource(Res.string.signup_login),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
                modifier = Modifier.clickable(enabled = !isBusy, onClick = viewModel::onLoginClicked)
            )
        }
        AuthFooter()
    }
}
