package org.lenny.project.home

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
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
import kotlinx.serialization.Serializable
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.kitchen_work_image
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.home.components.StartJobSheet
import org.lenny.project.jobs.CustomerConfirmedJobScreen
import org.lenny.project.jobs.CustomerInProgressJobScreen
import org.lenny.project.jobs.JobConfirmationScreen
import org.lenny.project.jobs.JobPostedScreen
import org.lenny.project.jobs.ProviderConfirmedJobScreen
import org.lenny.project.jobs.ProviderInProgressJobScreen
import org.lenny.project.jobs.ReviewServiceInvitationScreen
import org.lenny.project.navigation.appNavigation.HomeStartDestination
import org.lenny.project.proposals.AcceptedProposalDetails
import org.lenny.project.proposals.ProposalAcceptedScreen
import org.lenny.project.proposals.ProposalDetailsScreen
import org.lenny.project.proposals.ReceivedProposalsScreen
import org.lenny.project.providers.MatchingProvidersScreen
import org.lenny.project.providers.ProviderProfileScreen
import org.lenny.project.providers.mockProviders
import org.lenny.project.setup.presentation.availability.DayAvailability
import org.lenny.project.setup.presentation.availability.ProviderAvailabilityScreen
import org.lenny.project.setup.presentation.availability.TimeRange
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetUpIdUploadScreen
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupScreen
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupUiEvent
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupViewModel
import org.lenny.project.setup.presentation.experience.PreviousWork
import org.lenny.project.setup.presentation.experience.ProviderExperienceScreen
import org.lenny.project.setup.presentation.experience.Qualification
import org.lenny.project.setup.presentation.providerprofile.ProviderProfileSetUpScreen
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
        currentDestination?.hasRoute<CustomerHome>() == true

    val showProviderBottomBar =
        currentDestination?.hasRoute<ProviderHome>() == true
    val sessionManager = koinInject<SessionManager>()
    val user by sessionManager.currentUser.collectAsState()

    val initialDestination = remember {
        startDestination.toNavigationRoute()
    }

    val customerSetupViewModel: CustomerProfileSetupViewModel = koinViewModel()
    // Provider Profile State

    var fullName by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("English") }
    var skills by remember { mutableStateOf(emptyList<String>()) }
    var price by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }

    // Provider Verification State

    var documentType by remember {
        mutableStateOf("Government ID")
    }

    // Provider Availability State

    var availableForJobs by remember {
        mutableStateOf(true)
    }

    var days by remember {
        mutableStateOf(
            List(7) {
                DayAvailability(
                    false,
                    listOf(TimeRange())
                )
            }
        )
    }
    var selectedProposal by remember {
        mutableStateOf<Proposal?>(null)
    }

    var acceptedProposalDetails by remember {
        mutableStateOf<AcceptedProposalDetails?>(null)
    }

    val activeJobs = remember {
        mutableStateMapOf<String, ActiveJob>()
    }

    // Provider Experience State

    var qualifications by remember {
        mutableStateOf(emptyList<Qualification>())
    }

    var work by remember {
        mutableStateOf(emptyList<PreviousWork>())
    }

    // Back Navigation

    val onBack: () -> Unit = {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            onLogout()
        }
    }
    var jobDraft by remember {
        mutableStateOf(JobDraft())
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            when {
                showCustomerBottomBar -> {
                    // Existing customer bottom bar
                }

                showProviderBottomBar -> {
                    // Existing provider bottom bar
                }
            }
        }
    ) { innerPadding ->


        // Keep all your existing destinations.

        NavHost(
            modifier = Modifier.padding(innerPadding),
            navController = navController,
            startDestination = initialDestination,
            enterTransition = {
                fadeIn(
                    animationSpec = tween(220, delayMillis = 90)
                ) + scaleIn(initialScale = 0.92f)
            },
            exitTransition = {
                fadeOut(
                    animationSpec = tween(220)
                ) + scaleOut(targetScale = 1.08f)
            },
            popEnterTransition = {
                fadeIn(
                    animationSpec = tween(220, delayMillis = 90)
                ) + scaleIn(initialScale = 1.08f)
            },
            popExitTransition = {
                fadeOut(
                    animationSpec = tween(220)
                ) + scaleOut(targetScale = 0.92f)
            }
        ) {

            // Customer Setup

//        composable<CustomerProfileSetup> {
//            CustomerProfileSetupScreen(
//                onBack = onBack,
//                onNavigateToScreen = {
//                    onSetupComplete()
//                }
//            )
//        }
            composable<CustomerProfileSetup> {
                CustomerProfileSetupScreen(
                    viewModel = customerSetupViewModel,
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


                val state by customerSetupViewModel.uiState
                    .collectAsStateWithLifecycle()
                LaunchedEffect(state.verificationSubmitted) {
                    if (state.verificationSubmitted) {
                        onSetupComplete()
                    }
                }

                val documentPicker = rememberFilePickerLauncher(
                    type = FileKitType.File(
                        "pdf", "jpg", "jpeg", "png"
                    ),
                    onError = { error ->
                        customerSetupViewModel.onEvent(
                            CustomerProfileSetupUiEvent.ErrorOccurred(
                                error.message ?: "Unable to select document."
                            )
                        )
                    }
                ) { file ->
                    if (file != null) {
                        customerSetupViewModel.selectVerificationDocument(file)
                    }
                }

                CustomerProfileSetUpIdUploadScreen(
                    selectedDocumentType = state.selectedDocumentType,

                    onDocumentTypeChange = {
                        customerSetupViewModel.onEvent(
                            CustomerProfileSetupUiEvent.DocumentTypeChanged(it)
                        )
                    },

                    selectedFileName = state.selectedDocument?.name,
                    selectedFileSize = state.selectedDocumentSizeBytes?.let {
                        "${it / 1024} KB"
                    } ?: "",

                    onPickDocument = {
                        documentPicker.launch()
                    },

                    onRemoveDocument = {
                        customerSetupViewModel.onEvent(
                            CustomerProfileSetupUiEvent.DocumentChanged(null)
                        )
                    },

                    onBack = {
                        customerSetupViewModel.skipIdUpload {
                            onSetupComplete()
                        }
                    },

                    onSubmit = {
                        customerSetupViewModel.submitVerification()
                    },

                    onSkip = {
                        customerSetupViewModel.skipIdUpload {
                            onSetupComplete()
                        }
                    },

                    isSubmitting = state.isSubmittingVerification,
                    errorMessage = state.verificationError,
                )
            }

            // Provider Profile Setup

            composable<ProviderProfileSetup> {
                ProviderProfileSetUpScreen(
                    fullName = fullName,
                    onNameChange = {
                        fullName = it
                    },
                    phone = user?.phone.orEmpty(),
                    district = district,
                    onDistrictChange = {
                        district = it
                    },
                    language = language,
                    onLanguageChange = {
                        language = it
                    },
                    skills = skills,
                    onSkillsChange = {
                        skills = it
                    },
                    price = price,
                    onPriceChange = {
                        price = it
                    },
                    bio = bio,
                    onBioChange = {
                        bio = it
                    },
                    category = category,
                    onCategoryChanged = {
                        category = it
                    },
                    onPickPhoto = {
                        // TODO: Profile photo picker
                    },
                    onTakePhoto = {
                        // TODO: Camera
                    },
                    onBack = onBack,
                    onContinue = {
                        navController.navigate(ProviderVerification) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // Provider Verification

            composable<ProviderVerification> {
                ProviderVerificationScreen(
                    selectedDocumentType = documentType,
                    onDocumentTypeChange = {
                        documentType = it
                    },
                    onPickDocument = {
                        // TODO: Verification document picker
                    },
                    onBack = onBack,
                    onContinue = {
                        navController.navigate(ProviderAvailability) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // Provider Availability

            composable<ProviderAvailability> {
                ProviderAvailabilityScreen(
                    availableForJobs = availableForJobs,
                    onAvailableForJobsChange = {
                        availableForJobs = it
                    },
                    days = days,
                    onDaysChange = {
                        days = it
                    },
                    onBack = onBack,
                    onContinue = {
                        navController.navigate(ProviderExperience) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // Provider Experience

            composable<ProviderExperience> {
                ProviderExperienceScreen(
                    qualifications = qualifications,
                    onRemoveQualification = { index ->
                        qualifications = qualifications.filterIndexed { i, _ ->
                            i != index
                        }
                    },
                    work = work,
                    onRemoveWork = { index ->
                        work = work.filterIndexed { i, _ ->
                            i != index
                        }
                    },
                    onPickCv = {
                        // TODO: CV picker
                    },
                    onPickQualificationDocument = {
                        // TODO: Qualification document picker
                    },
                    onPickWorkPhoto = {
                        // TODO: Previous work photo picker
                    },
                    onAddQualification = {
                        // TODO: Add qualification
                    },
                    onAddWork = {
                        // TODO: Add previous work
                    },
                    onBack = onBack,
                    onContinue = onSetupComplete
                )
            }

            // Customer Home

            // Customer Home

            composable<CustomerHome> {

                var showStartJobSheet by remember {
                    mutableStateOf(false)
                }

                CustomerHomeScreen(
                    onPostJob = {
                        jobDraft = JobDraft()
                        showStartJobSheet = true
                    },
                    onFindProvider = {
                        jobDraft = JobDraft()

                        navController.navigate(ServiceDetails)
                    },
                    onJobClick = { job ->
                        job.id?.let { jobId ->
                            navController.navigate(
                                ReceivedProposals(jobId)
                            )
                        }
                    },
                    onCategoryClick = { category ->

                        jobDraft = JobDraft(
                            category = category
                        )

                        navController.navigate(ServiceDetails)
                    }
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
                            navController.navigate(PostJobDetails)
                        }
                    )
                }
            }
            composable<DescribeIssue> {

                DescribeIssueScreen(
                    description = jobDraft.description,
                    onDescriptionChange = {
                        jobDraft = jobDraft.copy(
                            description = it
                        )
                    },
                    photos = jobDraft.photos,
                    onAddPhoto = {
                        // TODO: Photo picker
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
                        // TODO: Existing service suggestion logic

                        navController.navigate(PostJobDetails)
                    }
                )
            }
            composable<ProviderHome> {
                ProviderHomeScreen(
                    onJobClick = { job ->

                        activeJobs[job.id] = job

                        if (job.status == JobStatus.IN_PROGRESS) {
                            navController.navigate(
                                ProviderInProgressJob(job.id)
                            )
                        } else {
                            navController.navigate(
                                ProviderConfirmedJob(job.id)
                            )
                        }
                    }
                )
            }
            composable<ServiceDetails> {
                ServiceDetailsScreen(
                    draft = jobDraft,
                    onDraftChange = {
                        jobDraft = it
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    onFindProviders = {
                        navController.navigate(MatchingProviders)
                    },
                    onPickPhoto = {
                        // TODO: Photo picker
                    },
                    onChangeArea = {
                        // TODO: Area picker
                    },
                    isPostJob = false
                )
            }

            composable<PostJobDetails> {
                PostJobDetailsScreen(
                    draft = jobDraft,
                    onDraftChange = {
                        jobDraft = it
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    onPostJob = {
                        // TODO: Submit job and confirm publication.
                        // Temporary navigation for UI testing.
                        navController.navigate(JobPosted) {
                            popUpTo<CustomerHome> {
                                inclusive = false
                            }
                        }
                    },
                    onPickPhoto = {},
                    postingFee = 100
                )
            }
            composable<JobPosted> {
                JobPostedScreen(
                    jobTitle = jobDraft.title,
                    category = jobDraft.category,
                    service = jobDraft.tags.firstOrNull().orEmpty(),
                    location = jobDraft.area,
                    budget = "ETB ${jobDraft.budgetMin}–${jobDraft.budgetMax}",
                    jobPhoto = Res.drawable.kitchen_work_image,
                    onBack = {
                        navController.popBackStack<CustomerHome>(
                            inclusive = false
                        )
                    },
                    onViewJob = {
                        // TODO: Navigate to published job details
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
                    Text("Provider not found")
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
                        onSend = {
                            // TODO: Submit invitation to backend.
                            // Temporary navigation for UI testing.
                            navController.navigate(InvitationSent) {
                                popUpTo<CustomerHome> {
                                    inclusive = false
                                }
                            }
                        }
                    )
                } else {
                    Text("Provider not found")
                }
            }
            composable<InvitationSent> {
                JobConfirmationScreen(
                    jobTitle = jobDraft.title,
                    isInvitation = true,
                    onTrackJob = {
                        // TODO: Navigate to invitation tracking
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
                    Text("Proposal not found")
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
                    Text("Accepted proposal not found")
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
                    Text("Job not found")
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
                    Text("Job not found")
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
                    Text("Job not found")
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
                    Text("Job not found")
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