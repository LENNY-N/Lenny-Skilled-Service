package org.lenny.project.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.kitchen_work_image
import lenny.shared.generated.resources.plumbing_icon
import org.lenny.project.auth.AuthFlowExample
import org.lenny.project.auth.UserRole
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
import org.lenny.project.home.FilterState
import org.lenny.project.home.JobDraft
import org.lenny.project.home.JobFlowPage
import org.lenny.project.home.JobStatus
import org.lenny.project.home.PostJobDetailsScreen
import org.lenny.project.home.Provider
import org.lenny.project.home.ProviderHomeScreen
import org.lenny.project.home.ProviderReview
import org.lenny.project.home.ServiceInvitation
import org.lenny.project.home.Proposal
import org.lenny.project.home.components.FindProviderFlow
import org.lenny.project.home.components.JobPostingFlow
import org.lenny.project.home.components.StartJobSheet
import org.lenny.project.jobs.CustomerConfirmedJobScreen
import org.lenny.project.jobs.CustomerInProgressJobScreen
import org.lenny.project.jobs.JobConfirmationScreen
import org.lenny.project.jobs.JobPostedScreen
import org.lenny.project.jobs.ProviderConfirmedJobScreen
import org.lenny.project.jobs.ProviderInProgressJobScreen
import org.lenny.project.jobs.ReviewServiceInvitationScreen
import org.lenny.project.onboarding.OnboardingScreen
import org.lenny.project.onboarding.SplashScreen
import org.lenny.project.proposals.AcceptedProposalDetails
import org.lenny.project.proposals.ProposalAcceptedScreen
import org.lenny.project.proposals.ProposalDetailsScreen
import org.lenny.project.proposals.ReceivedProposalsScreen
import org.lenny.project.providers.matchesFilters
import org.lenny.project.setup.presentation.ProfileSetupFlow
import org.lenny.project.setup.presentation.availability.DayAvailability
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityScreen
import org.lenny.project.setup.presentation.availability.TimeRange
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupScreen
import org.lenny.project.setup.presentation.experience.PreviousWork
import org.lenny.project.setup.presentation.experience.ProviderExperienceScreen
import org.lenny.project.setup.presentation.experience.Qualification
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetUpScreen
import org.lenny.project.setup.presentation.verification.ProviderVerificationScreen
import org.lenny.project.theme.*

/**
 * Screen Categories for catalog filtering
 */
enum class ScreenCategory(val label: String, val badgeColor: Color) {
    ALL("All Screens", primary),
    ONBOARDING("Onboarding", Color(0xFFE67E22)),
    AUTH("Authentication", Color(0xFF2980B9)),
    SETUP("Profile Setup", Color(0xFF27AE60)),
    FLOWS("Full Flows", Color(0xFF8E44AD)),
    JOBS("Customer Jobs", primaryDark)

}

/**
 * Enum listing every individual screen and flow in the Lenny app
 */
