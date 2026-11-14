package org.lenny.project.auth.presentation.verification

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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


@Composable
fun VerifyCodeScreen(
    phoneNumber: String,
    onBack: () -> Unit,
    onChangeNumber: () -> Unit,
    onVerified: () -> Unit,
    onResendCode: () -> Unit = {},
    onVerifyCode: (String) -> Boolean = { true },
    onPhoneCall: () -> Unit = {}
) {
    var otp by remember { mutableStateOf("") }
    var secondsRemaining by remember { mutableIntStateOf(45) }
    var showError by remember { mutableStateOf(false) }

    LaunchedEffect(secondsRemaining) {
        if (secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining--
        }
    }

    AuthLayout(
        title = "Verify Code",
        heading = "Verify your phone number",
        description = "Enter the verification code sent to your phone.",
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
            Icon(painter = painterResource(Res.drawable.phone_icon),"Phone icon", modifier = Modifier.size(48.dp), tint = Color.Unspecified)

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SMS sent to",
                    color = text_gray,
                    fontSize = 10.sp
                )

                Text(
                    text = maskPhoneNumber(phoneNumber),
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    fontSize = 14.sp
                )
            }

            Text(
                text = "Change",
                color = primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                modifier = Modifier.clickable(onClick = onChangeNumber)
            )
        }



        Spacer(Modifier.height(18.dp))

        OtpInput(
            code = otp,
            onCodeChange = {
                otp = it
                showError = false
            }
        )

        Spacer(Modifier.height(17.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Didn't receive the code? ",
                color = text_gray,
                fontSize = 11.sp
            )

            Text(
                text = if (secondsRemaining > 0) {
                    "Resend Code (0:${secondsRemaining.toString().padStart(2, '0')})"
                } else {
                    "Resend Code"
                },
                color = if (secondsRemaining > 0) secondaryText else primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(
                    enabled = secondsRemaining == 0
                ) {
                    onResendCode()
                    otp = ""
                    secondsRemaining = 45
                    showError = false
                }
            )
        }

        if (showError) {
            Spacer(Modifier.height(12.dp))

            ErrorMessage("Invalid verification code. Please try again.")
        }

        Spacer(Modifier.height(32.dp))

        PrimaryButton(
            title = "Verify",
            onClick = {
                if (otp.length == 6 && onVerifyCode(otp)) {
                    onVerified()
                } else {
                    showError = true
                }
            }
        )

        Spacer(Modifier.height(18.dp))



    }
}
