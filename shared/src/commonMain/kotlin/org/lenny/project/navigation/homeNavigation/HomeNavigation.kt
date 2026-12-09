package org.lenny.project.home

import org.lenny.project.home.presentation.describeissue.DescribeIssueRoute

import lenny.shared.generated.resources.navigation_unable_to_select_document
import lenny.shared.generated.resources.navigation_proposal_not_found
import lenny.shared.generated.resources.navigation_job_not_found
import lenny.shared.generated.resources.navigation_document_size_kb
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import org.lenny.project.theme.background
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.lenny.project.utils.compressImageIfNeeded
import kotlinx.serialization.Serializable
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.request_photo_failed
import lenny.shared.generated.resources.profile_action_unavailable
import lenny.shared.generated.resources.profile_saved
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.home.components.HomeBottomBar
import org.lenny.project.home.components.HomeTab
import org.lenny.project.home.components.StartJobSheet
import org.lenny.project.home.presentation.customerhome.CustomerHomeNavigation
import org.lenny.project.home.presentation.customerhome.CustomerHomeUiEvent
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsNavigation
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsUiEvent
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsViewModel
import org.lenny.project.home.presentation.customerhome.CustomerHomeViewModel
import org.lenny.project.home.presentation.providerhome.*
import org.lenny.project.jobs.CustomerBookingDetailsScreen
import org.lenny.project.jobs.CustomerConfirmedJobScreen
import org.lenny.project.jobs.CustomerInProgressJobScreen
import org.lenny.project.jobs.JobConfirmationScreen
import org.lenny.project.jobs.JobPostedScreen
import org.lenny.project.jobs.ProviderBookingDetailsScreen
import org.lenny.project.jobs.ProviderConfirmedJobScreen
import org.lenny.project.jobs.ProviderInProgressJobScreen
import org.lenny.project.jobs.ReviewServiceInvitationScreen
import org.lenny.project.jobs.JobsScreen
import org.lenny.project.jobs.JobRequestDetailsScreen
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.presentation.*
import org.lenny.project.jobs.LoadProvider
import org.lenny.project.jobs.MarketplaceLoadState
import org.lenny.project.jobs.MarketplacePage
import org.lenny.project.jobs.PostingFeeScreen
import org.lenny.project.jobs.PostingFeeTransferScreen
import org.lenny.project.jobs.PostingEligibilityDialog
import org.lenny.project.jobs.PostingFeedback
import org.lenny.project.proposals.BookingScheduleScreen
import org.lenny.project.proposals.ProposalSubmissionScreen
import org.lenny.project.proposals.ReviewSubmittedProposalScreen
import org.lenny.project.proposals.WithJobProposals
import org.lenny.project.proposals.presentation.*
import lenny.shared.generated.resources.*
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.messaging.presentation.ChatLaunchArgs
import org.lenny.project.messaging.presentation.ConversationsViewModel
import org.lenny.project.navigation.appNavigation.HomeStartDestination
import org.lenny.project.notifications.domain.InboxNotification
import org.lenny.project.notifications.domain.NotificationCategory
import org.lenny.project.profile.domain.CustomerProfileRepository
import org.lenny.project.profile.domain.ProviderProfileRepository
import org.lenny.project.profile.presentation.CustomerEditProfileScreen
import org.lenny.project.profile.presentation.ProviderEditProfileScreen
import org.lenny.project.profile.presentation.SettingsScreen
import org.lenny.project.setup.components.Gender
import org.lenny.project.setup.components.MissingPersonalInfoDialog
import org.lenny.project.setup.components.isAtLeast18YearsOld
import org.lenny.project.setup.components.toSetupGender
import org.lenny.project.setup.data.dto.ProviderOnboardingStatusResponse
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.setup.domain.model.ProviderProfessionalProfile
import org.lenny.project.proposals.AcceptedProposalDetails
import org.lenny.project.proposals.ProposalAcceptedScreen
import org.lenny.project.proposals.ProposalDetailsScreen
import org.lenny.project.proposals.ReceivedProposalsScreen
import org.lenny.project.providers.MatchingProvidersScreen
import org.lenny.project.providers.ProviderProfileContent
import org.lenny.project.providers.presentation.ProviderDetailsUiEvent
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityScreen
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetUpIdUploadScreen
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupScreen
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiEvent
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupViewModel
import org.lenny.project.setup.presentation.experience.ProviderExperienceScreen
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetUpScreen
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import org.lenny.project.setup.presentation.providerprofile.components.ProviderSetupNavigation
import org.lenny.project.setup.presentation.rememberSetupViewModelStoreOwner
import org.lenny.project.setup.presentation.verification.ProviderVerificationScreen
import org.lenny.project.support.presentation.CreateSupportRequestScreen
import org.lenny.project.support.presentation.SupportCenterScreen
import org.lenny.project.support.presentation.SupportRequestDetailScreen

