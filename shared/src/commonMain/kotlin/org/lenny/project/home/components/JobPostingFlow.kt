package org.lenny.project.home.components


import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.presentation.customerhome.CustomerHomeViewModel
import org.lenny.project.home.presentation.customerhome.CustomerHomeNavigation
import org.lenny.project.home.CustomerHomeScreen
import org.lenny.project.home.DescribeIssueScreen
import org.lenny.project.home.JobDraft
import org.lenny.project.home.JobFlowPage
import org.lenny.project.home.Proposal
import org.lenny.project.home.ServiceDetailsScreen
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsNavigation
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsUiEvent
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsViewModel
import org.lenny.project.jobs.JobConfirmationScreen
import org.lenny.project.proposals.ProposalDetailsScreen
import org.lenny.project.proposals.ReceivedProposalsScreen

@Composable
fun JobPostingFlow(
    initialPage: JobFlowPage = JobFlowPage.HOME,
    onFindProviders: (JobDraft) -> Unit = {},
    onLogout: () -> Unit = {}
) {
    var page by remember(initialPage) {
        mutableStateOf(initialPage)
    }

    var showStartSheet by remember {
        mutableStateOf(false)
    }

    var showFindProviderFlow by remember {
        mutableStateOf(false)
    }

    var showProposalsFlow by remember {
        mutableStateOf(false)
    }

    var isPostJobFlow by remember {
        mutableStateOf(false)
    }

    var showPostedConfirmation by remember {
        mutableStateOf(false)
    }

    var draft by remember {
        mutableStateOf(
            JobDraft(
                description = "My kitchen sink is leaking underneath and water collects inside the cabinet whenever I use it. The drainage pipe seems loose around the PVC joint and drips continuously when the faucet runs."
            )
        )
    }

    if (showFindProviderFlow) {
        FindProviderFlow(
            initialJobDraft = draft,
            onBack = { showFindProviderFlow = false }
        )
        return
    }

    if (showProposalsFlow) {
        var selectedProposal by remember { mutableStateOf<Proposal?>(null) }
        if (selectedProposal != null) {
            ProposalDetailsScreen(
                proposal = selectedProposal!!,
                onBack = { selectedProposal = null },
                onAcceptProposal = {
                    showProposalsFlow = false
                },
                onDecline = { selectedProposal = null }
            )
        } else {
            ReceivedProposalsScreen(
                onBack = { showProposalsFlow = false },
                onSelectProposal = { selectedProposal = it },
                onAcceptProposal = {
                    showProposalsFlow = false
                }
            )
        }
        return
    }

    if (showPostedConfirmation) {
        JobConfirmationScreen(
            jobTitle = draft.title.ifBlank { "Kitchen Sink Leak Repair" },
            isInvitation = false,
            onTrackJob = {
                showPostedConfirmation = false
                showProposalsFlow = true
            },
            onPostAnother = {
                showPostedConfirmation = false
                page = JobFlowPage.HOME
            }
        )
        return
    }

    when (page) {
        JobFlowPage.HOME -> {
            val homeViewModel: CustomerHomeViewModel = koinViewModel()
            val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(homeViewModel, homeState.navigation) {
                when (val navigation = homeViewModel.takeNavigation()) {
                    CustomerHomeNavigation.Logout -> onLogout()
                    CustomerHomeNavigation.PostJob -> {
                        isPostJobFlow = true
                        showStartSheet = true
                    }
                    CustomerHomeNavigation.FindProvider -> {
                        isPostJobFlow = false
                        showFindProviderFlow = true
                    }
                    is CustomerHomeNavigation.OpenJob -> showProposalsFlow = true
                    CustomerHomeNavigation.OpenAllJobs -> Unit
                    is CustomerHomeNavigation.OpenCategory -> {
                        isPostJobFlow = false
                        draft = draft.copy(category = navigation.name, categoryId = navigation.categoryId, title = "", tags = emptyList())
                        page = JobFlowPage.DETAILS
                    }
                    null -> Unit
                }
            }
            CustomerHomeScreen(viewModel = homeViewModel)
        }

        JobFlowPage.DESCRIBE -> {
            DescribeIssueScreen(
                description = draft.description,
                onDescriptionChange = {
                    draft = draft.copy(
                        description = it
                    )
                },
                photos = draft.photos,
                onAddPhoto = {
                    // Connect your native photo picker
                },
                onRemovePhoto = { photo ->
                    draft = draft.copy(
                        photos = draft.photos - photo
                    )
                },
                onBack = {
                    page = JobFlowPage.HOME
                },

                onSuggestService = {
                    // Mock result for the Screen Catalog.
                    // Replace with your backend classification response.

                    draft = draft.copy(
                        category = "Plumbing",
                        title = "Kitchen Sink Leak Repair",
                        tags = listOf(
                            "Plumbing",
                            "Leak Repair"
                        ),
                        aiPrefilled = true
                    )

                    page = JobFlowPage.DETAILS
                }

            )
        }

        JobFlowPage.DETAILS -> {
            val model: ServiceDetailsViewModel = koinViewModel()
            val state by model.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(draft, isPostJobFlow) {
                model.onEvent(ServiceDetailsUiEvent.InitDraft(draft, isPostJob = isPostJobFlow))
            }
            LaunchedEffect(model) {
                model.effects.collect { navigation ->
                    when (val nav = navigation) {
                        is ServiceDetailsNavigation.MatchingProviders -> {
                            draft = nav.draft
                            page = JobFlowPage.MATCHING_PROVIDERS
                        }
                        is ServiceDetailsNavigation.PostJobDetails -> {
                            draft = nav.draft
                            showPostedConfirmation = true
                        }
                        ServiceDetailsNavigation.Back -> {
                            page = JobFlowPage.DESCRIBE
                        }
                        else -> Unit
                    }
                }
            }
            ServiceDetailsScreen(viewModel = model)
        }

        JobFlowPage.MATCHING_PROVIDERS -> {
            org.lenny.project.providers.MatchingProvidersScreen(
                jobDraft = draft,
                onProviderClick = { provider ->
                    // Navigate to ProviderProfileScreen
                    // using provider.id
                },
                onInviteClick = { provider ->
                    // Open invitation confirmation
                    // or send invitation using provider.id
                },
                onEditRequest = {
                    page = JobFlowPage.DETAILS
                },
                onBack = {
                    page = JobFlowPage.DETAILS
                }
            )
        }


    }

    if (showStartSheet) {
        StartJobSheet(
            onDismiss = {
                showStartSheet = false
            },
            onHelpMeChoose = {
                showStartSheet = false
                page = JobFlowPage.DESCRIBE
            },
            onChooseMyself = {
                showStartSheet = false
                draft = draft.copy(
                    title = "",
                    category = "",
                    tags = emptyList()
                )
                page = JobFlowPage.DETAILS
            }
        )
    }
}
