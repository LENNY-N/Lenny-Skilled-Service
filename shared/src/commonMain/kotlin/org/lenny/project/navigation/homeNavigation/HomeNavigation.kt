package org.lenny.project.home

import lenny.shared.generated.resources.navigation_unable_to_select_document
import lenny.shared.generated.resources.navigation_provider_not_found
import lenny.shared.generated.resources.navigation_proposal_not_found
import lenny.shared.generated.resources.navigation_job_not_found
import lenny.shared.generated.resources.navigation_accepted_proposal_not_found
import lenny.shared.generated.resources.navigation_document_size_kb
import lenny.shared.generated.resources.jobs_etb_value_value
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.kitchen_work_image
import lenny.shared.generated.resources.profile_action_unavailable
import lenny.shared.generated.resources.profile_saved
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.getKoin
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lenny.project.auth.core.preferences.ProviderSetupStep
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.home.components.HomeBottomBar
import org.lenny.project.home.components.HomeTab
import org.lenny.project.home.components.StartJobSheet
import org.lenny.project.home.presentation.customerhome.CustomerHomeNavigation
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsNavigation
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsUiEvent
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsViewModel
import org.lenny.project.home.presentation.customerhome.CustomerHomeViewModel
import org.lenny.project.home.presentation.providerhome.*
import org.lenny.project.jobs.CustomerConfirmedJobScreen
import org.lenny.project.jobs.CustomerInProgressJobScreen
import org.lenny.project.jobs.JobConfirmationScreen
import org.lenny.project.jobs.JobPostedScreen
import org.lenny.project.jobs.ProviderConfirmedJobScreen
import org.lenny.project.jobs.ProviderInProgressJobScreen
import org.lenny.project.jobs.ReviewServiceInvitationScreen
import org.lenny.project.jobs.JobsScreen
import org.lenny.project.jobs.JobRequestDetailsScreen
import org.lenny.project.jobs.toJobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.JobsViewModel
import org.lenny.project.navigation.appNavigation.HomeStartDestination
import org.lenny.project.profile.presentation.CustomerEditProfileScreen
import org.lenny.project.profile.presentation.ProviderEditProfileScreen
import org.lenny.project.proposals.AcceptedProposalDetails
import org.lenny.project.proposals.ProposalAcceptedScreen
import org.lenny.project.proposals.ProposalDetailsScreen
import org.lenny.project.proposals.ReceivedProposalsScreen
import org.lenny.project.providers.MatchingProvidersScreen
import org.lenny.project.providers.ProviderProfileScreen
import org.lenny.project.providers.mockProviders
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