enum class CatalogScreen(
    val title: String,
    val category: ScreenCategory,
    val description: String
) {
    // 🌟 Onboarding
    SPLASH(
        title = "Splash Screen",
        category = ScreenCategory.ONBOARDING,
        description = "Initial splash brand screen with full-bleed illustration"
    ),
    ONBOARDING(
        title = "Onboarding Walkthrough",
        category = ScreenCategory.ONBOARDING,
        description = "3-step onboarding carousel with benefits, indicator & get started button"
    ),

    // 🔑 Authentication
    ROLE_SELECTION(
        title = "Role Selection",
        category = ScreenCategory.AUTH,
        description = "Choose Customer (hire services) or Service Provider (offer skills)"
    ),
    WELCOME(
        title = "Welcome Screen",
        category = ScreenCategory.AUTH,
        description = "Brand greeting with quick Create Account and Log In actions"
    ),
    AUTH_METHOD_SIGNUP(
        title = "Sign Up Method Options",
        category = ScreenCategory.AUTH,
        description = "Select registration channel: Google, Email, or Phone number"
    ),
    AUTH_METHOD_LOGIN(
        title = "Log In Method Options",
        category = ScreenCategory.AUTH,
        description = "Select sign-in channel: Google, Email, or Phone number"
    ),
    SIGN_UP(
        title = "Email Sign Up",
        category = ScreenCategory.AUTH,
        description = "Account registration with email and password validation rules"
    ),
    LOGIN(
        title = "Email Log In",
        category = ScreenCategory.AUTH,
        description = "Account login with email, password, and forgot password link"
    ),
    PHONE_NUMBER(
        title = "Phone Number Input",
        category = ScreenCategory.AUTH,
        description = "Ethiopian (+251) mobile phone entry for OTP verification"
    ),
    VERIFY_CODE(
        title = "Phone OTP Verification",
        category = ScreenCategory.AUTH,
        description = "6-digit verification code input with countdown timer and resend"
    ),

    // 🛠 Profile Setup
    CUSTOMER_PROFILE(
        title = "Customer Profile Setup",
        category = ScreenCategory.SETUP,
        description = "Enter full name, Addis Ababa district, language & upload profile photo"
    ),
    PROVIDER_PROFESSIONAL(
        title = "Provider Step 1: Professional",
        category = ScreenCategory.SETUP,
        description = "Name, district, skills, hourly rate and bio description"
    ),
    PROVIDER_VERIFICATION(
        title = "Provider Step 2: Verification",
        category = ScreenCategory.SETUP,
        description = "Government ID, business registration, or driver license upload"
    ),
    PROVIDER_AVAILABILITY(
        title = "Provider Step 3: Availability",
        category = ScreenCategory.SETUP,
        description = "Weekly schedule, active day toggles and time slot ranges"
    ),
    PROVIDER_EXPERIENCE(
        title = "Provider Step 4: Experience",
        category = ScreenCategory.SETUP,
        description = "CV upload, verified trade qualifications, and previous work portfolio"
    ),

    // 🔄 Interactive Flows
    FLOW_AUTH(
        title = "Full Authentication Flow",
        category = ScreenCategory.FLOWS,
        description = "Interactive end-to-end authentication flow across all steps"
    ),
    FLOW_CUSTOMER_SETUP(
        title = "Customer Profile Setup Flow",
        category = ScreenCategory.FLOWS,
        description = "End-to-end customer setup process with mock verified phone"
    ),
    FLOW_PROVIDER_SETUP(
        title = "Provider Profile Setup Flow",
        category = ScreenCategory.FLOWS,
        description = "All 4 multi-step provider setup wizard screens linked sequentially"
    ),

    CUSTOMER_HOME(
        title = "Customer Home",
        category = ScreenCategory.JOBS,
        description = "Customer dashboard, current jobs and services"
    ),

    PROVIDER_HOME(
        title = "Provider Home Dashboard",
        category = ScreenCategory.JOBS,
        description = "Service provider home with current jobs, recommended tasks, and direct invites (Figma 2001:4870)"
    ),

    START_JOB(
        title = "Start Job Bottom Sheet",
        category = ScreenCategory.JOBS,
        description = "Choose between assisted and manual posting"
    ),

    DESCRIBE_ISSUE(
        title = "Describe Issue",
        category = ScreenCategory.JOBS,
        description = "Describe a problem and attach photos"
    ),

    SERVICE_DETAILS(
        title = "Service Details (Invite Flow)",
        category = ScreenCategory.JOBS,
        description = "Job classification, scheduling, budget and location"
    ),

    POST_JOB_DETAILS(
        title = "Post Job Details & Fee",
        category = ScreenCategory.JOBS,
        description = "Service details with job posting fee card (ETB 100) and broadcast action (Figma 2001:2212)"
    ),

    FLOW_POST_JOB(
        title = "Full Post a Job Flow",
        category = ScreenCategory.FLOWS,
        description = "Interactive customer job posting flow"
    ),

    // 🔍 Provider Discovery
    MATCHING_PROVIDERS(
        title = "Matching Providers",
        category = ScreenCategory.JOBS,
        description = "Browse and filter verified providers matching a job request"
    ),

    FILTER_PROVIDERS(
        title = "Filter Providers Sheet",
        category = ScreenCategory.JOBS,
        description = "Filter providers by distance, rating, availability and hourly rate"
    ),

    PROVIDER_PROFILE(
        title = "Provider Profile",
        category = ScreenCategory.JOBS,
        description = "Full provider profile with bio, services, ratings and reviews"
    ),

    REVIEW_INVITATION(
        title = "Review Service Invitation",
        category = ScreenCategory.JOBS,
        description = "Confirm job details and optional message before sending invitation"
    ),


    INVITATION_SENT_CONFIRMATION(
        title = "Invitation Sent Confirmation",
        category = ScreenCategory.JOBS,
        description = "Success screen after sending a provider invitation"
    ),

    CUSTOMER_CONFIRMED_JOB(
        title = "Customer: Confirmed Job",
        category = ScreenCategory.JOBS,
        description = "Customer view of a confirmed job with provider details and status stepper"
    ),

    CUSTOMER_IN_PROGRESS_JOB(
        title = "Customer: In Progress Job",
        category = ScreenCategory.JOBS,
        description = "Customer view of an in-progress job with Mark Complete action"
    ),

    PROVIDER_CONFIRMED_JOB(
        title = "Provider: Confirmed Job",
        category = ScreenCategory.JOBS,
        description = "Provider view of a confirmed job with customer details and Mark In Progress action"
    ),

    PROVIDER_IN_PROGRESS_JOB(
        title = "Provider: In Progress Job",
        category = ScreenCategory.JOBS,
        description = "Provider view of an in-progress job with Mark Complete action"
    ),

    FLOW_FIND_PROVIDER(
        title = "Full Find Provider Flow",
        category = ScreenCategory.FLOWS,
        description = "End-to-end provider discovery → invitation → job tracking flow"
    ),

    RECEIVED_PROPOSALS(
        title = "Received Proposals",
        category = ScreenCategory.JOBS,
        description = "View received proposals, prices, timeline and conditions for a posted job"
    ),

    PROPOSAL_DETAILS(
        title = "Proposal Details",
        category = ScreenCategory.JOBS,
        description = "In-depth proposal overview, provider scope, direct message, and acceptance"
    ),

    JOB_POSTED(
    title = "Job Posted",
    category = ScreenCategory.FLOWS,
    description = "Job publishing success, summary and next steps"
    ),

    PROPOSAL_ACCEPTED(
    title = "Proposal Accepted",
    category = ScreenCategory.FLOWS,
    description = "Accepted proposal, agreement and next steps"
    )


}


