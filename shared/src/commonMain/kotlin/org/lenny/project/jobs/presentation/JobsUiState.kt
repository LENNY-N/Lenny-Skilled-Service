package org.lenny.project.jobs.presentation

import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.customers.presentation.CustomerProfileUiState
import org.lenny.project.jobs.domain.model.JobProposal
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.ProviderJobsTab
import org.lenny.project.jobs.domain.model.providerJobsForTab

data class JobsUiState(
    val selectedTab: JobsTab = JobsTab.INVITED,
    val providerTab: ProviderJobsTab = ProviderJobsTab.PENDING,
    val bookings: List<JobRequest> = emptyList(),
    val bookingsFailed: Boolean = false,
    val jobs: List<JobRequest> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val isUpdating: Boolean = false,
    val updateFailed: Boolean = false,
    val providers: Map<String, org.lenny.project.home.Provider> = emptyMap(),
    val providerFailures: Set<String> = emptySet(),
    val customers: Map<CustomerProfileTarget, CustomerProfileUiState> = emptyMap(),
    val images: Map<String, RequestImageState> = emptyMap(),
    val submittedProposals: Map<String, JobProposal> = emptyMap(),
    val submittedRequestIds: Set<String> = emptySet()
) {
    val visibleProviderJobs: List<JobRequest> get() = providerJobsForTab(jobs, bookings, providerTab)
    val visibleJobs: List<JobRequest> get() = jobs.filter { it.kind == selectedTab }
    fun hasSubmittedProposal(requestId: String): Boolean {
        if (requestId in submittedProposals || requestId in submittedRequestIds) return true
        val job = jobs.firstOrNull { it.id == requestId } ?: return false
        return job.myProposalId != null && job.myProposalStatus != "WITHDRAWN"
    }
}

sealed interface JobsUiEvent {
    data class ProviderTabSelected(val tab: ProviderJobsTab) : JobsUiEvent
    data class TabSelected(val tab: JobsTab) : JobsUiEvent
    data class JobClicked(val jobId: String) : JobsUiEvent
    data object CancelRequest : JobsUiEvent
    data class RespondToInvitation(val accept: Boolean) : JobsUiEvent
    data class LoadImage(val attachmentId: String) : JobsUiEvent
    data object Retry : JobsUiEvent
}

sealed interface JobsEffect {
    data class OpenBooking(val bookingId: String) : JobsEffect
    data class OpenJob(val jobId: String, val invitationId: String? = null) : JobsEffect
}

data class JobsDetailTarget(val requestId: String, val invitationId: String?, val bookingId: String? = null)

data class RequestImageState(val bytes: ByteArray? = null, val loading: Boolean = true, val failed: Boolean = false)
