package org.lenny.project.auth.presentation.phone

import androidx.compose.material3.MaterialTheme

import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import org.lenny.project.auth.domain.model.PhoneAuthError
import org.lenny.project.auth.domain.validation.normalizeEthiopianPhone
import org.lenny.project.auth.domain.validation.isValidEthiopianPhone
import org.lenny.project.auth.ErrorMessage
import lenny.shared.generated.resources.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.AuthFooter
import org.lenny.project.auth.AuthLayout
import org.lenny.project.auth.CardShape
import org.lenny.project.auth.FieldShape
import org.lenny.project.auth.PrimaryButton
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray


@Composable
fun PhoneNumberScreen(
    onBack: () -> Unit,
    onSendCode: (String) -> Unit
) {
    var phone by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    PhoneNumberContent(
        state = PhoneAuthState(
            phone = phone,
            error = if (showError) PhoneAuthError.INVALID_PHONE else null
        ),
        onPhoneChanged = {
            phone = normalizeEthiopianPhone(it)
            showError = false
        },
        onSendCode = {
            if (isValidEthiopianPhone(phone)) onSendCode("+251$phone") else showError = true
        },
        onBack = onBack
    )
}

@Composable
fun PhoneNumberContent(
    state: PhoneAuthState,
    onPhoneChanged: (String) -> Unit,
    onSendCode: () -> Unit,
    onBack: () -> Unit,
    isSignUp: Boolean = true
) {
    val phone = state.phone
    val isValid = isValidEthiopianPhone(phone)

    AuthLayout(
        title = stringResource(if (isSignUp) Res.string.signup_title else Res.string.login_title),
        heading = stringResource(Res.string.auth_enter_your_phone_number),
        description = stringResource(Res.string.auth_we_ll_send_you_a_verification_code_to_confirm_your_nnumber),
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(surface)
                .padding(15.dp)
        ) {
            Text(
                text = stringResource(Res.string.auth_mobile_number),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = text
            )

            Spacer(Modifier.height(9.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(FieldShape)
                    .background(softSurface)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painter = painterResource(Res.drawable.call_icon),
                    stringResource(Res.string.auth_icon),
                    modifier= Modifier.size(16.dp),
                    tint = secondaryText)
                Text(
                    text = stringResource(Res.string.phone_country_code),
                    fontSize = 13.sp,
                    color = text,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(border)
                )

                Spacer(Modifier.width(10.dp))

                BasicTextField(
                    value = phone,
                    onValueChange = onPhoneChanged,
                    enabled = !state.isLocked,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    textStyle = TextStyle(
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                        color = text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        Box {
                            if (phone.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.phone_placeholder),
                                    fontSize = 14.sp,
                                    color = text_gray
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            if (state.error == PhoneAuthError.INVALID_PHONE || (phone.length == 9 && !isValid)) {
                Spacer(Modifier.height(10.dp))

                Text(
                    text = stringResource(Res.string.auth_please_enter_a_valid_9_digit_mobile_number_e_g_912345678),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = errorRed
                )
            }
        }

        Spacer(Modifier.height(48.dp))

        if (state.error != null && state.error != PhoneAuthError.INVALID_PHONE) {
            ErrorMessage(phoneAuthErrorMessage(state.error))
            Spacer(Modifier.height(12.dp))
        }
//        if (state.isLoading) {
//            CircularProgressIndicator(Modifier.size(24.dp))
//            Spacer(Modifier.height(12.dp))
//        }
        if (state.resendSeconds > 0) {
            Text(stringResource(Res.string.phone_retry_seconds, state.resendSeconds), color = secondaryText)
            Spacer(Modifier.height(12.dp))
        }

        PrimaryButton(
            title = stringResource(if (state.isLoading) Res.string.phone_sending_code else Res.string.auth_send_code),
            onClick = onSendCode,
            enabled = !state.isLocked && state.resendSeconds == 0
        )

        AuthFooter()
    }
}
