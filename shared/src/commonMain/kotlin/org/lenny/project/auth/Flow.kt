
package org.lenny.project.auth

import androidx.compose.runtime.*
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobFlowPage
import org.lenny.project.home.JobStatus
import org.lenny.project.home.ProviderHomeScreen
import org.lenny.project.home.components.JobPostingFlow
import org.lenny.project.jobs.ProviderConfirmedJobScreen
import org.lenny.project.jobs.ProviderInProgressJobScreen
import org.lenny.project.setup.ProfileSetupFlow

private enum class AuthStep {
    ROLES,
    WELCOME,
    SIGN_UP,
    LOGIN,
    EMAIL_SIGN_UP,
    EMAIL_LOGIN,
    PHONE_NUMBER,
    VERIFY_CODE,
    PROFILE_SETUP,
    CUSTOMER_HOME,
    PROVIDER_HOME
}
enum class UserRole {
    CUSTOMER,
    PROVIDER
}
@Composable
fun AuthFlowExample(
    onAuthenticated: () -> Unit = {}
) {
    var currentStep by remember {
        mutableStateOf(AuthStep.ROLES)
    }

    var phoneNumber by remember {
        mutableStateOf("")
    }

    // Remember which screen opened phone verification
    var phoneOrigin by remember {
        mutableStateOf(AuthStep.SIGN_UP)
    }

    var selectedRole by remember {
        mutableStateOf(UserRole.CUSTOMER)
    }

    var verifiedPhone by remember {
        mutableStateOf("")
    }
    when (currentStep) {

        AuthStep.ROLES -> {
            RoleSelectionScreen(
                onCustomerClick = {
                    selectedRole = UserRole.CUSTOMER
                    currentStep = AuthStep.WELCOME
                },
                onProviderClick = {
                    selectedRole = UserRole.PROVIDER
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

        // SIGN UP METHOD SELECTION
        AuthStep.SIGN_UP -> {
            AuthMethodScreen(
                mode = AuthMode.SIGN_UP,
                onGoogleClick = {
                    // TODO: Google Sign Up
                },
                onEmailClick = {
                    currentStep = AuthStep.EMAIL_SIGN_UP
                },
                onPhoneClick = {
                    phoneOrigin = AuthStep.SIGN_UP
                    currentStep = AuthStep.PHONE_NUMBER
                },
                onSwitchMode = {
                    currentStep = AuthStep.LOGIN
                },
                onBack = {
                    currentStep = AuthStep.WELCOME
                }
            )
        }

        // LOGIN METHOD SELECTION
        AuthStep.LOGIN -> {
            AuthMethodScreen(
                mode = AuthMode.LOGIN,
                onGoogleClick = {
                    // TODO: Google Login
                },
                onEmailClick = {
                    currentStep = AuthStep.EMAIL_LOGIN
                },
                onPhoneClick = {
                    phoneOrigin = AuthStep.LOGIN
                    currentStep = AuthStep.PHONE_NUMBER
                },
                onSwitchMode = {
                    currentStep = AuthStep.SIGN_UP
                },
                onBack = {
                    currentStep = AuthStep.WELCOME
                }
            )
        }

        // EMAIL SIGN UP SCREEN
        AuthStep.EMAIL_SIGN_UP -> {
            SignUpScreen(
                onBack = {
                    currentStep = AuthStep.SIGN_UP
                },
                onLoginClick = {
                    currentStep = AuthStep.EMAIL_LOGIN
                },
                onSignUpSuccess = { email, password ->
                    // TODO: Register with your backend.
                    // Only proceed after successful registration.

                    phoneOrigin = AuthStep.EMAIL_SIGN_UP
                    currentStep = AuthStep.PHONE_NUMBER
                }
            )
        }

        // EMAIL LOGIN SCREEN
        AuthStep.EMAIL_LOGIN -> {
            LoginScreen(
                onBack = {
                    currentStep = AuthStep.LOGIN
                },
                onCreateAccount = {
                    currentStep = AuthStep.EMAIL_SIGN_UP
                },
                onForgotPassword = {
                    // TODO: Forgot password screen
                },
                onLoginSuccess = {
                    currentStep = if (selectedRole == UserRole.PROVIDER) {
                        AuthStep.PROVIDER_HOME
                    } else {
                        AuthStep.CUSTOMER_HOME
                    }
                    onAuthenticated()
                }
            )
        }

        // ENTER PHONE NUMBER
        AuthStep.PHONE_NUMBER -> {
            PhoneNumberScreen(
                onBack = {
                    currentStep = phoneOrigin
                },
                onSendCode = { phone ->
                    phoneNumber = phone

                    // TODO: Request SMS OTP from your backend.
                    // Navigate after successful delivery request.
                    currentStep = AuthStep.VERIFY_CODE
                }
            )
        }

        // VERIFY OTP SCREEN
        AuthStep.VERIFY_CODE -> {
            VerifyCodeScreen(
                phoneNumber = phoneNumber,
                onBack = {
                    currentStep = AuthStep.PHONE_NUMBER
                },
                onChangeNumber = {
                    currentStep = AuthStep.PHONE_NUMBER
                },
                onResendCode = {
                    // TODO: Request a new OTP
                },
                onVerifyCode = { code ->
                    // Replace with verified backend result.
                    true
                },
                onPhoneCall = {
                    // TODO: Request phone call verification
                },
                onVerified = {
                    currentStep = AuthStep.PROFILE_SETUP
                }
            )
        }

        AuthStep.PROFILE_SETUP -> {
            ProfileSetupFlow(
                isProvider = selectedRole == UserRole.PROVIDER,
                verifiedPhone = verifiedPhone,
                onBackToAuth = {
                    currentStep = AuthStep.VERIFY_CODE
                },
                onComplete = {
                    currentStep = if (selectedRole == UserRole.PROVIDER) {
                        AuthStep.PROVIDER_HOME
                    } else {
                        AuthStep.CUSTOMER_HOME
                    }
                    onAuthenticated()
                },
                onPickProfilePhoto = {
                    // TODO: Open photo picker
                },
                onTakeProfilePhoto = {
                    // TODO: Open camera
                },
                onPickDocument = {
                    // TODO: Open document picker
                },
                onPickCv = {
                    // TODO: Pick PDF resume
                }
            )
        }

        AuthStep.CUSTOMER_HOME -> {
            JobPostingFlow(
                initialPage = JobFlowPage.HOME
            )
        }

        AuthStep.PROVIDER_HOME -> {
            var selectedJob by remember { mutableStateOf<ActiveJob?>(null) }
            if (selectedJob != null) {
                if (selectedJob!!.status == JobStatus.IN_PROGRESS) {
                    ProviderInProgressJobScreen(
                        job = selectedJob!!,
                        onBack = { selectedJob = null },
                        onMarkComplete = { selectedJob = null }
                    )
                } else {
                    ProviderConfirmedJobScreen(
                        job = selectedJob!!,
                        onBack = { selectedJob = null },
                        onMarkInProgress = {
                            selectedJob = selectedJob!!.copy(status = JobStatus.IN_PROGRESS)
                        }
                    )
                }
            } else {
                ProviderHomeScreen(
                    onJobClick = { job -> selectedJob = job }
                )
            }
        }
    }
}
