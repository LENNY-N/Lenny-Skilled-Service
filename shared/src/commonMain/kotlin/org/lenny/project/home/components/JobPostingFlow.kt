package org.lenny.project.home.components



import androidx.compose.runtime.*
import org.lenny.project.home.CustomerHomeScreen
import org.lenny.project.home.DescribeIssueScreen
import org.lenny.project.home.JobDraft
import org.lenny.project.home.JobFlowPage
import org.lenny.project.home.ServiceDetailsScreen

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

    var draft by remember {
        mutableStateOf(
            JobDraft(
                description = "My kitchen sink is leaking underneath and water collects inside the cabinet whenever I use it. The drainage pipe seems loose around the PVC joint and drips continuously when the faucet runs."
            )
        )
    }

    when (page) {
        JobFlowPage.HOME -> {
            CustomerHomeScreen(
                onPostJob = {
                    showStartSheet = true
                },
                onFindProvider = {
                    // Navigate to provider discovery
                },
                onCategoryClick = { category ->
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

//        JobFlowPage.DETAILS -> {
//            ServiceDetailsScreen(
//                draft = draft,
//                onDraftChange = {
////                    draft = it
//                },
//                onBack = {
//                    page = JobFlowPage.DESCRIBE
//                },
//                onPickPhoto = {
//                    // Connect photo picker
//                },
//                onChangeArea = {
//                    // Open location selector
//                },
//                onFindProviders = {
//                    onFindProviders(draft)
//                }
//            )
//        }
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
                onFindProviders = {
                    onFindProviders(draft)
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

