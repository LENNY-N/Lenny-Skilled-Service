package org.lenny.project.home.components

import androidx.compose.runtime.*
import org.lenny.project.home.*
import org.lenny.project.jobs.CustomerConfirmedJobScreen
import org.lenny.project.jobs.JobConfirmationScreen
import org.lenny.project.jobs.ProviderConfirmedJobScreen
import org.lenny.project.jobs.ReviewServiceInvitationScreen

/**
 * Find Provider Flow Orchestrator
 *
 * Manages the full provider-discovery → invitation → job-tracking flow.
 * Pattern mirrors JobPostingFlow.kt: a single when(page) state machine.
 *
 * Entry points:
 *  - Called from CustomerHomeScreen "Find Provider" action card
 *  - Called from JobPostingFlow after DETAILS page → "Find Providers" button
 */
@Composable
fun FindProviderFlow(
    initialJobDraft: JobDraft? = null,
    onBack: () -> Unit = {}
) {
    var page by remember { mutableStateOf(FindProviderFlowPage.MATCHING_PROVIDERS) }
    var selectedProvider by remember { mutableStateOf<Provider?>(null) }
    var jobDraft by remember { mutableStateOf(initialJobDraft ?: JobDraft()) }
    var invitation by remember { mutableStateOf<ServiceInvitation?>(null) }
    var activeJob by remember { mutableStateOf<ActiveJob?>(null) }
    var isCustomerView by remember { mutableStateOf(true) }

    // Mock active job for demo purposes
    val mockActiveJob: (Provider) -> ActiveJob = { provider ->
        ActiveJob(
            id = "job_001",
            title = jobDraft.title.ifBlank { jobDraft.category.ifBlank { "Service Job" } },
            category = jobDraft.category,
            provider = provider,
            customerName = "Dawit Tesfaye",
            status = JobStatus.CONFIRMED,
            scheduledDate = jobDraft.preferredDate,
            scheduledTime = jobDraft.timeWindow,
            address = jobDraft.area,
            agreedRate = provider.hourlyRate,
            estimatedHours = 2,
            notes = jobDraft.instructions
        )
    }

    when (page) {
        FindProviderFlowPage.MATCHING_PROVIDERS -> {
            org.lenny.project.providers.MatchingProvidersScreen(
                jobDraft = jobDraft,
                onProviderClick = { provider ->
                    selectedProvider = provider
                    page = FindProviderFlowPage.PROVIDER_PROFILE
                },
                onInviteClick = { provider ->
                    selectedProvider = provider
                    invitation = ServiceInvitation(
                        id = "inv_001",
                        provider = provider,
                        jobDraft = jobDraft
                    )
                    page = FindProviderFlowPage.REVIEW_INVITATION
                },
                onBack = onBack
            )
        }

        FindProviderFlowPage.PROVIDER_PROFILE -> {
            selectedProvider?.let { provider ->
                org.lenny.project.providers.ProviderProfileScreen(
                    provider = provider,
                    jobDraft = jobDraft,
                    onBack = {
                        page = FindProviderFlowPage.MATCHING_PROVIDERS
                    },
                    onInvite = { p ->
                        invitation = ServiceInvitation(
                            id = "inv_001",
                            provider = p,
                            jobDraft = jobDraft
                        )
                        page = FindProviderFlowPage.REVIEW_INVITATION
                    }
                )
            }
        }

        FindProviderFlowPage.REVIEW_INVITATION -> {
            invitation?.let { inv ->
                ReviewServiceInvitationScreen(
                    invitation = inv,
                    onBack = {
                        page = FindProviderFlowPage.PROVIDER_PROFILE
                    },
                    onSend = { sentInvitation ->
                        invitation = sentInvitation
                        activeJob = mockActiveJob(sentInvitation.provider)
                        page = FindProviderFlowPage.JOB_CONFIRMATION
                    }
                )
            }
        }

        FindProviderFlowPage.JOB_CONFIRMATION -> {
            JobConfirmationScreen(
                jobTitle = jobDraft.title.ifBlank { jobDraft.category.ifBlank { "Your Service" } },
                isInvitation = true,
                onTrackJob = {
                    page = FindProviderFlowPage.ACTIVE_JOB_CUSTOMER
                },
                onPostAnother = {
                    // Reset and go back to providers
                    page = FindProviderFlowPage.MATCHING_PROVIDERS
                }
            )
        }

        FindProviderFlowPage.ACTIVE_JOB_CUSTOMER -> {
            activeJob?.let { job ->
                CustomerConfirmedJobScreen(
                    job = job,
                    onBack = {
                        page = FindProviderFlowPage.JOB_CONFIRMATION
                    },
                    onMarkComplete = {
                        activeJob = job.copy(status = JobStatus.COMPLETED)
                    }
                )
            }
        }

        FindProviderFlowPage.ACTIVE_JOB_PROVIDER -> {
            activeJob?.let { job ->
                ProviderConfirmedJobScreen(
                    job = job,
                    onBack = {
                        page = FindProviderFlowPage.MATCHING_PROVIDERS
                    },
                    onMarkInProgress = {
                        activeJob = job.copy(status = JobStatus.IN_PROGRESS)
                        // Stay on same page but status updates
                    }
                )
            }
        }
    }
}
