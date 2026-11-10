package org.lenny.project.home.components


import androidx.compose.runtime.*
import org.lenny.project.home.CustomerHomeScreen
import org.lenny.project.home.DescribeIssueScreen
import org.lenny.project.home.JobDraft
import org.lenny.project.home.JobFlowPage
import org.lenny.project.home.Proposal
import org.lenny.project.home.ServiceDetailsScreen
import org.lenny.project.jobs.JobConfirmationScreen
import org.lenny.project.proposals.ProposalDetailsScreen
import org.lenny.project.proposals.ReceivedProposalsScreen

@Composable
fun JobPostingFlow(
    initialPage: JobFlowPage = JobFlowPage.HOME,
    onFindProviders: (JobDraft) -> Unit = {}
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
            CustomerHomeScreen(
                onPostJob = {
                    isPostJobFlow = true
                    showStartSheet = true
                },
                onFindProvider = {
                    isPostJobFlow = false
                    showFindProviderFlow = true
                },
                onJobClick = {
                    showProposalsFlow = true
                },
                onCategoryClick = { category ->
                    isPostJobFlow = false
                    draft = draft.copy(
                        category = category,
                        title = "",
                        tags = emptyList()
                    )
                    page = JobFlowPage.DETAILS
                }
            )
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
            ServiceDetailsScreen(
                draft = draft,
                onDraftChange = { updatedDraft: JobDraft ->
                    draft = updatedDraft
                },
                onBack = {
                    page = JobFlowPage.DESCRIBE
                },
                onPickPhoto = {
                    // Launch native CMP photo picker
                },
                onChangeArea = {
                    // Open location selector
                },
                isPostJob = isPostJobFlow,
                onPostJob = {
                    showPostedConfirmation = true
                },
                onFindProviders = {
                    page = JobFlowPage.MATCHING_PROVIDERS
                }
            )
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