@Composable
fun HomeNavigation(
    startDestination: HomeStartDestination,
    onLogout: () -> Unit,
    onSetupComplete: () -> Unit,
    modifier: Modifier = Modifier,
    pushConversationId: String? = null,
    onPushChatConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()

    val currentDestination = backStackEntry?.destination
    LaunchedEffect(pushConversationId, currentDestination != null) {
        if (pushConversationId != null && currentDestination != null) {
            navController.navigate(ChatRoute(conversationId = pushConversationId)) { launchSingleTop = true }
            onPushChatConsumed()
        }
    }

    val showProviderBottomBar =
        currentDestination?.hasRoute<ProviderHome>() == true ||
            currentDestination?.hasRoute<ProviderEditProfile>() == true ||
            currentDestination?.hasRoute<ProviderJobs>() == true
    val mainSessionStore = koinInject<MainSessionStore>()
    val user by mainSessionStore.authUserFlow.collectAsStateWithLifecycle()
    val cachedPreferences by mainSessionStore.appPreferencesFlow.collectAsStateWithLifecycle()
    val notificationsModel = user?.let { account ->
        koinViewModel<org.lenny.project.notifications.presentation.NotificationsViewModel>(
            key = "notifications-${account.id}",
            parameters = { parametersOf(account.id) }
        )
    }
    val hasUnreadNotifications = notificationsModel?.let { model ->
        val notificationsState by model.uiState.collectAsStateWithLifecycle()
        notificationsState.unreadCount > 0
    } ?: false
    // A factory instance is retained only for this account's home session.
    val isProfileDestination = currentDestination?.hasRoute<CustomerEditProfile>() == true ||
        currentDestination?.hasRoute<ProviderEditProfile>() == true
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val unavailableMessage = stringResource(Res.string.profile_action_unavailable)
    val supportUnavailableMessage = stringResource(Res.string.notifications_support_unavailable)
    val savedMessage = stringResource(Res.string.profile_saved)
    val isProviderMode = when (startDestination) {
        HomeStartDestination.PROVIDER_PROFILE_SETUP,
        HomeStartDestination.PROVIDER_VERIFICATION,
        HomeStartDestination.PROVIDER_AVAILABILITY,
        HomeStartDestination.PROVIDER_EXPERIENCE,
        HomeStartDestination.PROVIDER_HOME -> true
        else -> user?.roles?.contains(AccountRole.SERVICE_PROVIDER) == true &&
            user?.roles?.contains(AccountRole.CUSTOMER) != true
    }
    var profileLeaveHandler by remember { mutableStateOf<((() -> Unit) -> Unit)?>(null) }
    fun navigateHomeTab(route: Any, isProvider: Boolean = showProviderBottomBar) {
        val navigate: () -> Unit = {
            navController.navigate(route) {
                popUpTo(if (isProvider) ProviderHome else CustomerHome) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        if (isProfileDestination) profileLeaveHandler?.invoke(navigate) ?: navigate() else navigate()
    }
    val selectedTab: HomeTab? = when {
        currentDestination?.hasRoute<CustomerHome>() == true ||
            currentDestination?.hasRoute<ProviderHome>() == true -> HomeTab.HOME
        currentDestination?.hasRoute<CustomerJobs>() == true ||
            currentDestination?.hasRoute<ProviderJobs>() == true -> HomeTab.JOBS
        currentDestination?.hasRoute<CustomerEditProfile>() == true ||
            currentDestination?.hasRoute<ProviderEditProfile>() == true -> HomeTab.PROFILE
        else -> null
    }
    val onProfileActionUnavailable: () -> Unit = {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(unavailableMessage)
        }
    }

    val initialDestination = remember {
        startDestination.toNavigationRoute()
    }

    val customerSetupViewModel: CustomerProfileSetupViewModel? = if (startDestination in setOf(
        HomeStartDestination.CUSTOMER_PROFILE_SETUP,
        HomeStartDestination.CUSTOMER_ID_UPLOAD
    )) {
        koinViewModel(
            viewModelStoreOwner = rememberSetupViewModelStoreOwner(),
            key = "customer-setup-${user?.id}"
        )
    } else null

    val activeJobs = remember {
        mutableStateMapOf<String, ActiveJob>()
    }
    var openCustomerActiveTabNonce by remember { mutableStateOf(0) }

    // Back Navigation

    val onBack: () -> Unit = {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            onLogout()
        }
    }
    val providerSetupViewModel: ProviderSetupViewModel? = if (startDestination in setOf(
        HomeStartDestination.PROVIDER_PROFILE_SETUP, HomeStartDestination.PROVIDER_AVAILABILITY,
        HomeStartDestination.PROVIDER_EXPERIENCE, HomeStartDestination.PROVIDER_VERIFICATION
    )) {
        koinViewModel(viewModelStoreOwner = rememberSetupViewModelStoreOwner(), key = "provider-setup-${user?.id}")
    } else null

    providerSetupViewModel?.let { model ->
        val setupState by model.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(model, setupState.navigation) {
            when (val navigation = model.takeNavigation()) {
                is ProviderSetupNavigation.Step -> {
                    val route = when (navigation.step) {
                        ProviderSetupStep.PROFILE -> ProviderProfileSetup
                        ProviderSetupStep.AVAILABILITY -> ProviderAvailability
                        ProviderSetupStep.EXPERIENCE -> ProviderExperience
                        ProviderSetupStep.VERIFICATION -> ProviderVerification
                    }
                    if (!navController.popBackStack(route, inclusive = false)) {
                        navController.navigate(route) { launchSingleTop = true }
                    }
                }
                ProviderSetupNavigation.Exit -> onBack()
                ProviderSetupNavigation.Finished -> onSetupComplete()
                null -> Unit
            }
        }
    }
    var jobDraft by remember {
        mutableStateOf(JobDraft())
    }
    var isFindProviderFlow by remember {
        mutableStateOf(false)
    }
    var invitedProviderIds by remember {
        mutableStateOf(emptySet<String>())
    }
    val jobsRepository: org.lenny.project.jobs.domain.repository.JobsRepository = koinInject()
    val apiService: Service = koinInject()
    val customerSetupRepository: CustomerSetupRepository = koinInject()
    val customerProfileRepository: CustomerProfileRepository = koinInject()
    val providerProfileRepository: ProviderProfileRepository = koinInject()

    var showMissingPersonalInfoDialog by remember(user?.id, startDestination) { mutableStateOf(false) }
    var missingInfoDob by remember(user?.id, startDestination) { mutableStateOf("") }
    var missingInfoGender by remember(user?.id, startDestination) { mutableStateOf<Gender?>(null) }
    var missingInfoDobError by remember(user?.id, startDestination) { mutableStateOf<StringResource?>(null) }
    var missingInfoGenderError by remember(user?.id, startDestination) { mutableStateOf<StringResource?>(null) }
    var missingInfoSubmitError by remember(user?.id, startDestination) { mutableStateOf<String?>(null) }
    var isSavingMissingInfo by remember(user?.id, startDestination) { mutableStateOf(false) }
    var existingCustomerProfile by remember(user?.id, startDestination) { mutableStateOf<CustomerProfile?>(null) }
    var existingProviderProfile by remember(user?.id, startDestination) { mutableStateOf<ProviderProfessionalProfile?>(null) }

    LaunchedEffect(user?.id, startDestination) {
        if (user == null) return@LaunchedEffect
        when (startDestination) {
            HomeStartDestination.CUSTOMER_HOME -> {
                try {
                    val onboarding = customerSetupRepository.getOnboarding()
                    if (!onboarding.dateOfBirthProvided || !onboarding.genderProvided) {
                        val profile = customerProfileRepository.getProfile()
                        existingCustomerProfile = profile
                        missingInfoDob = profile.dateOfBirth.orEmpty()
                        missingInfoGender = profile.gender?.toSetupGender()
                        showMissingPersonalInfoDialog = true
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            HomeStartDestination.PROVIDER_HOME -> {
                try {
                    val response = apiService.getProviderOnboarding()
                    if (response.status.isSuccess()) {
                        val onboarding = response.body<ProviderOnboardingStatusResponse>()
                        val requirements = onboarding.requirements
                        if (requirements != null &&
                            (!requirements.dateOfBirthProvided || !requirements.genderProvided)
                        ) {
                            val profile = providerProfileRepository.getProfile()
                            existingProviderProfile = profile
                            missingInfoDob = profile.dateOfBirth.orEmpty()
                            missingInfoGender = profile.gender?.toSetupGender()
                            showMissingPersonalInfoDialog = true
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            else -> Unit
        }
    }

    val bottomBarPlaceholder: @Composable () -> Unit = {
        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(80.dp)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .windowInsetsPadding(
                WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {

        // Keep all your existing destinations.

        NavHost(
            modifier = Modifier.fillMaxSize(),
            navController = navController,
            startDestination = initialDestination,
            enterTransition = {
                val fromIndex = initialState.destination.homeTabIndex()
                val toIndex = targetState.destination.homeTabIndex()
                if (fromIndex != null && toIndex != null) {
                    val direction = if (toIndex >= fromIndex) {
                        AnimatedContentTransitionScope.SlideDirection.Start
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.End
                    }
                    slideIntoContainer(
                        towards = direction,
                        animationSpec = tween(250, easing = FastOutSlowInEasing)
                    )
                } else {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                }
            },
            exitTransition = {
                val fromIndex = initialState.destination.homeTabIndex()
                val toIndex = targetState.destination.homeTabIndex()
                if (fromIndex != null && toIndex != null) {
                    val direction = if (toIndex >= fromIndex) {
                        AnimatedContentTransitionScope.SlideDirection.Start
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.End
                    }
                    slideOutOfContainer(
                        towards = direction,
                        animationSpec = tween(250, easing = FastOutSlowInEasing)
                    )
                } else {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                }
            },
            popEnterTransition = {
                val fromIndex = initialState.destination.homeTabIndex()
                val toIndex = targetState.destination.homeTabIndex()
                if (fromIndex != null && toIndex != null) {
                    val direction = if (toIndex >= fromIndex) {
                        AnimatedContentTransitionScope.SlideDirection.Start
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.End
                    }
                    slideIntoContainer(
                        towards = direction,
                        animationSpec = tween(250, easing = FastOutSlowInEasing)
                    )
                } else {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                }
            },
            popExitTransition = {
                val fromIndex = initialState.destination.homeTabIndex()
                val toIndex = targetState.destination.homeTabIndex()
                if (fromIndex != null && toIndex != null) {
                    val direction = if (toIndex >= fromIndex) {
                        AnimatedContentTransitionScope.SlideDirection.Start
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.End
                    }
                    slideOutOfContainer(
                        towards = direction,
                        animationSpec = tween(250, easing = FastOutSlowInEasing)
                    )
                } else {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                }
            }
        ) {

            composable<NotificationsRoute> {
                notificationsModel?.let { model ->
                    org.lenny.project.notifications.NotificationsScreen(
                        viewModel = model,
                        onBack = onBack,
                        onNavigate = { notification ->
                            navigateFromNotification(
                                notification = notification,
                                isProviderMode = isProviderMode,
                                navController = navController,
                                onSupportUnavailable = {
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(supportUnavailableMessage)
                                    }
                                }
                            )
                        }
                    )
                }
            }

            composable<ConversationsRoute> {
                val model: ConversationsViewModel = koinViewModel(
                    key = "conversations-${user?.id}"
                )
                org.lenny.project.messaging.presentation.ConversationsScreen(
                    viewModel = model,
                    onBack = onBack,
                    onOpenChat = { conversationId, counterpartName ->
                        navController.navigate(
                            ChatRoute(
                                conversationId = conversationId,
                                counterpartName = counterpartName
                            )
                        ) { launchSingleTop = true }
                    }
                )
            }

            composable<ChatRoute> { entry ->
                val route = entry.toRoute<ChatRoute>()
                val launchArgs = ChatLaunchArgs(
                    conversationId = route.conversationId,
                    bookingId = route.bookingId,
                    requestId = route.requestId,
                    proposalId = route.proposalId,
                    counterpartAccountId = route.counterpartAccountId,
                    counterpartName = route.counterpartName
                )
                val model: org.lenny.project.messaging.presentation.ChatViewModel = koinViewModel(
                    key = "chat-${user?.id}-${route.conversationId ?: route.bookingId ?: route.requestId ?: route.proposalId ?: route.counterpartAccountId}",
                    parameters = { parametersOf(launchArgs) }
                )
                org.lenny.project.messaging.presentation.ChatScreen(
                    viewModel = model,
                    onBack = onBack
                )
            }

            // Customer Setup


            composable<CustomerProfileSetup> {
                val setupViewModel = requireNotNull(customerSetupViewModel)
                CustomerProfileSetupScreen(
                    viewModel = setupViewModel,
                    onBack = onBack,
                    onContinue = {
                        navController.navigate(CustomerIdUpload) {
                            popUpTo<CustomerProfileSetup> {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable<CustomerIdUpload> {
                val setupViewModel = requireNotNull(customerSetupViewModel)

                val state by setupViewModel.uiState
                    .collectAsStateWithLifecycle()
                LaunchedEffect(state.isLoading, state.hasUploadedPhoto) {
                    if (!state.isLoading && !state.hasUploadedPhoto) {
                        setupViewModel.editProfile()
                        navController.navigate(CustomerProfileSetup) {
                            popUpTo<CustomerIdUpload> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                LaunchedEffect(state.verificationSubmitted) {
                    if (state.verificationSubmitted) {
                        onSetupComplete()
                    }
                }

                val documentSelectionError = stringResource(Res.string.navigation_unable_to_select_document)
                val documentPicker = rememberFilePickerLauncher(
                    type = FileKitType.File(
                        "pdf", "jpg", "jpeg", "png"
                    ),
                    onError = { error ->
                        setupViewModel.onEvent(
                            CustomerProfileSetupUiEvent.ErrorOccurred(
                                error.message ?: documentSelectionError
                            )
                        )
                    }
                ) { file ->
                    if (file != null) {
                        setupViewModel.selectVerificationDocument(file)
                    }
                }

                CustomerProfileSetUpIdUploadScreen(
                    selectedDocumentType = state.selectedDocumentType,

                    onDocumentTypeChange = {
                        setupViewModel.onEvent(
                            CustomerProfileSetupUiEvent.DocumentTypeChanged(it)
                        )
                    },

                    selectedFileName = state.selectedDocument?.name,
                    selectedFileSize = state.selectedDocumentSizeBytes?.let {
                        stringResource(Res.string.navigation_document_size_kb, it / 1024)
                    } ?: "",

                    onPickDocument = {
                        documentPicker.launch()
                    },

                    onRemoveDocument = {
                        setupViewModel.onEvent(
                            CustomerProfileSetupUiEvent.DocumentChanged(null)
                        )
                    },

                    onBack = {
                        setupViewModel.editProfile()
                        navController.navigate(CustomerProfileSetup) {
                            popUpTo<CustomerIdUpload> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onSubmit = { setupViewModel.submitVerification() },
                    onKycCompleted = { onSetupComplete() },

                    isSubmitting = state.isLoading || state.isSubmittingVerification,
                    errorMessage = state.verificationIssues.map { org.lenny.project.setup.presentation.setupIssueText(it) }
                        .takeIf { it.isNotEmpty() }?.joinToString("\n")
                        ?: state.verificationError?.let { stringResource(it) },
                )
            }

            // One ViewModel is scoped to the entire provider setup flow.
            composable<ProviderProfileSetup> {
                ProviderProfileSetUpScreen(viewModel = requireNotNull(providerSetupViewModel))
            }
            composable<ProviderAvailability> {
                ProviderAvailabilityScreen(viewModel = requireNotNull(providerSetupViewModel))
            }
            composable<ProviderExperience> {
                ProviderExperienceScreen(viewModel = requireNotNull(providerSetupViewModel))
            }
            composable<ProviderVerification> {
                ProviderVerificationScreen(viewModel = requireNotNull(providerSetupViewModel))
            }

            // Customer Home

            // Customer Home

            composable<CustomerHome> {

                var showStartJobSheet by remember {
                    mutableStateOf(false)
                }

                val homeViewModel: CustomerHomeViewModel = koinViewModel()
                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    homeViewModel.onEvent(CustomerHomeUiEvent.RefreshBookedJobs)
                    notificationsModel?.onEvent(org.lenny.project.notifications.presentation.NotificationsUiEvent.Refresh)
                }
                LaunchedEffect(homeViewModel, homeState.navigation) {
                    when (val navigation = homeViewModel.takeNavigation()) {
                        CustomerHomeNavigation.Logout -> onLogout()
                        CustomerHomeNavigation.PostJob -> {
                            jobDraft = JobDraft()
                            invitedProviderIds = emptySet()
                            isFindProviderFlow = false
                            showStartJobSheet = true
                        }
                        CustomerHomeNavigation.FindProvider -> {
                            jobDraft = JobDraft()
                            invitedProviderIds = emptySet()
                            isFindProviderFlow = true
                            showStartJobSheet = true
                        }
                        CustomerHomeNavigation.OpenAllJobs -> {
                            openCustomerActiveTabNonce++
                            navigateHomeTab(CustomerJobs)
                        }
                        is CustomerHomeNavigation.OpenJob -> {
                            navigation.job.id?.takeIf { it.isNotBlank() }?.let { bookingId ->
                                navController.navigate(CustomerBookingDetails(bookingId))
                            }
                        }
                        is CustomerHomeNavigation.OpenCategory -> {
                            jobDraft = JobDraft(category = navigation.name, categoryId = navigation.categoryId)
                            invitedProviderIds = emptySet()
                            isFindProviderFlow = true
                            showStartJobSheet = true
                        }
                        null -> Unit
                    }
                }
                CustomerHomeScreen(
                    viewModel = homeViewModel,
                    onNotificationsClick = { navController.navigate(NotificationsRoute) { launchSingleTop = true } },
                    hasUnreadNotifications = hasUnreadNotifications,
                    bottomBar = bottomBarPlaceholder
                )

                if (showStartJobSheet) {
                    StartJobSheet(
                        onDismiss = {
                            showStartJobSheet = false
                        },
                        onHelpMeChoose = {
                            showStartJobSheet = false
                            navController.navigate(DescribeIssue)
                        },
                        onChooseMyself = {
                            showStartJobSheet = false
                            navController.navigate(ServiceDetails)
                        }
                    )
                }
            }
            composable<CustomerJobs> {
                val model: JobsViewModel = koinViewModel(
                    key = "customer-jobs-${user?.id}",
                    parameters = { parametersOf(JobsRole.CUSTOMER, user?.id.orEmpty()) }
                )
                LaunchedEffect(openCustomerActiveTabNonce) {
                    if (openCustomerActiveTabNonce > 0) {
                        model.onEvent(org.lenny.project.jobs.presentation.JobsUiEvent.CustomerTabSelected(
                            org.lenny.project.jobs.domain.model.CustomerJobsTab.ACTIVE
                        ))
                    }
                }
                JobsScreen(
                    role = JobsRole.CUSTOMER,
                    viewModel = model,
                    onJobClick = { jobId -> navController.navigate(JobRequestDetails(jobId)) },
                    onBookingClick = { bookingId -> navController.navigate(CustomerBookingDetails(bookingId)) },
                    onProviderProfile = { navController.navigate(ProviderProfile(it, allowInvite = false)) },
                    onMessagesClick = { navController.navigate(ConversationsRoute) { launchSingleTop = true } },
                    bottomBar = bottomBarPlaceholder
                )
            }
            composable<ProviderJobs> {
                val model: JobsViewModel = koinViewModel(
                    key = "provider-jobs-${user?.id}",
                    parameters = { parametersOf(JobsRole.PROVIDER, user?.id.orEmpty()) }
                )
                JobsScreen(
                    JobsRole.PROVIDER,
                    model,
                    onVerificationClick = { navController.navigate(ProviderEditProfile) { launchSingleTop = true } },
                    onBookingClick = { navController.navigate(ProviderBookingDetails(it)) },
                    onJobClick = { navController.navigate(JobRequestDetails(it, isProvider = true)) },
                    onOpenInvitation = { requestId, invitationId ->
                        navController.navigate(JobRequestDetails(requestId, isProvider = true, invitationId = invitationId))
                    },
                    onMessagesClick = { navController.navigate(ConversationsRoute) { launchSingleTop = true } },
                    bottomBar = bottomBarPlaceholder
                )
            }
            composable<ProviderBookingDetails> { entry ->
                val route = entry.toRoute<ProviderBookingDetails>()
                val model: JobsViewModel = koinViewModel(
                    key = "provider-booking-${user?.id}-${route.bookingId}",
                    parameters = { parametersOf(JobsRole.PROVIDER, user?.id.orEmpty(), JobsDetailTarget("", null, route.bookingId)) }
                )
                ProviderBookingDetailsScreen(
                    bookingId = route.bookingId,
                    viewModel = model,
                    onBack = onBack,
                    onCustomerProfile = { requestId, invitationId -> navController.navigate(CustomerProfileRoute(requestId, invitationId)) },
                    onViewFullInfo = { job -> navController.navigate(JobRequestDetails(job.id, isProvider = true, invitationId = job.invitationId)) },
                    onMessageCustomer = { bookingId, name ->
                        navController.navigate(ChatRoute(bookingId = bookingId, counterpartName = name)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<JobRequestDetails> { entry ->
                val route = entry.toRoute<JobRequestDetails>()
                val role = if (route.isProvider) JobsRole.PROVIDER else JobsRole.CUSTOMER
                val model: JobsViewModel = koinViewModel(
                    key = "job-request-${user?.id}",
                    parameters = { parametersOf(role, user?.id.orEmpty(), JobsDetailTarget(route.jobId, route.invitationId)) }
                )
                JobRequestDetailsScreen(
                    route.jobId,
                    role,
                    model,
                    onBack = onBack,
                    onProposals = { navController.navigate(ReceivedProposals(it)) },
                    onSubmitProposal = { navController.navigate(SubmitProposal(it.id, it.invitationId)) },
                    onReviewProposal = { navController.navigate(ReviewSubmittedProposal(it.id, it.invitationId)) },
                    onPostingFee = { navController.navigate(PostingFeeRoute(it)) },
                    onProviderProfile = { navController.navigate(ProviderProfile(it, allowInvite = false)) },
                    onCustomerProfile = { requestId, invitationId -> navController.navigate(CustomerProfileRoute(requestId, invitationId)) },
                    onInviteMore = { job, loadedImages ->
                        coroutineScope.launch {
                            val matchingInvitedIds = try {
                                val accountId = user?.id.orEmpty()
                                val existing = if (accountId.isNotBlank()) {
                                    jobsRepository.observeJobs(JobsRole.CUSTOMER, accountId).firstOrNull().orEmpty()
                                } else emptyList()
                                val inactiveStatuses = setOf("CANCELLED", "CANCELED", "DECLINED", "WITHDRAWN", "EXPIRED")
                                existing.filter {
                                    it.kind == org.lenny.project.jobs.domain.model.JobsTab.INVITED &&
                                        it.categoryId == job.categoryId &&
                                        it.preferredDate == job.preferredDate &&
                                        it.description == job.description &&
                                        it.status.uppercase() !in inactiveStatuses &&
                                        it.invitationStatus?.uppercase() !in inactiveStatuses
                                }.mapNotNull { it.providerId }.toSet()
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                emptySet()
                            }
                            val photos = job.attachments
                                .filter { it.contentType.startsWith("image/") }
                                .mapIndexedNotNull { index, attachment ->
                                    val bytes = loadedImages[attachment.id]?.bytes ?: try {
                                        jobsRepository.loadImage(attachment.id)
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (_: Exception) {
                                        null
                                    }
                                    bytes?.let {
                                        JobPhoto(
                                            id = index + 1,
                                            label = attachment.filename,
                                            bytes = it
                                        )
                                    }
                                }
                            invitedProviderIds = matchingInvitedIds + setOfNotNull(job.providerId)
                            jobDraft = JobDraft(
                                description = job.description,
                                title = job.title,
                                category = job.category,
                                categoryId = job.categoryId,
                                preferredDate = job.preferredDate,
                                timeWindow = listOfNotNull(job.preferredStartTime, job.preferredEndTime)
                                    .joinToString(" - ")
                                    .ifBlank { job.timeWindow },
                                urgency = job.urgency?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Normal",
                                budgetMin = job.budgetMin,
                                budgetMax = job.budgetMax,
                                area = job.location,
                                instructions = job.instructions,
                                photos = photos,
                                exactLocation = job.exactLocation.orEmpty(),
                                locationUrl = job.locationUrl
                            )
                            isFindProviderFlow = true
                            navController.navigate(MatchingProviders) { launchSingleTop = true }
                        }
                    }
                )
            }
            composable<CustomerProfileRoute> { entry ->
                val route = entry.toRoute<CustomerProfileRoute>()
                org.lenny.project.customers.presentation.ProviderCustomerProfileScreen(route.requestId, route.invitationId, onBack)
            }
            composable<CustomerEditProfile> {
                CustomerEditProfileScreen(
                    onLogout = onLogout,
                    onBack = onBack,
                    onUnavailable = onProfileActionUnavailable,
                    registerLeaveGuard = { profileLeaveHandler = it },
                    onSaved = { snackbarHostState.showSnackbar(savedMessage) },
                    onOpenSettings = { navController.navigate(ProfileSettings) },
                    bottomBar = bottomBarPlaceholder
                )
            }
            composable<ProviderEditProfile> {
                ProviderEditProfileScreen(
                    onLogout = onLogout,
                    onBack = onBack,
                    onUnavailable = onProfileActionUnavailable,
                    registerLeaveGuard = { profileLeaveHandler = it },
                    onSaved = { snackbarHostState.showSnackbar(savedMessage) },
                    onOpenSettings = { navController.navigate(ProfileSettings) },
                    bottomBar = bottomBarPlaceholder
                )
            }
            composable<ProfileSettings> {
                SettingsScreen(
                    onBack = onBack,
                    onLogout = onLogout,
                    onHelp = { navController.navigate(SupportCenterRoute) { launchSingleTop = true } },
                    onSaved = { snackbarHostState.showSnackbar(savedMessage) }
                )
            }
            composable<SupportCenterRoute> {
                SupportCenterScreen(
                    onBack = onBack,
                    onCreateRequest = {
                        navController.navigate(CreateSupportRequestRoute()) { launchSingleTop = true }
                    },
                    onRequestClick = { requestId ->
                        navController.navigate(SupportRequestDetailRoute(requestId)) { launchSingleTop = true }
                    }
                )
            }
            composable<CreateSupportRequestRoute> { entry ->
                val route = entry.toRoute<CreateSupportRequestRoute>()
                CreateSupportRequestScreen(
                    bookingId = route.bookingId,
                    onBack = onBack,
                    onRequestCreated = { requestId ->
                        navController.navigate(SupportRequestDetailRoute(requestId)) {
                            popUpTo<CreateSupportRequestRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<SupportRequestDetailRoute> { entry ->
                val route = entry.toRoute<SupportRequestDetailRoute>()
                SupportRequestDetailScreen(
                    requestId = route.requestId,
                    onBack = onBack
                )
            }
            composable<DescribeIssue> {
                val photoFailure = stringResource(lenny.shared.generated.resources.Res.string.request_photo_failed)
                val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
                    if (file != null) coroutineScope.launch {
                        try {
                            val rawBytes = file.readBytes()
                            val ext = file.name.substringAfterLast('.', "").lowercase()
                            val rawMime = when (ext) {
                                "png" -> "image/png"
                                "heic", "heif" -> "image/heic"
                                "webp" -> "image/webp"
                                else -> "image/jpeg"
                            }
                            val compressed = compressImageIfNeeded(rawBytes, file.name, rawMime)
                            jobDraft = jobDraft.copy(photos = jobDraft.photos + JobPhoto(
                                id = kotlin.random.Random.nextInt(1, Int.MAX_VALUE),
                                label = compressed.fileName, bytes = compressed.bytes
                            ))
                        } catch (error: CancellationException) { throw error }
                        catch (_: Exception) { snackbarHostState.showSnackbar(photoFailure) }
                    }
                }

                DescribeIssueRoute(
                    description = jobDraft.description,
                    onDescriptionChange = {
                        jobDraft = jobDraft.copy(
                            description = it
                        )
                    },
                    photos = jobDraft.photos,
                    onAddPhoto = {
                        photoPicker.launch()
                    },
                    onRemovePhoto = { photo ->
                        jobDraft = jobDraft.copy(
                            photos = jobDraft.photos - photo
                        )
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    onDetails = { description, category ->
                        jobDraft = jobDraft.copy(
                            description = description,
                            category = category?.name.orEmpty(),
                            categoryId = category?.id.orEmpty(),
                            aiPrefilled = category != null
                        )
                        navController.navigate(ServiceDetails)
                    }
                )
            }
            composable<ProviderHome> {
                val model: ProviderHomeViewModel = koinViewModel()
                val state by model.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(model, state.navigation) {
                    when (val navigation = model.takeNavigation()) {
                        ProviderHomeNavigation.Logout -> onLogout()
                        is ProviderHomeNavigation.OpenJob -> {
                            val job = navigation.job
                            activeJobs[job.id] = job
                            if (job.status == JobStatus.IN_PROGRESS) {
                                navController.navigate(ProviderInProgressJob(job.id))
                            } else {
                                navController.navigate(ProviderConfirmedJob(job.id))
                            }
                        }
                        ProviderHomeNavigation.ChangeDistrict -> Unit // Existing district selector is not connected yet.
                        null -> Unit
                    }
                }
                val jobs: JobsViewModel = koinViewModel(
                    key = "provider-home-requests-${user?.id}",
                    parameters = { parametersOf(JobsRole.PROVIDER, user?.id.orEmpty()) }
                )
                val jobsState by jobs.uiState.collectAsStateWithLifecycle()
                androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    jobs.onEvent(JobsUiEvent.Retry)
                    notificationsModel?.onEvent(org.lenny.project.notifications.presentation.NotificationsUiEvent.Refresh)
                }
                ProviderHomeScreen(
                    viewModel = model,
                    onVerificationClick = { navController.navigate(ProviderEditProfile) { launchSingleTop = true } },
                    jobsState = jobsState,
                    onOpenRequest = { request ->
                        navController.navigate(JobRequestDetails(request.id, isProvider = true, invitationId = request.invitationId))
                    },
                    onRetryJobs = { jobs.onEvent(JobsUiEvent.Retry) },
                    onRefreshJobs = { jobs.onEvent(JobsUiEvent.Refresh) },
                    onNotificationsClick = { navController.navigate(NotificationsRoute) { launchSingleTop = true } },
                    hasUnreadNotifications = hasUnreadNotifications,
                    bottomBar = bottomBarPlaceholder
                )
            }
            composable<ServiceDetails> {
                val model: ServiceDetailsViewModel = koinViewModel()
                val posting: PostingViewModel = koinViewModel()
                val state by model.uiState.collectAsStateWithLifecycle()
                val postingState by posting.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(jobDraft, isFindProviderFlow) {
                    model.onEvent(ServiceDetailsUiEvent.InitDraft(jobDraft, isPostJob = !isFindProviderFlow))
                }
                LaunchedEffect(model) {
                    model.effects.collect { navigation ->
                        when (navigation) {
                            is ServiceDetailsNavigation.MatchingProviders -> {
                                jobDraft = navigation.draft
                                navController.navigate(MatchingProviders)
                            }
                            is ServiceDetailsNavigation.PostJobDetails -> {
                                jobDraft = navigation.draft
                                posting.onEvent(PostingUiEvent.CreateDraft(navigation.draft))
                            }
                            ServiceDetailsNavigation.Back -> {
                                navController.popBackStack()
                            }
                            ServiceDetailsNavigation.ChangeArea -> {
                                // Area selector
                            }
                            null -> Unit
                        }
                    }
                }
                LaunchedEffect(posting) {
                    posting.effects.collect {
                        if (it is PostingEffect.DraftCreated) {
                            navController.navigate(PostingFeeRoute(it.requestId)) {
                                popUpTo<CustomerHome> { inclusive = false }
                            }
                        }
                    }
                }
                PostingEligibilityDialog(postingState) {
                    posting.onEvent(PostingUiEvent.DismissEligibilityDialog)
                }
                ServiceDetailsScreen(
                    viewModel = model,
                    submitting = postingState.isWorking,
                    submissionFeedback = { PostingFeedback(postingState) }
                )
            }
            composable<PostingFeeRoute> { entry ->
                val route = entry.toRoute<PostingFeeRoute>()
                PostingFeeScreen(
                    requestId = route.requestId,
                    onBack = onBack,
                    onPayClick = { amount, currency ->
                        navController.navigate(PostingFeeTransferRoute(route.requestId, amount, currency))
                    },
                    onPublished = {
                        navController.navigate(JobPosted(it)) {
                            popUpTo<PostingFeeRoute> { inclusive = true }
                        }
                    }
                )
            }
            composable<PostingFeeTransferRoute> { entry ->
                val route = entry.toRoute<PostingFeeTransferRoute>()
                PostingFeeTransferScreen(
                    requestId = route.requestId,
                    amount = route.amount,
                    currency = route.currency,
                    onBack = onBack,
                    onDone = { navController.popBackStack() }
                )
            }
            composable<JobPosted> { entry ->
                val route = entry.toRoute<JobPosted>()
                val model: JobsViewModel = koinViewModel(
                    parameters = { parametersOf(JobsRole.CUSTOMER, user?.id.orEmpty(), JobsDetailTarget(route.requestId, null)) }
                )
                val state by model.uiState.collectAsStateWithLifecycle()
                val job = state.jobs.firstOrNull()
                if (job == null) {
                    MarketplacePage(stringResource(Res.string.home_job_posting_fee), onBack) {
                        MarketplaceLoadState(state.isLoading, state.loadFailed) { model.onEvent(JobsUiEvent.Retry) }
                    }
                } else {
                    JobPostedScreen(
                        jobTitle = job.title,
                        category = job.category,
                        service = job.services.firstOrNull().orEmpty(),
                        location = job.location,
                        budget = org.lenny.project.jobs.components.requestBudget(job),
                        onBack = onBack,
                        onViewJob = { navController.navigate(JobRequestDetails(job.id)) },
                        onBackHome = { navController.popBackStack<CustomerHome>(inclusive = false) }
                    )
                }
            }
            composable<MatchingProviders> {
                MatchingProvidersScreen(
                    jobDraft = jobDraft,
                    invitedProviderIds = invitedProviderIds,
                    onProviderClick = { provider ->
                        navController.navigate(
                            ProviderProfile(provider.id, categoryId = jobDraft.categoryId.ifBlank { null })
                        )
                    },
                    onInviteClick = { provider ->
                        navController.navigate(
                            ReviewInvitation(provider.id)
                        )
                    },
                    onBack = { navController.popBackStack() },
                    onEditRequest = {
                        if (!navController.popBackStack<ServiceDetails>(inclusive = false)) {
                            navController.navigate(ServiceDetails) { launchSingleTop = true }
                        }
                    }
                )
            }
            composable<ProviderProfile> { entry ->
                val route = entry.toRoute<ProviderProfile>()
                LoadProvider(route.providerId, onBack, fullProfile = true) { provider, profile, onProfileEvent ->
                    ProviderProfileContent(
                        provider = provider,
                        onBack = onBack,
                        onInvite = { navController.navigate(ReviewInvitation(it.id)) },
                        showInvite = route.allowInvite,
                        isInvited = route.providerId in invitedProviderIds,
                        categoryId = route.categoryId,
                        upcomingSlots = profile.upcomingSlots,
                        availabilityExpanded = profile.availabilityExpanded,
                        onToggleAvailability = { onProfileEvent(ProviderDetailsUiEvent.ToggleAvailability) },
                        selectedWorkIndex = profile.selectedWorkIndex,
                        onViewWork = { onProfileEvent(ProviderDetailsUiEvent.ViewWorkSample(it)) },
                        onDismissWork = { onProfileEvent(ProviderDetailsUiEvent.DismissWorkSample) },
                        reviewsLoading = profile.reviewsLoading,
                        reviewsFailed = profile.reviewsFailed,
                        onRetryReviews = { onProfileEvent(ProviderDetailsUiEvent.RetryReviews) },
                        ratingCounts = profile.ratingCounts,
                        showAllReviews = profile.showAllReviews,
                        onOpenAllReviews = { onProfileEvent(ProviderDetailsUiEvent.OpenAllReviews) },
                        onDismissAllReviews = { onProfileEvent(ProviderDetailsUiEvent.DismissAllReviews) },
                        currentAccountId = profile.currentAccountId,
                        isCounterpartBlocked = profile.isCounterpartBlocked,
                        reportState = profile.report,
                        onReportReview = { onProfileEvent(ProviderDetailsUiEvent.OpenReportReview(it)) },
                        onReportCategorySelected = { onProfileEvent(ProviderDetailsUiEvent.SelectReportCategory(it)) },
                        onReportDescriptionChanged = { onProfileEvent(ProviderDetailsUiEvent.UpdateReportDescription(it)) },
                        onSubmitReport = { onProfileEvent(ProviderDetailsUiEvent.SubmitReport) },
                        onDismissReport = { onProfileEvent(ProviderDetailsUiEvent.DismissReport) },
                        onDismissReportConfirmation = { onProfileEvent(ProviderDetailsUiEvent.DismissReportConfirmation) }
                    )
                }
            }
            composable<ReviewInvitation> { entry ->
                val route = entry.toRoute<ReviewInvitation>()
                LoadProvider(route.providerId, onBack) { provider, _, _ ->
                    ReviewServiceInvitationScreen(
                        invitation = ServiceInvitation(provider = provider, jobDraft = jobDraft),
                        onBack = onBack,
                        onEditRequest = {
                        if (!navController.popBackStack<ServiceDetails>(inclusive = false)) {
                            navController.navigate(ServiceDetails) { launchSingleTop = true }
                        }
                    },
                        onViewProvider = {
                            navController.navigate(
                                ProviderProfile(
                                    provider.id,
                                    allowInvite = false,
                                    categoryId = jobDraft.categoryId.ifBlank { null }
                                )
                            )
                        },
                        onSend = { sentInvitation ->
                            invitedProviderIds = invitedProviderIds + sentInvitation.provider.id
                            navController.navigate(InvitationSent(sentInvitation.id, jobDraft.title)) {
                                popUpTo<MatchingProviders> { inclusive = false }
                            }
                        }
                    )
                }
            }
            composable<InvitationSent> { entry ->
                val route = entry.toRoute<InvitationSent>()
                JobConfirmationScreen(
                    jobTitle = route.title,
                    isInvitation = true,
                    onHome = {
                        navController.navigate(CustomerHome) {
                            popUpTo<CustomerHome> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onTrackJob = { navController.navigate(JobRequestDetails(route.requestId)) },
                    onPostAnother = {
                        if (!navController.popBackStack<MatchingProviders>(inclusive = false)) {
                            navController.navigate(MatchingProviders) { launchSingleTop = true }
                        }
                    }
                )
            }

            composable<ReceivedProposals> { entry ->
                val route = entry.toRoute<ReceivedProposals>()
                WithJobProposals(route.jobId, onBack) { state ->
                    ReceivedProposalsScreen(
                        proposals = state.proposals,
                        job = state.job,
                        onBack = onBack,
                        onSelectProposal = { navController.navigate(ProposalDetails(it.requestId.ifBlank { route.jobId }, it.id)) },
                        onViewProfile = { navController.navigate(ProviderProfile(it.id, allowInvite = false)) },
                        onAcceptProposal = { navController.navigate(BookingSchedule(it.requestId.ifBlank { route.jobId }, it.id)) }
                    )
                }
            }
            composable<ProposalDetails> { entry ->
                val route = entry.toRoute<ProposalDetails>()
                WithJobProposals(route.requestId, onBack) { state ->
                    val proposal = state.proposals.firstOrNull { it.id == route.proposalId }
                    if (proposal != null) {
                        ProposalDetailsScreen(
                            proposal = proposal,
                            onBack = onBack,
                            onViewFullProfile = { navController.navigate(ProviderProfile(it.id, allowInvite = false)) },
                            onViewJobDetails = { navController.navigate(JobRequestDetails(proposal.requestId.ifBlank { route.requestId })) },
                            onAcceptProposal = { navController.navigate(BookingSchedule(it.requestId.ifBlank { route.requestId }, it.id)) },
                            showDecline = false
                        )
                    } else {
                        MarketplacePage(stringResource(Res.string.proposals_proposal_details), onBack) {
                            Text(stringResource(Res.string.navigation_proposal_not_found))
                        }
                    }
                }
            }
            composable<SubmitProposal> { entry ->
                val route = entry.toRoute<SubmitProposal>()
                val submittedMessage = stringResource(Res.string.marketplace_proposal_sent)
                ProposalSubmissionScreen(route.requestId, route.invitationId, onBack, onSubmitted = {
                    navController.popBackStack()
                    coroutineScope.launch { snackbarHostState.showSnackbar(submittedMessage) }
                })
            }
            composable<ReviewSubmittedProposal> { entry ->
                val route = entry.toRoute<ReviewSubmittedProposal>()
                val withdrawnMessage = stringResource(Res.string.marketplace_proposal_withdrawn)
                ReviewSubmittedProposalScreen(route.requestId, route.invitationId, onBack, onWithdrawn = {
                    navController.popBackStack()
                    coroutineScope.launch { snackbarHostState.showSnackbar(withdrawnMessage) }
                })
            }
            composable<BookingSchedule> { entry ->
                val route = entry.toRoute<BookingSchedule>()
                BookingScheduleScreen(route.requestId, route.proposalId, onBack, onBooked = {
                    invitedProviderIds = emptySet()
                    coroutineScope.launch {
                        try {
                            val requests = jobsRepository.getCustomerRequests()
                            val booked = requests.firstOrNull { it.id == route.requestId }
                            if (booked != null && booked.kind == org.lenny.project.jobs.domain.model.JobsTab.INVITED) {
                                val terminal = setOf("BOOKED", "CANCELLED", "CANCELED", "COMPLETED", "CLOSED", "DECLINED", "WITHDRAWN", "EXPIRED")
                                requests.filter {
                                    it.id != booked.id &&
                                        it.kind == org.lenny.project.jobs.domain.model.JobsTab.INVITED &&
                                        it.categoryId == booked.categoryId &&
                                        it.preferredDate == booked.preferredDate &&
                                        it.title.trim() == booked.title.trim() &&
                                        it.description.trim() == booked.description.trim() &&
                                        it.location.trim() == booked.location.trim() &&
                                        it.budgetMin == booked.budgetMin &&
                                        it.budgetMax == booked.budgetMax &&
                                        it.status.uppercase() !in terminal &&
                                        it.invitationStatus?.uppercase() !in terminal
                                }.forEach { other ->
                                        try {
                                            jobsRepository.cancelRequest(other.id)
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                        }
                    }
                    navController.navigate(ProposalAccepted(
                        requestId = route.requestId,
                        proposalId = route.proposalId,
                        start = it.window.scheduledStart,
                        end = it.window.scheduledEnd.orEmpty(),
                        providerId = it.proposal.provider.id,
                        providerName = it.proposal.provider.name,
                        providerTrade = it.proposal.provider.trade,
                        rating = it.proposal.provider.rating,
                        verified = it.proposal.provider.isVerified,
                        price = it.proposal.priceText,
                        jobTitle = it.proposal.jobTitle,
                        conditions = it.proposal.additionalConditions,
                        providerPhotoUrl = it.proposal.provider.profilePhotoUrl,
                        providerPhotoPath = it.proposal.provider.profilePhotoPath
                    )) {
                        popUpTo<BookingSchedule> { inclusive = true }
                    }
                })
            }
            composable<ProposalAccepted> { entry ->
                val route = entry.toRoute<ProposalAccepted>()
                val scheduleText = when {
                    route.start.isNotBlank() && route.end.isNotBlank() -> stringResource(
                        Res.string.marketplace_confirmed_window,
                        org.lenny.project.utils.formatDisplayDate(route.start.substringBefore('T')),
                        route.start.substringAfter('T').take(5),
                        route.end.substringAfter('T').take(5)
                    )
                    route.start.isNotBlank() -> stringResource(
                        Res.string.marketplace_confirmed_start_only,
                        org.lenny.project.utils.formatDisplayDate(route.start.substringBefore('T')),
                        route.start.substringAfter('T').take(5)
                    )
                    else -> ""
                }
                ProposalAcceptedScreen(
                    details = AcceptedProposalDetails(
                        providerName = route.providerName,
                        providerTrade = route.providerTrade,
                        providerRating = route.rating,
                        providerVerified = route.verified,
                        agreedRate = stringResource(Res.string.marketplace_price, route.price),
                        schedule = scheduleText,
                        conditions = route.conditions,
                        jobTitle = route.jobTitle,
                        providerId = route.providerId,
                        providerPhotoUrl = route.providerPhotoUrl,
                        providerPhotoPath = route.providerPhotoPath
                    ),
                    onContactProvider = {},
                    onViewJob = {
                        navController.navigate(JobRequestDetails(route.requestId)) {
                            popUpTo<ProposalAccepted> { inclusive = true }
                        }
                    },
                    showContact = false,
                    onBackToHome = {
                        navController.popBackStack<CustomerHome>(inclusive = false)
                    }
                )
            }
            composable<CustomerBookingDetails> { entry ->
                val route = entry.toRoute<CustomerBookingDetails>()
                CustomerBookingDetailsScreen(
                    bookingId = route.bookingId,
                    onBack = onBack,
                    onProviderProfile = { navController.navigate(ProviderProfile(it, allowInvite = false)) },
                    onMessageProvider = { bookingId, name ->
                        navController.navigate(ChatRoute(bookingId = bookingId, counterpartName = name)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<CustomerConfirmedJob> { entry ->

                val route = entry.toRoute<CustomerConfirmedJob>()
                val job = activeJobs[route.jobId]

                if (job != null) {
                    CustomerConfirmedJobScreen(
                        job = job,
                        onBack = {
                            navController.popBackStack()
                        },
                        onMarkComplete = {
                            // TODO: Validate status and confirm completion
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_job_not_found))
                }
            }

            composable<CustomerInProgressJob> { entry ->

                val route = entry.toRoute<CustomerInProgressJob>()
                val job = activeJobs[route.jobId]

                if (job != null) {
                    CustomerInProgressJobScreen(
                        job = job,
                        onBack = {
                            navController.popBackStack()
                        },
                        onMarkComplete = {
                            // TODO: Confirm completion through backend
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_job_not_found))
                }
            }

            composable<ProviderConfirmedJob> { entry ->

                val route = entry.toRoute<ProviderConfirmedJob>()
                val job = activeJobs[route.jobId]

                if (job != null) {
                    ProviderConfirmedJobScreen(
                        job = job,
                        onBack = {
                            navController.popBackStack()
                        },
                        onMarkInProgress = {

                            // Temporary local transition for UI testing.
                            // Replace with backend confirmation.

                            activeJobs[job.id] = job.copy(
                                status = JobStatus.IN_PROGRESS
                            )

                            navController.navigate(
                                ProviderInProgressJob(job.id)
                            ) {
                                popUpTo<ProviderConfirmedJob> {
                                    inclusive = true
                                }
                            }
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_job_not_found))
                }
            }

            composable<ProviderInProgressJob> { entry ->

                val route = entry.toRoute<ProviderInProgressJob>()
                val job = activeJobs[route.jobId]

                if (job != null) {
                    ProviderInProgressJobScreen(
                        job = job,
                        onBack = {
                            navController.popBackStack()
                        },
                        onMarkComplete = {
                            // TODO: Report completion through backend
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_job_not_found))
                }
            }

// Provider Home


        }
        var lastTab by remember { mutableStateOf(HomeTab.HOME) }
        LaunchedEffect(selectedTab) {
            if (selectedTab != null) lastTab = selectedTab
        }
        AnimatedVisibility(
            visible = selectedTab != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInHorizontally(
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) { -it },
            exit = slideOutHorizontally(
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) { -it }
        ) {
            val activeTab = selectedTab ?: lastTab
            HomeBottomBar(
                selectedTab = activeTab,
                onHomeClick = {
                    if (activeTab != HomeTab.HOME) {
                        navigateHomeTab(
                            if (showProviderBottomBar) ProviderHome else CustomerHome,
                            showProviderBottomBar
                        )
                    }
                },
                onProfileClick = {
                    if (activeTab != HomeTab.PROFILE) {
                        navigateHomeTab(
                            if (showProviderBottomBar) ProviderEditProfile else CustomerEditProfile,
                            showProviderBottomBar
                        )
                    }
                },
                onJobsClick = {
                    if (activeTab != HomeTab.JOBS) {
                        navigateHomeTab(
                            if (showProviderBottomBar) ProviderJobs else CustomerJobs,
                            showProviderBottomBar
                        )
                    }
                }
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (selectedTab != null) 80.dp else 0.dp)
        )

        if (showMissingPersonalInfoDialog) {
            MissingPersonalInfoDialog(
                dateOfBirth = missingInfoDob,
                gender = missingInfoGender,
                dobError = missingInfoDobError,
                genderError = missingInfoGenderError,
                submitError = missingInfoSubmitError,
                isSaving = isSavingMissingInfo,
                onDateOfBirthChanged = {
                    missingInfoDob = it
                    missingInfoDobError = null
                    missingInfoSubmitError = null
                },
                onGenderChanged = {
                    missingInfoGender = it
                    missingInfoGenderError = null
                    missingInfoSubmitError = null
                },
                onSave = {
                    if (isSavingMissingInfo) return@MissingPersonalInfoDialog
                    val dobErr = when {
                        missingInfoDob.isBlank() -> Res.string.setup_error_dob_required
                        !isAtLeast18YearsOld(missingInfoDob) -> Res.string.setup_error_dob_underage
                        else -> null
                    }
                    val genderErr = if (missingInfoGender == null) Res.string.setup_error_gender_required else null
                    missingInfoDobError = dobErr
                    missingInfoGenderError = genderErr
                    if (dobErr != null || genderErr != null) return@MissingPersonalInfoDialog

                    val selectedGender = missingInfoGender ?: return@MissingPersonalInfoDialog
                    isSavingMissingInfo = true
                    missingInfoSubmitError = null
                    coroutineScope.launch {
                        try {
                            if (startDestination == HomeStartDestination.PROVIDER_HOME) {
                                val current = existingProviderProfile ?: providerProfileRepository.getProfile()
                                providerProfileRepository.saveProfile(
                                    current.copy(
                                        dateOfBirth = missingInfoDob,
                                        gender = selectedGender.name
                                    )
                                )
                            } else {
                                val current = existingCustomerProfile ?: customerProfileRepository.getProfile()
                                customerProfileRepository.saveProfile(
                                    CustomerProfileUpdate(
                                        fullName = current.fullName.orEmpty(),
                                        email = current.email,
                                        phone = current.phone,
                                        preferredLanguage = current.preferredLanguage ?: "en",
                                        serviceAreaId = current.serviceArea?.id.orEmpty(),
                                        dateOfBirth = missingInfoDob,
                                        gender = selectedGender.name
                                    )
                                )
                            }
                            showMissingPersonalInfoDialog = false
                            onSetupComplete()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            missingInfoSubmitError = e.message ?: unavailableMessage
                        } finally {
                            isSavingMissingInfo = false
                        }
                    }
                }
            )
        }
    }
}

private fun NavDestination.homeTabIndex(): Int? = when {
    hasRoute<CustomerHome>() || hasRoute<ProviderHome>() -> 0
    hasRoute<CustomerJobs>() || hasRoute<ProviderJobs>() -> 1
    hasRoute<CustomerEditProfile>() || hasRoute<ProviderEditProfile>() -> 2
    else -> null
}


private fun HomeStartDestination.toNavigationRoute(): Any =
    when (this) {

        HomeStartDestination.CUSTOMER_PROFILE_SETUP ->
            CustomerProfileSetup

        HomeStartDestination.PROVIDER_PROFILE_SETUP ->
            ProviderProfileSetup

        HomeStartDestination.PROVIDER_VERIFICATION ->
            ProviderVerification

        HomeStartDestination.PROVIDER_AVAILABILITY ->
            ProviderAvailability

        HomeStartDestination.PROVIDER_EXPERIENCE ->
            ProviderExperience

        HomeStartDestination.CUSTOMER_HOME ->
            CustomerHome

        HomeStartDestination.PROVIDER_HOME ->
            ProviderHome

        HomeStartDestination.CUSTOMER_ID_UPLOAD ->
            CustomerIdUpload
    }


// Customer Setup Destination

@Serializable
data object CustomerProfileSetup


// Provider Setup Destinations

@Serializable
data object ProviderProfileSetup

@Serializable
data object ProviderVerification

@Serializable
data object ProviderAvailability

@Serializable
data object ProviderExperience


// Home Destinations

@Serializable
data object CustomerHome

@Serializable
data object ProviderHome

@Serializable
data object NotificationsRoute

@Serializable
data object ConversationsRoute

@Serializable
data class ChatRoute(
    val conversationId: String? = null,
    val bookingId: String? = null,
    val requestId: String? = null,
    val proposalId: String? = null,
    val counterpartAccountId: String? = null,
    val counterpartName: String? = null
)

@Serializable
data object CustomerJobs

@Serializable
data object ProviderJobs

@Serializable
data class JobRequestDetails(val jobId: String, val isProvider: Boolean = false, val invitationId: String? = null)

@Serializable
data object CustomerEditProfile

@Serializable
data object ProviderEditProfile

@Serializable
data object ProfileSettings

@Serializable
data object SupportCenterRoute

@Serializable
data class CreateSupportRequestRoute(val bookingId: String? = null)

@Serializable
data class SupportRequestDetailRoute(val requestId: String)

@Serializable
data object DescribeIssue

@Serializable
data object ServiceDetails

@Serializable
data class JobPosted(val requestId: String)

@Serializable
data class PostingFeeRoute(val requestId: String)

@Serializable
data class PostingFeeTransferRoute(val requestId: String, val amount: Double, val currency: String)

@Serializable
data object MatchingProviders

@Serializable
data class ProviderProfile(
    val providerId: String,
    val allowInvite: Boolean = true,
    val categoryId: String? = null
)

@Serializable
data class ReviewInvitation(
    val providerId: String
)

@Serializable
data class InvitationSent(val requestId: String, val title: String)

@Serializable
data class ReceivedProposals(
    val jobId: String
)

@Serializable
data class ProposalDetails(val requestId: String, val proposalId: String)

@Serializable
data class SubmitProposal(val requestId: String, val invitationId: String?)

@Serializable
data class ReviewSubmittedProposal(val requestId: String, val invitationId: String? = null)

@Serializable
data class BookingSchedule(val requestId: String, val proposalId: String)

@Serializable
data object CustomerIdUpload

@Serializable
data class ProposalAccepted(
    val requestId: String,
    val proposalId: String,
    val start: String,
    val end: String,
    val providerId: String = "",
    val providerName: String,
    val providerTrade: String,
    val rating: Float,
    val verified: Boolean,
    val price: String,
    val jobTitle: String = "",
    val conditions: String = "",
    val providerPhotoUrl: String? = null,
    val providerPhotoPath: String? = null
)

@Serializable
data class CustomerBookingDetails(val bookingId: String)

@Serializable
data class CustomerConfirmedJob(val jobId: String)

@Serializable
data class CustomerInProgressJob(val jobId: String)

@Serializable
data class ProviderConfirmedJob(val jobId: String)

@Serializable
data class ProviderInProgressJob(val jobId: String)

@Serializable
data class ProviderBookingDetails(val bookingId: String)

@Serializable
data class CustomerProfileRoute(val requestId: String, val invitationId: String? = null)

private fun navigateFromNotification(
    notification: InboxNotification,
    isProviderMode: Boolean,
    navController: NavHostController,
    onSupportUnavailable: () -> Unit
) {
    val entityId = notification.relatedEntityId?.takeIf { it.isNotBlank() }
    val entityType = notification.relatedEntityType?.trim()?.uppercase().orEmpty()
    val target: Any? = when (notification.category) {
        NotificationCategory.INVITATION -> {
            if (entityId != null && "INVIT" !in entityType) {
                JobRequestDetails(jobId = entityId, isProvider = isProviderMode)
            } else {
                if (isProviderMode) ProviderJobs else CustomerJobs
            }
        }
        NotificationCategory.PROPOSAL -> {
            if (entityId != null && "PROPOSAL" !in entityType) {
                if (isProviderMode) {
                    JobRequestDetails(jobId = entityId, isProvider = true)
                } else {
                    ReceivedProposals(jobId = entityId)
                }
            } else {
                if (isProviderMode) ProviderJobs else CustomerJobs
            }
        }
        NotificationCategory.BOOKING_CONFIRMED,
        NotificationCategory.BOOKING_CANCELLED,
        NotificationCategory.BOOKING_RESCHEDULED,
        NotificationCategory.SERVICE_COMPLETED -> {
            if (entityId != null) {
                if (isProviderMode) ProviderBookingDetails(entityId) else CustomerBookingDetails(entityId)
            } else {
                if (isProviderMode) ProviderJobs else CustomerJobs
            }
        }
        NotificationCategory.VERIFICATION_STATUS -> {
            if (isProviderMode) ProviderVerification else CustomerIdUpload
        }
        NotificationCategory.MESSAGE -> {
            if (entityId != null) ChatRoute(conversationId = entityId) else ConversationsRoute
        }
        NotificationCategory.POSTING_FEE_STATUS -> {
            if (entityId != null) PostingFeeRoute(requestId = entityId) else if (isProviderMode) ProviderJobs else CustomerJobs
        }
        NotificationCategory.SUPPORT_CASE -> {
            if (entityId != null) SupportRequestDetailRoute(requestId = entityId) else SupportCenterRoute
        }
        NotificationCategory.GENERAL -> when {
            entityId != null && "BOOKING" in entityType ->
                if (isProviderMode) ProviderBookingDetails(entityId) else CustomerBookingDetails(entityId)
            entityId != null && ("JOB" in entityType || "REQUEST" in entityType) ->
                JobRequestDetails(jobId = entityId, isProvider = isProviderMode)
            entityId != null && entityType in setOf("CONVERSATION", "MESSAGE", "CHAT") ->
                ChatRoute(conversationId = entityId)
            else -> null
        }
    }
    target?.let { route ->
        navController.navigate(route) { launchSingleTop = true }
    }
}
