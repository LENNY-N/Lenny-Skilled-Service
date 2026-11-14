package org.lenny.project.auth.presentation.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.call_icon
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
    var phone by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    // Ethiopian mobile numbers: 9 digits, starting with 7 or 9.
    val isValid = phone.matches(Regex("[79][0-9]{8}"))

    AuthLayout(
        title = "Sign Up",
        heading = "Enter your phone number",
        description = "We'll send you a verification code to confirm your\nnumber.",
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
                text = "Mobile Number",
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
                    "icon",
                    modifier= Modifier.size(16.dp),
                    tint = secondaryText)
                Text(
                    text = " +251",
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
                    onValueChange = { newValue ->
                        phone = newValue.filter(Char::isDigit).take(9)
                        showError = false
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    textStyle = TextStyle(
                        color = text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        Box {
                            if (phone.isEmpty()) {
                                Text(
                                    text = "912 345 678",
                                    fontSize = 14.sp,
                                    color = text_gray
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            if (showError || (phone.length == 9 && !isValid)) {
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "ⓘ Please enter a valid 9-digit mobile number (e.g. 912345678).",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = errorRed
                )
            }
        }

        Spacer(Modifier.height(48.dp))

        PrimaryButton(
            title = "Send Code",
            onClick = {
                if (isValid) {
                    onSendCode("+251$phone")
                } else {
                    showError = true
                }
            }
        )

        AuthFooter()
    }
}
