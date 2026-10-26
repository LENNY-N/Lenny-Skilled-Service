package org.lenny.project.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.password_icon
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.text_gray


@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onSignUpSuccess: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showErrors by remember { mutableStateOf(false) }

    val validEmail = isValidEmail(email)

    val validPassword = password.length >= 8
    val passwordsMatch = password == confirmPassword

    AuthLayout(
        title = "Sign Up",
        heading = "Create your account",
        description = "Enter your email and create a secure password to\nbook certified specialists.",
        onBack = onBack
    ) {
        FieldLabel("Email Address")

        AuthTextField(
            value = email,
            onValueChange = {
                email = it.trim()
                showErrors = false
            },
            placeholder = "you@example.com",
            icon = Res.drawable.email_icon,
            keyboardType = KeyboardType.Email,
            isError = showErrors && !validEmail
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "We will send a quick verification code to confirm this email.",
            fontSize = 11.sp,
            color = text_gray
        )

        if (showErrors && !validEmail) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Please enter a valid email address.",
                color = errorRed,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(20.dp))

        FieldLabel("Password")

        AuthTextField(
            value = password,
            onValueChange = {
                password = it
                showErrors = false
            },
            placeholder = "Create password",
            icon =Res.drawable.password_icon,
            isPassword = true,
            isError = showErrors && !validPassword
        )

        Spacer(Modifier.height(7.dp))

        Text(
            text = "ⓘ Minimum 8 characters with at least one number or symbol",
            color = text_gray,
            fontSize = 10.sp
        )

        Spacer(Modifier.height(18.dp))

        FieldLabel(
            label = "Confirm Password",
            trailing = if (confirmPassword.isNotEmpty() && !passwordsMatch)
                "Passwords must match" else null
        )

        AuthTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                showErrors = false
            },
            placeholder = "Confirm your password",
            icon = Res.drawable.password_icon,
            isPassword = true,
            isError = confirmPassword.isNotEmpty() && !passwordsMatch
        )

        if (confirmPassword.isNotEmpty() && !passwordsMatch) {
            Spacer(Modifier.height(9.dp))

            ErrorMessage(
                "Ensure your password re-entry matches the chosen password exactly."
            )
        }

        Spacer(Modifier.height(22.dp))

        PrimaryButton(
            title = "Create Account",
            onClick = {
                showErrors = true

                if (validEmail && validPassword && passwordsMatch) {
                    onSignUpSuccess(email, password)
                }
            }
        )

        Spacer(Modifier.height(26.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account? ",
                fontSize = 12.sp,
                color = text_gray
            )

            Text(
                text = "Log In",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
                modifier = Modifier.clickable(onClick = onLoginClick)
            )
        }

        AuthFooter()
    }
}