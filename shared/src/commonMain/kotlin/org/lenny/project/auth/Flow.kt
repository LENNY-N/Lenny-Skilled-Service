package org.lenny.project.auth



import androidx.compose.runtime.*

private enum class AuthStep {
    ROLES,
    WELCOME,
    SIGN_UP,
    LOGIN
}

@Composable
fun AuthFlowExample() {
    var currentStep by remember {
        mutableStateOf(AuthStep.ROLES)
    }

    when (currentStep) {
        AuthStep.ROLES -> {
            RoleSelectionScreen(
                onCustomerClick = {
                    currentStep = AuthStep.WELCOME
                },
                onProviderClick = {
                    currentStep = AuthStep.WELCOME
                },
                onLoginClick = {
                    currentStep = AuthStep.LOGIN
                }
            )
        }

        AuthStep.WELCOME -> {
            WelcomeScreen(
                onCreateAccount = {
                    currentStep = AuthStep.SIGN_UP
                },
                onLogin = {
                    currentStep = AuthStep.LOGIN
                },
                onBack = {
                    currentStep = AuthStep.ROLES
                }
            )
        }

        AuthStep.SIGN_UP -> {
            AuthMethodScreen(
                mode = AuthMode.SIGN_UP,
                onGoogleClick = {},
                onEmailClick = {},
                onPhoneClick = {},
                onSwitchMode = {
                    currentStep = AuthStep.LOGIN
                },
                onBack = {
                    currentStep = AuthStep.WELCOME
                }
            )
        }

        AuthStep.LOGIN -> {
            AuthMethodScreen(
                mode = AuthMode.LOGIN,
                onGoogleClick = {},
                onEmailClick = {},
                onPhoneClick = {},
                onSwitchMode = {
                    currentStep = AuthStep.SIGN_UP
                },
                onBack = {
                    currentStep = AuthStep.WELCOME
                }
            )
        }
    }
}
