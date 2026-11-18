package org.lenny.project.auth.presentation.verification

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_change
import lenny.shared.generated.resources.auth_didn_t_receive_the_code
import lenny.shared.generated.resources.auth_enter_the_verification_code_sent_to_your_phone
import lenny.shared.generated.resources.auth_phone_icon
import lenny.shared.generated.resources.auth_resend_code
import lenny.shared.generated.resources.auth_resend_code_0_value
import lenny.shared.generated.resources.auth_sms_sent_to
import lenny.shared.generated.resources.auth_verify
import lenny.shared.generated.resources.auth_verify_code
import lenny.shared.generated.resources.auth_verify_your_phone_number
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.phone_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.AuthLayout
import org.lenny.project.auth.CardShape
import org.lenny.project.auth.ErrorMessage
import org.lenny.project.auth.maskPhoneNumber
import org.lenny.project.auth.OtpInput
import org.lenny.project.auth.PrimaryButton
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray
import org.lenny.project.auth.presentation.phone.PhoneAuthState
import org.lenny.project.auth.presentation.phone.phoneAuthErrorMessage
import org.lenny.project.auth.domain.model.PhoneAuthError
import lenny.shared.generated.resources.phone_verifying_code
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.saveable.rememberSaveable


@Composable
fun VerifyCodeScreen(
    phoneNumber: String,
    onBack: () -> Unit,
    onChangeNumber: () -> Unit,
    onVerified: () -> Unit,
    onResendCode: () -> Unit = {},
    onVerifyCode: (String) -> Boolean = { false },
    onPhoneCall: () -> Unit = {}
) {
    var otp by rememberSaveable(phoneNumber) { mutableStateOf("") }
    var secondsRemaining by rememberSaveable(phoneNumber) { mutableIntStateOf(45) }
    var showError by rememberSaveable(phoneNumber) { mutableStateOf(false) }

    LaunchedEffect(secondsRemaining) {
        if (secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining--
        }
    }

    VerifyCodeContent(
        state = PhoneAuthState(
            phone = phoneNumber.removePrefix("+251"), code = otp, resendSeconds = secondsRemaining,
            error = if (showError) PhoneAuthError.INVALID_CODE else null
        ),
        onBack = onBack,
        onChangeNumber = onChangeNumber,
        onCodeChanged = {
            otp = it
            showError = false
        },
        onResendCode = {
            onResendCode()
            otp = ""
            secondsRemaining = 45
            showError = false
        },
        onVerify = { if (otp.length == 6 && onVerifyCode(otp)) onVerified() else showError = true }
    )
}

@Composable
fun VerifyCodeContent(
    state: PhoneAuthState,
    onBack: () -> Unit,
    onChangeNumber: () -> Unit,
    onCodeChanged: (String) -> Unit,
    onResendCode: () -> Unit,
    onVerify: () -> Unit
) {
    val secondsRemaining = state.resendSeconds

    AuthLayout(
        title = stringResource(Res.string.auth_verify_code),
        heading = stringResource(Res.string.auth_verify_your_phone_number),
        description = stringResource(Res.string.auth_enter_the_verification_code_sent_to_your_phone),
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
            Icon(painter = painterResource(Res.drawable.phone_icon),stringResource(Res.string.auth_phone_icon), modifier = Modifier.size(48.dp), tint = Color.Unspecified)

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.auth_sms_sent_to),
                    color = text_gray,
                    fontSize = 10.sp
                )

                Text(
                    text = maskPhoneNumber(state.fullPhoneNumber),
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
                modifier = Modifier.clickable(enabled = !state.isLocked, onClick = onChangeNumber)
            )
        }



        Spacer(Modifier.height(18.dp))

        OtpInput(
            code = state.code,
            onCodeChange = onCodeChanged,
            enabled = !state.isLocked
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
                    stringResource(Res.string.auth_resend_code_0_value, secondsRemaining.toString().padStart(2, '0'))
                } else {
                    stringResource(Res.string.auth_resend_code)
                },
                color = if (secondsRemaining > 0) secondaryText else primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(
                    enabled = secondsRemaining == 0 && !state.isLocked,
                    onClick = onResendCode
                )
            )
        }

        val error = state.error ?: if (state.isExpired) PhoneAuthError.EXPIRED_CODE else null
        if (error != null) {
            Spacer(Modifier.height(12.dp))

            ErrorMessage(phoneAuthErrorMessage(error))
        }

        Spacer(Modifier.height(32.dp))

        if (state.isLoading) {
            CircularProgressIndicator(Modifier.size(24.dp))
            Spacer(Modifier.height(12.dp))
        }

        PrimaryButton(
            title = stringResource(if (state.isLoading) Res.string.phone_verifying_code else Res.string.auth_verify),
            onClick = onVerify,
            enabled = !state.isLocked && !state.isExpired
        )

        Spacer(Modifier.height(18.dp))



    }
}