@Composable
fun ScreenCatalogScreen(
    onExitCatalog: (() -> Unit)? = null
) {
    var selectedScreen by remember { mutableStateOf<CatalogScreen?>(null) }

    if (selectedScreen == null) {
        CatalogHome(
            onSelectScreen = { selectedScreen = it },
            onExitCatalog = onExitCatalog
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            // Render the previewed screen
            ScreenPreviewHost(
                screen = selectedScreen!!,
                onBackToCatalog = { selectedScreen = null },
                onNavigateToScreen = { nextScreen -> selectedScreen = nextScreen }
            )

            // Persistent floating back button overlay so you can return from ANY screen
            FloatingCatalogButton(
                screenTitle = selectedScreen!!.title,
                onBackToCatalog = { selectedScreen = null }
            )
        }
    }
}


@Composable
private fun CatalogHome(
    onSelectScreen: (CatalogScreen) -> Unit,
    onExitCatalog: (() -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ScreenCategory.ALL) }

    val filteredScreens = remember(searchQuery, selectedCategory) {
        CatalogScreen.values().filter { screen ->
            val matchesCategory =
                (selectedCategory == ScreenCategory.ALL || screen.category == selectedCategory)
            val matchesSearch = searchQuery.isBlank() ||
                    screen.title.contains(searchQuery, ignoreCase = true) ||
                    screen.description.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Surface(
            color = surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "LENNY",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = primary,
                            letterSpacing = 2.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Screen Navigator",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = text
                        )
                    }

                    if (onExitCatalog != null) {
                        OutlinedButton(
                            onClick = onExitCatalog,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primary),
                            border = androidx.compose.foundation.BorderStroke(1.dp, primary)
                        ) {
                            Text("Launch App", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search screens (e.g. OTP, Signup, Provider)...",
                            fontSize = 13.sp,
                            color = secondaryText
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = softSurface,
                        unfocusedContainerColor = softSurface,
                        focusedBorderColor = primary,
                        unfocusedBorderColor = border
                    ),
                    singleLine = true
                )

                Spacer(Modifier.height(10.dp))

                // Filter Category Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ScreenCategory.values()) { category ->
                        val isSelected = category == selectedCategory
                        val count = if (category == ScreenCategory.ALL) {
                            CatalogScreen.values().size
                        } else {
                            CatalogScreen.values().count { it.category == category }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) primary else softSurface,
                            border = if (isSelected) null else androidx.compose.foundation.BorderStroke(
                                1.dp,
                                border
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedCategory = category }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = category.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else text
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) Color.White.copy(alpha = 0.25f) else border
                                ) {
                                    Text(
                                        text = count.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else secondaryText,
                                        modifier = Modifier.padding(
                                            horizontal = 5.dp,
                                            vertical = 1.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Screen Cards List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Available Screens (${filteredScreens.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryText
                    )
                    Text(
                        text = "Tap to open",
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
            }

            items(filteredScreens) { screen ->
                ScreenCard(
                    screen = screen,
                    onClick = { onSelectScreen(screen) }
                )
            }

            if (filteredScreens.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No screens found",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = text
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Try clearing your search query.",
                            fontSize = 13.sp,
                            color = secondaryText
                        )
                    }
                }
            }
        }
    }
}