@Composable
fun HomeNavigation(
    startDestination: HomeStartDestination,
    onLogout: () -> Unit,
    onSetupComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()

    val currentDestination = backStackEntry?.destination

    val showCustomerBottomBar =
        currentDestination?.hasRoute<CustomerHome>() == true ||
            currentDestination?.hasRoute<CustomerEditProfile>() == true ||
            currentDestination?.hasRoute<CustomerJobs>() == true

    val showProviderBottomBar =
        currentDestination?.hasRoute<ProviderHome>() == true ||
            currentDestination?.hasRoute<ProviderEditProfile>() == true ||
            currentDestination?.hasRoute<ProviderJobs>() == true
    val mainSessionStore = koinInject<MainSessionStore>()
    val user by mainSessionStore.authUserFlow.collectAsStateWithLifecycle()
    val cachedPreferences by mainSessionStore.appPreferencesFlow.collectAsStateWithLifecycle()
    val koin = getKoin()
    // A factory instance is retained only for this account's home session.
    val jobsRepository = remember(user?.id) { koin.get<JobsRepository>() }
    val isJobsDestination = currentDestination?.hasRoute<CustomerJobs>() == true ||
        currentDestination?.hasRoute<ProviderJobs>() == true
    val isProfileDestination = currentDestination?.hasRoute<CustomerEditProfile>() == true ||
        currentDestination?.hasRoute<ProviderEditProfile>() == true
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val unavailableMessage = stringResource(Res.string.profile_action_unavailable)
    val savedMessage = stringResource(Res.string.profile_saved)
    var profileLeaveHandler by remember { mutableStateOf<((() -> Unit) -> Unit)?>(null) }
    fun navigateHomeTab(route: Any) {
        val navigate: () -> Unit = {
            navController.navigate(route) {
                popUpTo(if (showProviderBottomBar) ProviderHome else CustomerHome) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        if (isProfileDestination) profileLeaveHandler?.invoke(navigate) ?: navigate() else navigate()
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
    var selectedProposal by remember {
        mutableStateOf<Proposal?>(null)
    }

    var acceptedProposalDetails by remember {
        mutableStateOf<AcceptedProposalDetails?>(null)
    }

    val activeJobs = remember {
        mutableStateMapOf<String, ActiveJob>()
    }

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
    var lastPostedJobId by remember(user?.id) { mutableStateOf<String?>(null) }
    var lastInvitationId by remember(user?.id) { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showCustomerBottomBar || showProviderBottomBar) {
                HomeBottomBar(
                    selectedTab = when {
                        isProfileDestination -> HomeTab.PROFILE
                        isJobsDestination -> HomeTab.JOBS
                        else -> HomeTab.HOME
                    },
                    onHomeClick = {
                        if (isProfileDestination || isJobsDestination) {
                            navigateHomeTab(if (showProviderBottomBar) ProviderHome else CustomerHome)
                        }
                    },
                    onProfileClick = {
                        if (!isProfileDestination) {
                            navigateHomeTab(if (showProviderBottomBar) ProviderEditProfile else CustomerEditProfile)
                        }
                    },
                    onJobsClick = {
                        if (!isJobsDestination) {
                            navigateHomeTab(if (showProviderBottomBar) ProviderJobs else CustomerJobs)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->


        // Keep all your existing destinations.

        NavHost(
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
            navController = navController,
            startDestination = initialDestination,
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
                        setupViewModel.skipIdUpload {
                            onSetupComplete()
                        }
                    },

                    onSubmit = {
                        setupViewModel.submitVerification()
                    },

                    onSkip = {
                        setupViewModel.skipIdUpload {
                            onSetupComplete()
                        }
                    },

                    isSubmitting = state.isSubmittingVerification,
                    errorMessage = state.verificationError?.let { stringResource(it) },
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
                LaunchedEffect(homeViewModel, homeState.navigation) {
                    when (val navigation = homeViewModel.takeNavigation()) {
                        CustomerHomeNavigation.Logout -> onLogout()
                        CustomerHomeNavigation.PostJob -> {
                            jobDraft = JobDraft()
                            isFindProviderFlow = false
                            showStartJobSheet = true
                        }
                        CustomerHomeNavigation.FindProvider -> {
                            jobDraft = JobDraft()
                            isFindProviderFlow = true
                            showStartJobSheet = true
                        }
                        is CustomerHomeNavigation.OpenJob -> {
                            navigation.job.id?.let { jobId ->
                                navController.navigate(ReceivedProposals(jobId))
                            }
                        }
                        is CustomerHomeNavigation.OpenCategory -> {
                            jobDraft = JobDraft(category = navigation.name)
                            isFindProviderFlow = true
                            showStartJobSheet = true
                        }
                        null -> Unit
                    }
                }
                CustomerHomeScreen(viewModel = homeViewModel)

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
                    parameters = { parametersOf(jobsRepository, JobsRole.CUSTOMER, user?.id.orEmpty()) }
                )
                JobsScreen(JobsRole.CUSTOMER, model, onJobClick = { jobId ->
                    navController.navigate(JobRequestDetails(jobId))
                })
            }
            composable<ProviderJobs> {
                val model: JobsViewModel = koinViewModel(
                    key = "provider-jobs-${user?.id}",
                    parameters = { parametersOf(jobsRepository, JobsRole.PROVIDER, user?.id.orEmpty()) }
                )
                JobsScreen(JobsRole.PROVIDER, model, onJobClick = { jobId ->
                    navController.navigate(JobRequestDetails(jobId, isProvider = true))
                })
            }
            composable<JobRequestDetails> { entry ->
                val route = entry.toRoute<JobRequestDetails>()
                val role = if (route.isProvider) JobsRole.PROVIDER else JobsRole.CUSTOMER
                val model: JobsViewModel = koinViewModel(
                    key = "job-request-${user?.id}",
                    parameters = { parametersOf(jobsRepository, role, user?.id.orEmpty()) }
                )
                JobRequestDetailsScreen(route.jobId, role, model, onBack = onBack)
            }
            composable<CustomerEditProfile> {
                CustomerEditProfileScreen(
                    onLogout = onLogout,
                    onBack = onBack,
                    onUnavailable = onProfileActionUnavailable,
                    registerLeaveGuard = { profileLeaveHandler = it },
                    onSaved = { snackbarHostState.showSnackbar(savedMessage) }
                )
            }
            composable<ProviderEditProfile> {
                ProviderEditProfileScreen(
                    onLogout = onLogout,
                    onBack = onBack,
                    onUnavailable = onProfileActionUnavailable,
                    registerLeaveGuard = { profileLeaveHandler = it },
                    onSaved = { snackbarHostState.showSnackbar(savedMessage) }
                )
            }
            composable<DescribeIssue> {
                val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
                    file?.let {
                        jobDraft = jobDraft.copy(
                            photos = jobDraft.photos + JobPhoto(
                                id = jobDraft.photos.size + 1,
                                label = it.name,
                                drawableResource = Res.drawable.kitchen_work_image
                            )
                        )
                    }
                }

                DescribeIssueScreen(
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
                    onSuggestService = {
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
                ProviderHomeScreen(viewModel = model)
            }
            composable<ServiceDetails> {
                val model: ServiceDetailsViewModel = koinViewModel()
                val state by model.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(jobDraft, isFindProviderFlow) {
                    model.onEvent(ServiceDetailsUiEvent.InitDraft(jobDraft, isPostJob = !isFindProviderFlow))
                }
                LaunchedEffect(model, state.navigation) {
                    when (val navigation = model.takeNavigation()) {
                        is ServiceDetailsNavigation.MatchingProviders -> {
                            jobDraft = navigation.draft
                            navController.navigate(MatchingProviders)
                        }
                        is ServiceDetailsNavigation.PostJobDetails -> {
                            jobDraft = navigation.draft
                            navController.navigate(PostJobDetails)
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
                ServiceDetailsScreen(viewModel = model)
            }

            composable<PostJobDetails> {
                val model: ServiceDetailsViewModel = koinViewModel()
                val state by model.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(jobDraft) {
                    model.onEvent(ServiceDetailsUiEvent.InitDraft(jobDraft, isPostJob = true))
                }
                LaunchedEffect(model, state.navigation) {
                    when (val navigation = model.takeNavigation()) {
                        is ServiceDetailsNavigation.PostJobDetails -> {
                            val customer = user ?: return@LaunchedEffect
                            lastPostedJobId = jobsRepository.add(navigation.draft.toJobRequest(
                                kind = JobsTab.POSTED,
                                customerId = customer.id,
                                customerName = customer.fullName.orEmpty()
                            ))
                            navController.navigate(JobPosted) {
                                popUpTo<CustomerHome> {
                                    inclusive = false
                                }
                            }
                        }
                        ServiceDetailsNavigation.Back -> navController.popBackStack()
                        else -> Unit
                    }
                }
                PostJobDetailsScreen(viewModel = model)
            }
            composable<JobPosted> {
                JobPostedScreen(
                    jobTitle = jobDraft.title,
                    category = jobDraft.category,
                    service = jobDraft.tags.firstOrNull().orEmpty(),
                    location = jobDraft.area,
                    budget = run {
                        val minVal = jobDraft.budgetMin.toLongOrNull()
                        val maxVal = jobDraft.budgetMax.toLongOrNull()
                        if (minVal != null && maxVal != null && minVal > maxVal) {
                            stringResource(Res.string.jobs_etb_value_value, maxVal.toString(), minVal.toString())
                        } else {
                            stringResource(Res.string.jobs_etb_value_value, jobDraft.budgetMin, jobDraft.budgetMax)
                        }
                    },
                    jobPhoto = Res.drawable.kitchen_work_image,
                    onBack = {
                        navController.popBackStack<CustomerHome>(
                            inclusive = false
                        )
                    },
                    onViewJob = {
                        navController.navigate(lastPostedJobId?.let { JobRequestDetails(it) } ?: CustomerJobs)
                    },
                    onBackHome = {
                        navController.popBackStack<CustomerHome>(
                            inclusive = false
                        )
                    }
                )
            }
            composable<MatchingProviders> {
                MatchingProvidersScreen(
                    jobDraft = jobDraft,
                    onProviderClick = { provider ->
                        navController.navigate(
                            ProviderProfile(provider.id)
                        )
                    },
                    onInviteClick = { provider ->
                        navController.navigate(
                            ReviewInvitation(provider.id)
                        )
                    },
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
            composable<ProviderProfile> { entry ->

                val route = entry.toRoute<ProviderProfile>()

                val provider = mockProviders.firstOrNull {
                    it.id == route.providerId
                }

                if (provider != null) {
                    ProviderProfileScreen(
                        provider = provider,
                        onBack = {
                            navController.popBackStack()
                        },
                        onInvite = {
                            navController.navigate(
                                ReviewInvitation(provider.id)
                            )
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_provider_not_found))
                }
            }
            composable<ReviewInvitation> { entry ->

                val route = entry.toRoute<ReviewInvitation>()

                val provider = mockProviders.firstOrNull {
                    it.id == route.providerId
                }

                if (provider != null) {
                    ReviewServiceInvitationScreen(
                        invitation = ServiceInvitation(
                            id = "",
                            provider = provider,
                            jobDraft = jobDraft
                        ),
                        onBack = {
                            navController.popBackStack()
                        },
                        onSend = { invitation ->
                            // Preserve the edited message and the selected provider.
                            val customer = user ?: return@ReviewServiceInvitationScreen
                            val createdId = invitation.id.ifBlank {
                                jobsRepository.add(invitation.jobDraft.toJobRequest(
                                    kind = JobsTab.INVITED,
                                    customerId = customer.id,
                                    customerName = customer.fullName.orEmpty(),
                                    providerId = invitation.provider.id,
                                    providerName = invitation.provider.name,
                                    message = invitation.message
                                ))
                            }
                            lastInvitationId = createdId
                            navController.navigate(InvitationSent) {
                                popUpTo<CustomerHome> {
                                    inclusive = false
                                }
                            }
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_provider_not_found))
                }
            }
            composable<InvitationSent> {
                JobConfirmationScreen(
                    jobTitle = jobDraft.title,
                    isInvitation = true,
                    onTrackJob = {
                        navController.navigate(lastInvitationId?.let { JobRequestDetails(it) } ?: CustomerJobs)
                    },
                    onPostAnother = {
                        jobDraft = JobDraft()

                        navController.popBackStack<CustomerHome>(
                            inclusive = false
                        )
                    }
                )
            }


            composable<ReceivedProposals> { entry ->

                val route = entry.toRoute<ReceivedProposals>()

                // route.jobId will be used to load proposals
                // for this specific job during backend integration.

                ReceivedProposalsScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onSelectProposal = { proposal ->
                        selectedProposal = proposal
                        navController.navigate(ProposalDetails)
                    },
                    onViewProfile = {},
                    onAcceptProposal = {}
                )
            }

            composable<ProposalDetails> {

                val proposal = selectedProposal

                if (proposal != null) {
                    ProposalDetailsScreen(
                        proposal = proposal,
                        onBack = {
                            navController.popBackStack()
                        },
                        onViewFullProfile = {
                            // TODO: Navigate using proposal provider ID
                        },
                        onViewJobDetails = {
                            // TODO: Load existing job details
                        },
                        onAcceptProposal = {
                            // TODO: Accept proposal through backend.
                            // Populate acceptedProposalDetails.
                            // Navigate to ProposalAccepted on success.
                        },
                        onDecline = {
                            // TODO: Reject through backend
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_proposal_not_found))
                }
            }

            composable<ProposalAccepted> {

                val details = acceptedProposalDetails

                if (details != null) {
                    ProposalAcceptedScreen(
                        details = details,
                        onContactProvider = {
                            // TODO: Chat
                        },
                        onViewJob = {
                            // TODO: Navigate using confirmed booking ID
                        }
                    )
                } else {
                    Text(stringResource(Res.string.navigation_accepted_proposal_not_found))
                }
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
    }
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
data object CustomerJobs

@Serializable
data object ProviderJobs

@Serializable
data class JobRequestDetails(val jobId: String, val isProvider: Boolean = false)

@Serializable
data object CustomerEditProfile

@Serializable
data object ProviderEditProfile

@Serializable
data object DescribeIssue

@Serializable
data object ServiceDetails

@Serializable
data object PostJobDetails

@Serializable
data object JobPosted

@Serializable
data object MatchingProviders

@Serializable
data class ProviderProfile(
    val providerId: String
)

@Serializable
data class ReviewInvitation(
    val providerId: String
)

@Serializable
data object InvitationSent

@Serializable
data class ReceivedProposals(
    val jobId: String
)

@Serializable
data object ProposalDetails

@Serializable
data object CustomerIdUpload

@Serializable
data object ProposalAccepted

@Serializable
data class CustomerConfirmedJob(val jobId: String)

@Serializable
data class CustomerInProgressJob(val jobId: String)

@Serializable
data class ProviderConfirmedJob(val jobId: String)

@Serializable
data class ProviderInProgressJob(val jobId: String)
