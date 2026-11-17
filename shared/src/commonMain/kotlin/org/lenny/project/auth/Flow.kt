
package org.lenny.project.auth

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.lenny.project.home.presentation.providerhome.*

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.signup_heading
import lenny.shared.generated.resources.signup_title
import lenny.shared.generated.resources.signup_unavailable
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.SignUpResult
import org.lenny.project.auth.presentation.login.LoginScreen
import org.lenny.project.auth.presentation.method.AuthMethodScreen
import org.lenny.project.auth.presentation.method.AuthMode
import org.lenny.project.auth.presentation.phone.PhoneNumberScreen
import org.lenny.project.auth.presentation.role.RoleSelectionScreen
import org.lenny.project.auth.presentation.signup.LocalSignUpNavigator
import org.lenny.project.auth.presentation.signup.SignUpNavigation
import org.lenny.project.auth.presentation.signup.SignUpScreen
import org.lenny.project.auth.presentation.verification.VerifyCodeScreen
import org.lenny.project.auth.presentation.welcome.WelcomeScreen
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobFlowPage
import org.lenny.project.home.JobStatus
import org.lenny.project.home.ProviderHomeScreen
import org.lenny.project.home.components.JobPostingFlow
import org.lenny.project.jobs.ProviderConfirmedJobScreen
import org.lenny.project.jobs.ProviderInProgressJobScreen
import org.lenny.project.setup.presentation.ProfileSetupFlow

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
    signUpAvailable: Boolean = false,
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

    var emailRegistration by remember { mutableStateOf<SignUpResult.Success?>(null) }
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
            val onBack = { currentStep = AuthStep.SIGN_UP }
            if (signUpAvailable) {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides rememberViewModelStoreOwner(),
                    LocalSignUpNavigator provides { destination ->
                        when (destination) {
                            SignUpNavigation.Login -> currentStep = AuthStep.EMAIL_LOGIN
                            is SignUpNavigation.Registered -> {
                                emailRegistration = destination.result
                                currentStep = AuthStep.PROFILE_SETUP
                            }
                        }
                    }
                ) {
                    SignUpScreen(userRole = selectedRole, onBackClicked = onBack)
                }
            } else {
                AuthLayout(
                    title = stringResource(Res.string.signup_title),
                    heading = stringResource(Res.string.signup_heading),
                    description = stringResource(Res.string.signup_unavailable),
                    onBack = onBack
                ) {}
            }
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
                onLoginSuccess = { success ->
                    val isProvider = AccountRole.SERVICE_PROVIDER in success.user.roles
                    currentStep = if (isProvider) {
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
                // The phone registration backend is pending.
                onVerifyCode = { false },
                onPhoneCall = {
                    // TODO: Request phone call verification
                },
                onVerified = {}
            )
        }

        AuthStep.PROFILE_SETUP -> {
            val registration = checkNotNull(emailRegistration)
            val isProvider = AccountRole.SERVICE_PROVIDER in registration.user.roles
            val completeSetup: () -> Unit = {
                currentStep = if (isProvider) AuthStep.PROVIDER_HOME else AuthStep.CUSTOMER_HOME
                onAuthenticated()
            }
            ProfileSetupFlow(
                isProvider = isProvider,
                verifiedPhone = null,
                onBackToAuth = completeSetup,
                onComplete = completeSetup,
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
                initialPage = JobFlowPage.HOME,
                onLogout = { currentStep = AuthStep.ROLES }
            )
        }

        AuthStep.PROVIDER_HOME -> {
            val homeModel: ProviderHomeViewModel = viewModel(key = "auth-example-provider-home") { ProviderHomeViewModel() }

            var selectedJob by remember { mutableStateOf<ActiveJob?>(null) }
            val homeState by homeModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(homeModel, homeState.navigation) {
                when (val navigation = homeModel.takeNavigation()) {
                    ProviderHomeNavigation.Logout -> { currentStep = AuthStep.ROLES }
                    is ProviderHomeNavigation.OpenJob -> selectedJob = navigation.job
                    ProviderHomeNavigation.ChangeDistrict, null -> Unit
                }
            }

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
                ProviderHomeScreen(viewModel = homeModel)
            }
        }
    }
}
