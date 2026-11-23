package org.lenny.project.auth.presentation.verification

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.auth_change
import lenny.shared.generated.resources.auth_continue
import lenny.shared.generated.resources.auth_didn_t_receive_the_code
import lenny.shared.generated.resources.auth_email_icon
import lenny.shared.generated.resources.auth_email_code_requested
import lenny.shared.generated.resources.auth_email_network_error
import lenny.shared.generated.resources.auth_email_rate_limited
import lenny.shared.generated.resources.auth_email_resend_countdown
import lenny.shared.generated.resources.auth_email_session_save_failed
import lenny.shared.generated.resources.auth_email_session_saving
import lenny.shared.generated.resources.auth_email_verification_unavailable
import lenny.shared.generated.resources.auth_email_verified_message
import lenny.shared.generated.resources.auth_email_verified_title
import lenny.shared.generated.resources.auth_enter_the_verification_code_sent_to_your_email
import lenny.shared.generated.resources.auth_invalid_verification_code_please_try_again
import lenny.shared.generated.resources.auth_otp_sent_to
import lenny.shared.generated.resources.auth_resend_code
import lenny.shared.generated.resources.auth_verify
import lenny.shared.generated.resources.auth_verify_code
import lenny.shared.generated.resources.auth_verify_your_email
import lenny.shared.generated.resources.mail_icon
import lenny.shared.generated.resources.phone_verifying_code
import lenny.shared.generated.resources.phone_sending_code
import lenny.shared.generated.resources.right_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.AuthLayout
import org.lenny.project.auth.CardShape
import org.lenny.project.auth.ErrorMessage
import org.lenny.project.auth.OtpInput
import org.lenny.project.auth.PrimaryButton
import org.lenny.project.auth.domain.model.EmailVerificationError
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray

@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun VerifyEmailCodeScreen(
    email: String,
    viewModel: SignUpViewModel,
    onBack: () -> Unit,
    onChangeEmail: () -> Unit,
    onVerified: () -> Unit,
    onMissingRegistration: () -> Unit
) {
    val signUp by viewModel.state.collectAsStateWithLifecycle()
    val currentOnVerified by rememberUpdatedState(onVerified)
    val currentOnMissingRegistration by rememberUpdatedState(onMissingRegistration)

    LaunchedEffect(viewModel, email) {
        if (viewModel.state.value.emailVerification?.email != email) {
            currentOnMissingRegistration()
        } else {
            viewModel.emailVerificationCompleted.collect { currentOnVerified() }
        }
    }

    val state = signUp.emailVerification?.takeIf { it.email == email } ?: return
    val leave: (() -> Unit) -> Unit = { navigate ->
        if (!state.isLoading && !state.showSuccessDialog) {
            viewModel.onEmailVerificationEvent(VerifyEmailUiEvent.Cancel)
            navigate()
        }
    }
    BackHandler { leave(onBack) }
    VerifyEmailCodeContent(
        state = state,
        onBack = { leave(onBack) },
        onChangeEmail = { leave(onChangeEmail) },
        onEvent = viewModel::onEmailVerificationEvent
    )
}

@Composable
fun VerifyEmailCodeContent(
    state: VerifyEmailUiState,
    onBack: () -> Unit,
    onChangeEmail: () -> Unit,
    onEvent: (VerifyEmailUiEvent) -> Unit
) {
    val secondsRemaining = state.secondsRemaining

    AuthLayout(
        title = stringResource(Res.string.auth_verify_code),
        heading = stringResource(Res.string.auth_verify_your_email),
        description = stringResource(Res.string.auth_enter_the_verification_code_sent_to_your_email),
        onBack = onBack
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(softSurface)
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.mail_icon),
                contentDescription = stringResource(Res.string.auth_email_icon),
                modifier = Modifier.size(48.dp),
                tint = Color.Unspecified
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.auth_otp_sent_to),
                    color = text_gray,
                    fontSize = 10.sp
                )

                Text(
                    text = state.email,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    fontSize = 14.sp
                )
            }

            Text(
                text = stringResource(Res.string.auth_change),
                color = primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                modifier = Modifier.clickable(enabled = !state.isLoading && !state.showSuccessDialog, onClick = onChangeEmail)
            )
        }

        Spacer(Modifier.height(18.dp))

        OtpInput(
            code = state.code,
            onCodeChange = { onEvent(VerifyEmailUiEvent.CodeChanged(it)) },
            enabled = !state.isLoading && !state.showSuccessDialog
        )

        Spacer(Modifier.height(17.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.auth_didn_t_receive_the_code),
                color = text_gray,
                fontSize = 11.sp
            )

            Text(
                text = if (secondsRemaining > 0) {
                    stringResource(
                        Res.string.auth_email_resend_countdown,
                        "${secondsRemaining / 60}:${(secondsRemaining % 60).toString().padStart(2, '0')}"
                    )
                } else {
                    stringResource(Res.string.auth_resend_code)
                },
                color = if (secondsRemaining > 0) secondaryText else primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(
                    enabled = state.canResend,
                    onClick = { onEvent(VerifyEmailUiEvent.ResendCode) }
                )
            )
        }

        val errorMessage = when (state.error) {
            EmailVerificationError.INVALID_CODE -> Res.string.auth_invalid_verification_code_please_try_again
            EmailVerificationError.RATE_LIMITED -> Res.string.auth_email_rate_limited
            EmailVerificationError.NETWORK -> Res.string.auth_email_network_error
            EmailVerificationError.UNAVAILABLE -> Res.string.auth_email_verification_unavailable
            null -> null
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(12.dp))
            ErrorMessage(stringResource(errorMessage))
        } else if (state.codeRequested) {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(Res.string.auth_email_code_requested), color = secondaryText, fontSize = 12.sp)
        }

        Spacer(Modifier.height(32.dp))

        if (state.isLoading && !state.showSuccessDialog) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(12.dp))
        }

        PrimaryButton(
            title = stringResource(
                when (state.operation) {
                    VerifyEmailOperation.VERIFYING -> Res.string.phone_verifying_code
                    VerifyEmailOperation.RESENDING -> Res.string.phone_sending_code
                    else -> Res.string.auth_verify
                }
            ),
            onClick = { onEvent(VerifyEmailUiEvent.Verify) },
            enabled = state.canVerify
        )

        Spacer(Modifier.height(18.dp))
    }

    if (state.showSuccessDialog) {
        EmailVerifiedDialog(
            onContinue = { onEvent(VerifyEmailUiEvent.Continue) },
            isSaving = state.operation == VerifyEmailOperation.SAVING_SESSION,
            saveFailed = state.sessionSaveFailed
        )
    }
}

@Composable
fun EmailVerifiedDialog(
    onContinue: () -> Unit,
    isSaving: Boolean = false,
    saveFailed: Boolean = false
) {
    Dialog(
        onDismissRequest = { /* Require user to click Continue */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(tealTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.right_icon),
                        contentDescription = stringResource(Res.string.auth_email_verified_title),
                        modifier = Modifier.size(36.dp),
                        tint = primary
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = stringResource(Res.string.auth_email_verified_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = text,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = stringResource(Res.string.auth_email_verified_message),
                    fontSize = 13.sp,
                    color = text_gray,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(Modifier.height(24.dp))

                if (saveFailed) {
                    ErrorMessage(stringResource(Res.string.auth_email_session_save_failed))
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryButton(
                    title = stringResource(if (isSaving) Res.string.auth_email_session_saving else Res.string.auth_continue),
                    onClick = onContinue,
                    enabled = !isSaving
                )
            }
        }
    }
}
