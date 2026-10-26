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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.email_icon
import lenny.shared.generated.resources.password_icon
import org.lenny.project.auth.AuthFooter
import org.lenny.project.onboarding.PrimaryButton
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.text_gray

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf(false) }

    AuthLayout(
        title = "Log In",
        heading = "Welcome back",
        description = "Enter your email and password to continue.",
        onBack = onBack
    ) {
        FieldLabel("Email Address")

        AuthTextField(
            value = email,
            onValueChange = {
                email = it
                loginError = false
            },
            placeholder = "Enter your email",
            icon =Res.drawable.email_icon,
            keyboardType = KeyboardType.Email
        )

        Spacer(Modifier.height(18.dp))

        FieldLabel(
            label = "Password",
            trailing = "Forgot Password?",
            onTrailingClick = onForgotPassword
        )

        AuthTextField(
            value = password,
            onValueChange = {
                password = it
                loginError = false
            },
            placeholder = "Enter password",
            icon =Res.drawable.password_icon,
            isPassword = true,
            isError = loginError
        )

        if (loginError) {
            Spacer(Modifier.height(10.dp))

            Text(
                text = "ⓘ Please enter a valid email and password.",
                fontSize = 11.sp,
                color = errorRed
            )
        }

        Spacer(Modifier.height(23.dp))

        PrimaryButton(
            title = "Log In",
            onClick = {
                val validEmail = isValidEmail(email)

                if (validEmail && password.isNotBlank()) {
                    onLoginSuccess()
                } else {
                    loginError = true
                }
            }
        )

        Spacer(Modifier.height(35.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Don't have an account? ",
                fontSize = 12.sp,
                color = text_gray
            )

            Text(
                text = "Create Account",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
                modifier = Modifier.clickable(onClick = onCreateAccount)
            )
        }

        AuthFooter()
    }
}