/**
 * Individual screen card in the catalog list
 */
@Composable
private fun ScreenCard(
    screen: CatalogScreen,
    onClick: () -> Unit
) {
    Surface(
        color = surface,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, border),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category color accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(screen.category.badgeColor)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = screen.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = screen.description,
                    fontSize = 12.sp,
                    color = secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.width(8.dp))

            // Open button pill
            Surface(
                color = softSurface,
                shape = CircleShape,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "→",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }
        }
    }
}

/**
 * Floating back button that stays visible on top of ANY screen preview
 */
@Composable
private fun FloatingCatalogButton(
    screenTitle: String,
    onBackToCatalog: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(12.dp)
            .zIndex(999f),
        contentAlignment = Alignment.TopEnd
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = primaryDark.copy(alpha = 0.94f),
            shadowElevation = 8.dp,
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable { onBackToCatalog() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "←",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                )
                Text(
                    text = "Screens Menu",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/**
 * Screen Preview Host: Initializes mock interactive state for each screen
 */
@Composable
private fun ScreenPreviewHost(
    screen: CatalogScreen,
    onBackToCatalog: () -> Unit,
    onNavigateToScreen: (CatalogScreen) -> Unit
) {
    when (screen) {
        // 🌟 Onboarding
        CatalogScreen.SPLASH -> {
            SplashScreen()
        }

        CatalogScreen.ONBOARDING -> {
            OnboardingScreen(
                onFinished = { onBackToCatalog() }
            )
        }

        // 🔑 Authentication
        CatalogScreen.ROLE_SELECTION -> {
            RoleSelectionScreen(
                onCustomerClick = { onNavigateToScreen(CatalogScreen.WELCOME) },
                onProviderClick = { onNavigateToScreen(CatalogScreen.WELCOME) },
                onLoginClick = { onNavigateToScreen(CatalogScreen.LOGIN) }
            )
        }

        CatalogScreen.WELCOME -> {
            WelcomeScreen(
                onCreateAccount = { onNavigateToScreen(CatalogScreen.AUTH_METHOD_SIGNUP) },
                onLogin = { onNavigateToScreen(CatalogScreen.AUTH_METHOD_LOGIN) },
                onBack = { onBackToCatalog() }
            )
        }

        CatalogScreen.AUTH_METHOD_SIGNUP -> {
            AuthMethodScreen(
                mode = AuthMode.SIGN_UP,
                onGoogleClick = { /* Google Sign Up */ },
                onEmailClick = { onNavigateToScreen(CatalogScreen.SIGN_UP) },
                onPhoneClick = { onNavigateToScreen(CatalogScreen.PHONE_NUMBER) },
                onSwitchMode = { onNavigateToScreen(CatalogScreen.AUTH_METHOD_LOGIN) },
                onBack = { onBackToCatalog() }
            )
        }

        CatalogScreen.AUTH_METHOD_LOGIN -> {
            AuthMethodScreen(
                mode = AuthMode.LOGIN,
                onGoogleClick = { /* Google Login */ },
                onEmailClick = { onNavigateToScreen(CatalogScreen.LOGIN) },
                onPhoneClick = { onNavigateToScreen(CatalogScreen.PHONE_NUMBER) },
                onSwitchMode = { onNavigateToScreen(CatalogScreen.AUTH_METHOD_SIGNUP) },
                onBack = { onBackToCatalog() }
            )
        }

        CatalogScreen.SIGN_UP -> {
            CatalogSignUpPreview {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides rememberViewModelStoreOwner(),
                    LocalSignUpNavigator provides { destination ->
                        when (destination) {
                            SignUpNavigation.Login -> onNavigateToScreen(CatalogScreen.LOGIN)
                            is SignUpNavigation.Registered ->
                                onNavigateToScreen(CatalogScreen.FLOW_CUSTOMER_SETUP)
                        }
                    }
                ) {
                    SignUpScreen(userRole = UserRole.CUSTOMER, onBackClicked = onBackToCatalog)
                }
            }
        }

        CatalogScreen.LOGIN -> {
            CatalogSignUpPreview {
                LoginScreen(
                    onBack = { onBackToCatalog() },
                    onCreateAccount = { onNavigateToScreen(CatalogScreen.SIGN_UP) },
                    onForgotPassword = { /* Forgot password */ },
                    onLoginSuccess = { _ -> onBackToCatalog() }
                )
            }
        }

        CatalogScreen.PHONE_NUMBER -> {
            PhoneNumberScreen(
                onBack = { onBackToCatalog() },
                onSendCode = { onNavigateToScreen(CatalogScreen.VERIFY_CODE) }
            )
        }

        CatalogScreen.VERIFY_CODE -> {
            VerifyCodeScreen(
                phoneNumber = "+251 91 123 4567",
                onBack = { onBackToCatalog() },
                onChangeNumber = { onNavigateToScreen(CatalogScreen.PHONE_NUMBER) },
                onVerified = { onNavigateToScreen(CatalogScreen.CUSTOMER_PROFILE) },
                onResendCode = { /* Resend code */ },
                onVerifyCode = { true },
                onPhoneCall = { /* Phone call */ }
            )
        }

        // Profile Setup Screens (with realistic editable state)
        CatalogScreen.CUSTOMER_PROFILE -> {
            var fullName by remember { mutableStateOf("Liya Kebede") }
            var district by remember { mutableStateOf("Bole / Atlas") }
            var language by remember { mutableStateOf("English") }

            CustomerProfileSetupScreen(
                onBack = { onBackToCatalog() },
                onContinue = {

                }
            )
        }

        CatalogScreen.PROVIDER_PROFESSIONAL -> {
            var fullName by remember { mutableStateOf("Abebe Bekele") }
            var district by remember { mutableStateOf("Bole / Megenagna") }
            var language by remember { mutableStateOf("English") }
            var skills by remember {
                mutableStateOf(
                    listOf(
                        "Pipe Installation",
                        "Leak Detection",
                        "Bathroom Fitting"
                    )
                )
            }
            var price by remember { mutableStateOf("450") }
            var bio by remember { mutableStateOf("Experienced certified specialist serving the greater Addis Ababa area.") }
            var category by remember { mutableStateOf("Plumbing") }

            ProviderProfileSetUpScreen(
                fullName = fullName,
                onNameChange = { fullName = it },
                phone = "+251 91 123 4567",
                district = district,
                onDistrictChange = { district = it },
                language = language,
                onLanguageChange = { language = it },
                skills = skills,
                onSkillsChange = { skills = it },
                price = price,
                onPriceChange = { price = it },
                bio = bio,
                onBioChange = { bio = it },
                onPickPhoto = { },
                onTakePhoto = { },
                onBack = { onBackToCatalog() },
                onContinue = { onNavigateToScreen(CatalogScreen.PROVIDER_VERIFICATION) },
                category = category,
                onCategoryChanged = { category = it }
            )
        }

        CatalogScreen.PROVIDER_VERIFICATION -> {
            var docType by remember { mutableStateOf("Government ID") }

            ProviderVerificationScreen(
                selectedDocumentType = docType,
                onDocumentTypeChange = { docType = it },
                onPickDocument = { },
                onBack = { onBackToCatalog() },
                onContinue = { onNavigateToScreen(CatalogScreen.PROVIDER_AVAILABILITY) }
            )
        }

        CatalogScreen.PROVIDER_AVAILABILITY -> {
            var available by remember { mutableStateOf(true) }
            var days by remember {
                mutableStateOf((0..6).map { index ->
                    DayAvailability(index != 6, listOf(TimeRange()))
                })
            }

            ProviderAvailabilityScreen(
                availableForJobs = available,
                onAvailableForJobsChange = { available = it },
                days = days,
                onDaysChange = { days = it },
                onBack = { onBackToCatalog() },
                onContinue = { onNavigateToScreen(CatalogScreen.PROVIDER_EXPERIENCE) }
            )
        }

        CatalogScreen.PROVIDER_EXPERIENCE -> {
            var qualifications by remember {
                mutableStateOf(
                    listOf(
                        Qualification("Master Plumbing Certificate", "Addis Ababa TVET"),
                        Qualification("Electrical Safety Standard", "Ethiopian Standards Agency")
                    )
                )
            }
            var workList by remember {
                mutableStateOf(
                    listOf(
                        PreviousWork(
                            "Bole Villa Piping",
                            "Full plumbing renovation and sanitary fixtures"
                        ),
                        PreviousWork(
                            "Commercial Plaza",
                            "Emergency pipe leak repairs & maintenance"
                        )
                    )
                )
            }

            ProviderExperienceScreen(
                qualifications = qualifications,
                onRemoveQualification = { index ->
                    qualifications = qualifications.filterIndexed { i, _ -> i != index }
                },
                work = workList,
                onRemoveWork = { index ->
                    workList = workList.filterIndexed { i, _ -> i != index }
                },
                onPickCv = { },
                onPickQualificationDocument = { },
                onPickWorkPhoto = { },
                onAddQualification = { },
                onAddWork = { },
                onBack = { onBackToCatalog() },
                onContinue = { onNavigateToScreen(CatalogScreen.PROVIDER_HOME) }
            )
        }

        // 🔄 Interactive Flows
        CatalogScreen.FLOW_AUTH -> {
            CatalogSignUpPreview {
                AuthFlowExample(
                    signUpAvailable = true,
                    onAuthenticated = { onBackToCatalog() }
                )
            }
        }

        CatalogScreen.FLOW_CUSTOMER_SETUP -> {
            ProfileSetupFlow(
                isProvider = false,
                verifiedPhone = "+251 91 123 4567",
                onBackToAuth = { onBackToCatalog() },
                onComplete = { onNavigateToScreen(CatalogScreen.CUSTOMER_HOME) }
            )
        }

        CatalogScreen.FLOW_PROVIDER_SETUP -> {
            ProfileSetupFlow(
                isProvider = true,
                verifiedPhone = "+251 91 123 4567",
                onBackToAuth = { onBackToCatalog() },
                onComplete = { onNavigateToScreen(CatalogScreen.PROVIDER_HOME) }
            )
        }

        CatalogScreen.CUSTOMER_HOME -> {
            JobPostingFlow(
                initialPage = JobFlowPage.HOME
            )
        }

        CatalogScreen.PROVIDER_HOME -> {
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

        CatalogScreen.START_JOB -> {
            var showSheet by remember {
                mutableStateOf(true)
            }

            Box(Modifier.fillMaxSize()) {
                Button(
                    onClick = { showSheet = true },
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text("Open Start Job")
                }
            }

            if (showSheet) {
                StartJobSheet(
                    onDismiss = { showSheet = false },
                    onHelpMeChoose = {
                        onNavigateToScreen(CatalogScreen.DESCRIBE_ISSUE)
                    },
                    onChooseMyself = {
                        onNavigateToScreen(CatalogScreen.SERVICE_DETAILS)
                    }
                )
            }
        }

        CatalogScreen.DESCRIBE_ISSUE -> {
            JobPostingFlow(
                initialPage = JobFlowPage.DESCRIBE
            )
        }



        CatalogScreen.SERVICE_DETAILS -> {
            JobPostingFlow(
                initialPage = JobFlowPage.DETAILS
            )
        }

        CatalogScreen.POST_JOB_DETAILS -> {
            var draftState by remember {
                mutableStateOf(
                    JobDraft(
                        title = "Kitchen Sink Leak Repair",
                        category = "Plumbing",
                        tags = listOf("Plumbing", "Leak Repair"),
                        description = "My kitchen sink is leaking underneath and water collects inside the cabinet whenever I use it. The drainage pipe seems loose around the PVC joint and drips continuously when the faucet runs.",
                        aiPrefilled = true,
                        area = "Bole, Addis Ababa"
                    )
                )
            }
            PostJobDetailsScreen(
                draft = draftState,
                onDraftChange = { draftState = it },
                onBack = { onBackToCatalog() },
                onPostJob = { onNavigateToScreen(CatalogScreen.JOB_POSTED) },
                onPickPhoto = {},
                postingFee = 100
            )
        }

        CatalogScreen.FLOW_POST_JOB -> {
            JobPostingFlow()
        }

        // 🔍 Provider Discovery Screens
        CatalogScreen.MATCHING_PROVIDERS -> {
            org.lenny.project.providers.MatchingProvidersScreen(
                jobDraft = JobDraft(
                    title = "Kitchen Sink Leak Repair",
                    category = "Plumbing",
                    area = "Bole, Addis Ababa",
                    preferredDate = "Tomorrow",
                    timeWindow = "2:00 PM – 5:00 PM",
                    budgetMin = "800",
                    budgetMax = "1200"
                ),
                onProviderClick = { onNavigateToScreen(CatalogScreen.PROVIDER_PROFILE) },
                onInviteClick = { onNavigateToScreen(CatalogScreen.REVIEW_INVITATION) },
                onBack = { onBackToCatalog() }
            )
        }

        CatalogScreen.FILTER_PROVIDERS -> {
            var showFilter by remember { mutableStateOf(true) }
            Box(Modifier.fillMaxSize()) {
                Button(
                    onClick = { showFilter = true },
                    modifier = Modifier.align(Alignment.Center)
                ) { Text("Open Filter") }
            }
            if (showFilter) {
//                FilterBottomSheet(
//                    filterState = org.lenny.project.home.FilterState(),
//                    onApply = { showSheet = false },
//                    onDismiss = { showSheet = false }
//                )
                org.lenny.project.providers.components.ProviderFilterSheet(
                    current = FilterState(),
                    onApply = {
                        showFilter = false
                    },
                    onDismiss = {
                        showFilter = false
                    },
                    providerCount = { candidateFilters ->
                        org.lenny.project.providers.mockProviders.count { provider ->
                            provider.matchesFilters(candidateFilters)
                        }
                    }

                )
            }
        }

        CatalogScreen.PROVIDER_PROFILE -> {
            val sampleProvider = Provider(
                id = "p1",
                name = "Abebe Alemayehu",
                trade = "Plumber",
                rating = 4.8f,
                reviewCount = 42,
                distanceKm = 1.2f,
                area = "Bole, Addis Ababa",
                hourlyRate = 450,
                isVerified = true,
                isAvailable = true,
                serviceAreas = listOf(
                    "Bole",
                    "Kirkos",
                    "Yeka",
                    "Lideta"
                ),
                tags = listOf("Leak Repair", "Pipe Install", "Drainage"),
                bio = "Certified plumber with 8 years of experience in residential and commercial plumbing across Addis Ababa.",
                completedJobs = 127,
                responseTime = "< 30 min",
                reviews = listOf(
                    ProviderReview("r1", "Liya Kebede", 5f, "Excellent work! Fixed the leak quickly and cleanly.", "Oct 2024"),
                    ProviderReview("r2", "Dawit Tesfaye", 4f, "Professional and on time. Would recommend.", "Sep 2024")
                )
            )
            org.lenny.project.providers.ProviderProfileScreen(
                provider = sampleProvider,
                onBack = { onBackToCatalog() },
                onInvite = { onNavigateToScreen(CatalogScreen.REVIEW_INVITATION) }
            )
        }

        CatalogScreen.REVIEW_INVITATION -> {
            val sampleProvider = Provider(
                id = "p1",
                name = "Abebe Alemayehu",
                trade = "Plumber",
                rating = 4.8f,
                reviewCount = 42,
                distanceKm = 1.2f,
                area = "Bole, Addis Ababa",
                hourlyRate = 450,
                isVerified = true,
                isAvailable = true,
                tags = listOf("Leak Repair", "Pipe Install"),
                reviews = emptyList(),
                serviceAreas = listOf(
                    "Bole",
                    "Kirkos",
                    "Yeka",
                    "Lideta"
                )
            )
            ReviewServiceInvitationScreen(
                invitation = ServiceInvitation(
                    id = "inv_001",
                    provider = sampleProvider,
                    jobDraft = JobDraft(
                        title = "Kitchen Sink Leak Repair",
                        category = "Plumbing",
                        preferredDate = "Tomorrow",
                        timeWindow = "2:00 PM – 5:00 PM",
                        urgency = "Normal",
                        budgetMin = "800",
                        budgetMax = "1200",
                        area = "Bole, Addis Ababa"
                    )
                ),
                onBack = { onBackToCatalog() },
                onSend = { onNavigateToScreen(CatalogScreen.INVITATION_SENT_CONFIRMATION) }
            )
        }


        CatalogScreen.INVITATION_SENT_CONFIRMATION -> {
            JobConfirmationScreen(
                jobTitle = "Kitchen Sink Leak Repair",
                isInvitation = true,
                onTrackJob = { onNavigateToScreen(CatalogScreen.CUSTOMER_CONFIRMED_JOB) },
                onPostAnother = { onNavigateToScreen(CatalogScreen.MATCHING_PROVIDERS) }
            )
        }

        CatalogScreen.CUSTOMER_CONFIRMED_JOB -> {
            CustomerConfirmedJobScreen(
                job = sampleActiveJob(JobStatus.CONFIRMED),
                onBack = { onBackToCatalog() },
                onMarkComplete = { onNavigateToScreen(CatalogScreen.CUSTOMER_IN_PROGRESS_JOB) }
            )
        }

        CatalogScreen.CUSTOMER_IN_PROGRESS_JOB -> {
            CustomerInProgressJobScreen(
                job = sampleActiveJob(JobStatus.IN_PROGRESS),
                onBack = { onBackToCatalog() },
                onMarkComplete = { onBackToCatalog() }
            )
        }

        CatalogScreen.PROVIDER_CONFIRMED_JOB -> {
            ProviderConfirmedJobScreen(
                job = sampleActiveJob(JobStatus.CONFIRMED),
                onBack = { onBackToCatalog() },
                onMarkInProgress = { onNavigateToScreen(CatalogScreen.PROVIDER_IN_PROGRESS_JOB) }
            )
        }

        CatalogScreen.PROVIDER_IN_PROGRESS_JOB -> {
            ProviderInProgressJobScreen(
                job = sampleActiveJob(JobStatus.IN_PROGRESS),
                onBack = { onBackToCatalog() },
                onMarkComplete = { onBackToCatalog() }
            )
        }

        CatalogScreen.FLOW_FIND_PROVIDER -> {
            FindProviderFlow(
                initialJobDraft = JobDraft(
                    title = "Kitchen Sink Leak Repair",
                    category = "Plumbing",
                    area = "Bole, Addis Ababa",
                    preferredDate = "Tomorrow",
                    timeWindow = "2:00 PM – 5:00 PM",
                    budgetMin = "800",
                    budgetMax = "1200",
                    icon = Res.drawable.plumbing_icon
                ),
                onBack = { onBackToCatalog() }
            )
        }

        CatalogScreen.RECEIVED_PROPOSALS -> {
            var selectedProposal by remember { mutableStateOf<Proposal?>(null) }
            if (selectedProposal != null) {
                ProposalDetailsScreen(
                    proposal = selectedProposal!!,
                    onBack = { selectedProposal = null },
                    onViewFullProfile = { onNavigateToScreen(CatalogScreen.PROVIDER_PROFILE) },
                    onViewJobDetails = { onNavigateToScreen(CatalogScreen.SERVICE_DETAILS) },
                    onAcceptProposal = { onNavigateToScreen(CatalogScreen.CUSTOMER_CONFIRMED_JOB) },
                    onDecline = { selectedProposal = null }
                )
            } else {
                ReceivedProposalsScreen(
                    onBack = { onBackToCatalog() },
                    onSelectProposal = { proposal -> selectedProposal = proposal },
                    onViewProfile = { onNavigateToScreen(CatalogScreen.PROVIDER_PROFILE) },
                    onAcceptProposal = { onNavigateToScreen(CatalogScreen.CUSTOMER_CONFIRMED_JOB) }
                )
            }
        }

        CatalogScreen.PROPOSAL_DETAILS -> {
            ProposalDetailsScreen(
                onBack = { onBackToCatalog() },
                onViewFullProfile = { onNavigateToScreen(CatalogScreen.PROVIDER_PROFILE) },
                onViewJobDetails = { onNavigateToScreen(CatalogScreen.SERVICE_DETAILS) },
                onAcceptProposal = { onNavigateToScreen(CatalogScreen.CUSTOMER_CONFIRMED_JOB) },
                onDecline = { onBackToCatalog() }
            )
        }

        CatalogScreen.JOB_POSTED->{

            JobPostedScreen(
                jobTitle = "Kitchen Sink Leak Repair",
                category = "Plumbing",
                service = "Leak Repair",
                location = "Bole, Addis Ababa",
                budget = "ETB 800–1,200",
                jobPhoto = Res.drawable.kitchen_work_image,
                onBack = {
                    // Navigate back
                },
                onViewJob = {
                    // Navigate to Job Details
                },
                onBackHome = {
                    // Navigate to Customer Home
                }
            )

        }

        CatalogScreen.PROPOSAL_ACCEPTED ->{
            ProposalAcceptedScreen(
                details = AcceptedProposalDetails(
                    providerName = "Abebe Alemayehu",
                    providerTrade = "Plumbing Technician",
                    providerRating = 4.8f,
                    providerVerified = true,
                    agreedRate = "1,000 ETB",
                    schedule = "Oct 8, 2026 · 2–3 hours",
                    conditions = "Labor covered. Extra materials agreed before purchase."
                ),
                onContactProvider = {
                    // Open chat with provider
                },
                onViewJob = {
                    // Navigate to Job Details
                }
            )

        }

    }
}

private fun sampleActiveJob(status: JobStatus): ActiveJob {
    val provider = Provider(
        id = "p1",
        name = "Abebe Alemayehu",
        trade = "Plumber",
        rating = 4.8f,
        reviewCount = 42,
        distanceKm = 1.2f,
        area = "Bole, Addis Ababa",
        hourlyRate = 450,
        isVerified = true,
        isAvailable = true,
        tags = listOf("Leak Repair", "Pipe Install"),
        reviews = emptyList(),
        serviceAreas = listOf(
            "Bole",
            "Kirkos",
            "Yeka",
            "Lideta"
        )
    )
    return ActiveJob(
        id = "job_001",
        title = "Kitchen Sink Leak Repair",
        category = "Plumbing",
        provider = provider,
        customerName = "Dawit Tesfaye",
        status = status,
        scheduledDate = "Nov 7, 2026",
        scheduledTime = "2:00 PM – 5:00 PM",
        address = "Bole Atlas, House 42, Addis Ababa",
        agreedRate = 450,
        estimatedHours = 2,
        notes = "Please bring PVC fittings. Gate code: 1234."
    )
}
