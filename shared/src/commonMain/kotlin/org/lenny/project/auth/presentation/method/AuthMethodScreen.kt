package org.lenny.project.auth.presentation.method



import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.google_icon
import lenny.shared.generated.resources.mail_icon
import lenny.shared.generated.resources.phone_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.components.AuthDivider
import org.lenny.project.auth.components.AuthFooter
import org.lenny.project.auth.components.AuthHeader
import org.lenny.project.auth.components.AuthMethodItem
import org.lenny.project.theme.background
import org.lenny.project.utils.TopBar


enum class AuthMode {
    SIGN_UP,
    LOGIN
}

@Composable
fun AuthMethodScreen(
    mode: AuthMode,
    onGoogleClick: () -> Unit,
    onEmailClick: () -> Unit,
    onPhoneClick: () -> Unit,
    onSwitchMode: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSignUp = mode == AuthMode.SIGN_UP

    val title = if (isSignUp) "Sign Up" else "Log In"

    val heading = if (isSignUp)
        "Create your account"
    else
        "Welcome back!"

    val subtitle = if (isSignUp)
        "Choose how you would like to sign up and start\nbooking vetted services."
    else
        "Choose how you would like to sign in to your\nverified account"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar(
            title = title,
            onBack =  onBack
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-25).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthHeader(
                title = heading,
                subtitle = subtitle
            )

            Spacer(Modifier.height(30.dp))

            AuthMethodItem(
                title = "Continue with Google",
                symbol = Res.drawable.google_icon,
                isGoogle = true,
                onClick = onGoogleClick
            )


            Spacer(Modifier.height(18.dp))

            AuthDivider()

            Spacer(Modifier.height(18.dp))

            AuthMethodItem(
                title = if (isSignUp)
                    "Sign up with Email"
                else
                    "Sign in with Email",
                symbol = Res.drawable.mail_icon,
                onClick = onEmailClick
            )

            Spacer(Modifier.height(10.dp))

            AuthMethodItem(
                title = if (isSignUp)
                    "Sign up with Phone Number"
                else
                    "Sign in with Phone Number",
                symbol = Res.drawable.phone_icon,
                onClick = onPhoneClick
            )
        }

        AuthFooter(
            prefix = if (isSignUp)
                "Already have an account?"
            else
                "Don't have an account?",
            action = if (isSignUp)
                "Log In"
            else
                "Create Account",
            onClick = onSwitchMode,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 28.dp)
        )
    }
}
