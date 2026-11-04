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
import org.lenny.project.auth.*
import org.lenny.project.home.JobFlowPage
import org.lenny.project.home.components.JobPostingFlow
import org.lenny.project.home.components.StartJobSheet
import org.lenny.project.onboarding.OnboardingScreen
import org.lenny.project.onboarding.SplashScreen
import org.lenny.project.setup.*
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
        title = "Service Details",
        category = ScreenCategory.JOBS,
        description = "Job classification, scheduling, budget and location"
    ),

    FLOW_POST_JOB(
        title = "Full Post a Job Flow",
        category = ScreenCategory.FLOWS,
        description = "Interactive customer job posting flow"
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
            SignUpScreen(
                onBack = { onBackToCatalog() },
                onLoginClick = { onNavigateToScreen(CatalogScreen.LOGIN) },
                onSignUpSuccess = { _, _ -> onNavigateToScreen(CatalogScreen.PHONE_NUMBER) }
            )
        }

        CatalogScreen.LOGIN -> {
            LoginScreen(
                onBack = { onBackToCatalog() },
                onCreateAccount = { onNavigateToScreen(CatalogScreen.SIGN_UP) },
                onForgotPassword = { /* Forgot password */ },
                onLoginSuccess = { onBackToCatalog() }
            )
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

        // 🛠 Profile Setup Screens (with realistic editable state)
        CatalogScreen.CUSTOMER_PROFILE -> {
            var fullName by remember { mutableStateOf("Liya Kebede") }
            var district by remember { mutableStateOf("Bole / Atlas") }
            var language by remember { mutableStateOf("English") }

            CustomerProfileSetupScreen(
                fullName = fullName,
                onNameChange = { fullName = it },
                phone = "+251 91 123 4567",
                district = district,
                onDistrictChange = { district = it },
                language = language,
                onLanguageChange = { language = it },
                onPickPhoto = { },
                onTakePhoto = { },
                onBack = { onBackToCatalog() },
                onContinue = { onBackToCatalog() }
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
                onContinue = { onBackToCatalog() }
            )
        }

        // 🔄 Interactive Flows
        CatalogScreen.FLOW_AUTH -> {
            AuthFlowExample(
                onAuthenticated = { onBackToCatalog() }
            )
        }

        CatalogScreen.FLOW_CUSTOMER_SETUP -> {
            ProfileSetupFlow(
                isProvider = false,
                verifiedPhone = "+251 91 123 4567",
                onBackToAuth = { onBackToCatalog() },
                onComplete = { onBackToCatalog() }
            )
        }

        CatalogScreen.FLOW_PROVIDER_SETUP -> {
            ProfileSetupFlow(
                isProvider = true,
                verifiedPhone = "+251 91 123 4567",
                onBackToAuth = { onBackToCatalog() },
                onComplete = { onBackToCatalog() }
            )
        }

        CatalogScreen.CUSTOMER_HOME -> {
            JobPostingFlow(
                initialPage = JobFlowPage.HOME
            )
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

        CatalogScreen.FLOW_POST_JOB -> {
            JobPostingFlow()
        }

    }
}
