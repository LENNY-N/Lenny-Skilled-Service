package org.lenny.project.navigation.authNavigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.UserRole
import org.lenny.project.auth.presentation.login.LoginScreen
import org.lenny.project.auth.presentation.passwordreset.ForgotPasswordScreen
import org.lenny.project.auth.presentation.method.GoogleAuthMethodScreen
import org.lenny.project.auth.presentation.method.AuthMode
import org.lenny.project.auth.presentation.phone.PhoneAuthenticationScreen
import org.lenny.project.auth.presentation.role.RoleSelectionScreen
import org.lenny.project.auth.presentation.signup.LocalSignUpNavigator
import org.lenny.project.auth.presentation.signup.SignUpNavigation
import org.lenny.project.auth.presentation.signup.SignUpScreen
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import org.lenny.project.auth.presentation.verification.VerifyEmailCodeScreen
import org.lenny.project.auth.presentation.welcome.WelcomeScreen

@Composable
fun AuthNavigation(
    navigateOut: () -> Unit,
    startInLogin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    Scaffold(
        modifier = modifier,

    ) { innerPadding ->
    NavHost(
        modifier = Modifier.padding(innerPadding),
        navController = navController,
        startDestination = if (startInLogin) LoginScreenNav() else RoleSelectionScreenNav,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(300))
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(300))
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(300))
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(300))
        }
    ) {

        // Role Selection

        composable<RoleSelectionScreenNav> {
            RoleSelectionScreen(
                onCustomerClick = {
                    navController.navigate(
                        WelcomeScreenNav(UserRole.CUSTOMER.name)
                    )
                },
                onProviderClick = {
                    navController.navigate(
                        WelcomeScreenNav(UserRole.PROVIDER.name)
                    )
                },
                onLoginClick = {
                    navController.navigate(
                        AuthMethodScreenNav(isSignUp = false)
                    )
                }
            )
        }

        // Welcome

        composable<WelcomeScreenNav> { entry ->

            val route = entry.toRoute<WelcomeScreenNav>()

            WelcomeScreen(
                onCreateAccount = {
                    navController.navigate(
                        AuthMethodScreenNav(
                            isSignUp = true,
                            role = route.role
                        )
                    )
                },
                onLogin = {
                    navController.navigate(
                        AuthMethodScreenNav(
                            isSignUp = false,
                            role = route.role
                        )
                    )
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Authentication Method

        composable<AuthMethodScreenNav> { entry ->

            val route = entry.toRoute<AuthMethodScreenNav>()

            GoogleAuthMethodScreen(
                mode = if (route.isSignUp) {
                    AuthMode.SIGN_UP
                } else {
                    AuthMode.LOGIN
                },
                role = when (route.role) {
                    UserRole.CUSTOMER.name -> org.lenny.project.auth.domain.model.AccountRole.CUSTOMER
                    UserRole.PROVIDER.name -> org.lenny.project.auth.domain.model.AccountRole.SERVICE_PROVIDER
                    else -> null
                },
                onAuthenticated = navigateOut,
                onEmailClick = {
                    if (route.isSignUp) {
                        val role = route.role

                        if (role != null) {
                            navController.navigate(
                                SignUpScreenNav(role)
                            )
                        } else {
                            navController.popBackStack<RoleSelectionScreenNav>(
                                inclusive = false
                            )
                        }
                    } else {
                        navController.navigate(
                            LoginScreenNav(route.role)
                        )
                    }
                },
                onPhoneClick = {
                    navController.navigate(
                        PhoneNumberScreenNav(
                            isSignUp = route.isSignUp,
                            role = route.role
                        )
                    )
                },
                onSwitchMode = {
                    if (!route.isSignUp && route.role == null) {
                        navController.popBackStack<RoleSelectionScreenNav>(
                            inclusive = false
                        )
                    } else {
                        navController.navigate(
                            route.copy(isSignUp = !route.isSignUp)
                        ) {
                            popUpTo<AuthMethodScreenNav> {
                                inclusive = true
                            }
                        }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Email Login

        composable<LoginScreenNav> { entry ->

            val route = entry.toRoute<LoginScreenNav>()

            LoginScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(RoleSelectionScreenNav) {
                            popUpTo<LoginScreenNav> { inclusive = true }
                        }
                    }
                },
                onCreateAccount = {
                    val role = route.role

                    if (role != null) {
                        navController.navigate(
                            SignUpScreenNav(role)
                        )
                    } else if (!navController.popBackStack<RoleSelectionScreenNav>(inclusive = false)) {
                        navController.navigate(RoleSelectionScreenNav) {
                            popUpTo<LoginScreenNav> { inclusive = true }
                        }
                    }
                },
                onForgotPassword = {
                    navController.navigate(ForgotPasswordScreenNav) { launchSingleTop = true }
                },
                onLoginSuccess = {
                    navigateOut()
                }
            )
        }

        composable<ForgotPasswordScreenNav> {
            ForgotPasswordScreen(onReturnToLogin = { navController.popBackStack() })
        }

        // Email Sign Up

        composable<SignUpScreenNav> { entry ->

            val route = entry.toRoute<SignUpScreenNav>()
            val model = koinViewModel<SignUpViewModel>(viewModelStoreOwner = entry)

            CompositionLocalProvider(
                LocalSignUpNavigator provides { destination ->
                    when (destination) {
                        SignUpNavigation.Login -> {
                            navController.navigate(
                                LoginScreenNav(route.role)
                            )
                        }

                        is SignUpNavigation.Registered -> {
                            val verification = model.state.value.emailVerification
                            if (verification == null) {
                                navigateOut()
                            } else {
                                navController.navigate(
                                    VerifyEmailScreenNav(email = verification.email, role = route.role)
                                )
                            }
                        }
                    }
                }
            ) {
                SignUpScreen(
                    userRole = UserRole.valueOf(route.role),
                    viewModel = model,
                    onBackClicked = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // Email Verification

        composable<VerifyEmailScreenNav> { entry ->
            val route = entry.toRoute<VerifyEmailScreenNav>()
            val signUpEntry = remember(entry) {
                runCatching { navController.getBackStackEntry(SignUpScreenNav(route.role)) }.getOrNull()
            }
            val returnToLogin: () -> Unit = {
                navController.navigate(LoginScreenNav(route.role)) {
                    popUpTo<VerifyEmailScreenNav> { inclusive = true }
                    launchSingleTop = true
                }
            }
            if (signUpEntry == null) {
                LaunchedEffect(entry) { returnToLogin() }
            } else {
                val model = koinViewModel<SignUpViewModel>(viewModelStoreOwner = signUpEntry)
                VerifyEmailCodeScreen(
                    email = route.email,
                    viewModel = model,
                    onBack = { navController.popBackStack() },
                    onChangeEmail = { navController.popBackStack() },
                    onVerified = navigateOut,
                    onMissingRegistration = returnToLogin
                )
            }
        }

        // Both phone steps share the route's login/sign-up ViewModel. OTP codes
        // and challenge data stay in memory rather than navigation arguments.
        composable<PhoneNumberScreenNav> { entry ->
            val route = entry.toRoute<PhoneNumberScreenNav>()
            PhoneAuthenticationScreen(
                isSignUp = route.isSignUp,
                role = when (route.role) {
                    UserRole.CUSTOMER.name -> org.lenny.project.auth.domain.model.AccountRole.CUSTOMER
                    UserRole.PROVIDER.name -> org.lenny.project.auth.domain.model.AccountRole.SERVICE_PROVIDER
                    else -> null
                },
                onBack = { navController.popBackStack() },
                onAuthenticated = navigateOut
            )
        }
    }
    }
}


// Type-safe navigation destinations

@Serializable
private data object RoleSelectionScreenNav

@Serializable
private data class WelcomeScreenNav(
    val role: String
)

@Serializable
private data class AuthMethodScreenNav(
    val isSignUp: Boolean,
    val role: String? = null
)

@Serializable
private data class LoginScreenNav(
    val role: String? = null
)

@Serializable
private data object ForgotPasswordScreenNav

@Serializable
private data class SignUpScreenNav(
    val role: String
)

@Serializable
private data class VerifyEmailScreenNav(
    val email: String,
    val role: String
)

@Serializable
private data class PhoneNumberScreenNav(
    val isSignUp: Boolean,
    val role: String? = null
)
