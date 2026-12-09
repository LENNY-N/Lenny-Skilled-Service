package org.lenny.project.jobs.presentation

import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.customers.presentation.CustomerProfileUiState
import org.lenny.project.jobs.components.BookingFeedbackUiState
import org.lenny.project.jobs.components.BookingReportUiState
import org.lenny.project.jobs.components.RescheduleUiState
import org.lenny.project.jobs.domain.model.CustomerJobsTab
import org.lenny.project.jobs.domain.model.JobProposal
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsVerificationRequirement
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.ProviderJobsTab
import org.lenny.project.jobs.domain.model.ReportCategory
import org.lenny.project.jobs.domain.model.RescheduleDecision
import org.lenny.project.jobs.domain.model.customerJobsForTab
import org.lenny.project.jobs.domain.model.providerJobsForTab

data class JobsUiState(
    val selectedTab: JobsTab = JobsTab.INVITED,
    val customerTab: CustomerJobsTab = CustomerJobsTab.ACTIVE,
    val providerTab: ProviderJobsTab = ProviderJobsTab.PENDING,
    val bookings: List<JobRequest> = emptyList(),
    val bookingsFailed: Boolean = false,
    val applicationsFailed: Boolean = false,
    val jobs: List<JobRequest> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val loadFailed: Boolean = false,
    val verificationRequirement: JobsVerificationRequirement? = null,
    val isUpdating: Boolean = false,
    val updateFailed: Boolean = false,
    val providers: Map<String, org.lenny.project.home.Provider> = emptyMap(),
    val providerFailures: Set<String> = emptySet(),
    val missingProviders: Set<String> = emptySet(),
    val blockedAccountIds: Set<String> = emptySet(),
    val customers: Map<CustomerProfileTarget, CustomerProfileUiState> = emptyMap(),
    val images: Map<String, RequestImageState> = emptyMap(),
    val submittedProposals: Map<String, JobProposal> = emptyMap(),
    val submittedRequestIds: Set<String> = emptySet(),
    val customerFeedback: BookingFeedbackUiState = BookingFeedbackUiState(),
    val report: BookingReportUiState = BookingReportUiState(),
    val reschedule: RescheduleUiState = RescheduleUiState()
) {
    val visibleProviderJobs: List<JobRequest> get() = providerJobsForTab(jobs, bookings, providerTab, blockedAccountIds)
    val visibleCustomerJobs: List<JobRequest>
        get() = customerJobsForTab(jobs, bookings, customerTab, blockedAccountIds).filterNot { it.providerId in missingProviders }
    val visibleJobs: List<JobRequest> get() = jobs.filter { it.kind == selectedTab }
    fun customerTabCount(tab: CustomerJobsTab): Int =
        customerJobsForTab(jobs, bookings, tab, blockedAccountIds).count { it.providerId !in missingProviders }
    fun isJobBlocked(job: JobRequest, role: JobsRole): Boolean = when (role) {
        JobsRole.CUSTOMER -> job.providerId != null && job.providerId in blockedAccountIds
        JobsRole.PROVIDER -> job.customerId.isNotBlank() && job.customerId in blockedAccountIds
    }
    fun hasSubmittedProposal(requestId: String): Boolean {
        if (requestId in submittedProposals || requestId in submittedRequestIds) return true
        val job = jobs.firstOrNull { it.id == requestId } ?: return false
        return job.myProposalId != null
    }
}

sealed interface JobsUiEvent {
    data class ProviderTabSelected(val tab: ProviderJobsTab) : JobsUiEvent
    data class CustomerTabSelected(val tab: CustomerJobsTab) : JobsUiEvent
    data class TabSelected(val tab: JobsTab) : JobsUiEvent
    data class JobClicked(val jobId: String) : JobsUiEvent
    data object CancelRequest : JobsUiEvent
    data class RespondToInvitation(val accept: Boolean) : JobsUiEvent
    data class StartBooking(val bookingId: String, val actionPath: String? = null) : JobsUiEvent
    data class ReportBookingComplete(val bookingId: String, val actionPath: String? = null) : JobsUiEvent
    data class CancelBooking(val bookingId: String, val reason: String? = null, val actionPath: String? = null) : JobsUiEvent
    data class LoadImage(val attachmentId: String) : JobsUiEvent
    data object Retry : JobsUiEvent
    data object Refresh : JobsUiEvent
    data object OpenCustomerFeedback : JobsUiEvent
    data object DismissCustomerFeedback : JobsUiEvent
    data class SelectCustomerRating(val rating: Int) : JobsUiEvent
    data class UpdateCustomerFeedbackComment(val comment: String) : JobsUiEvent
    data class SubmitCustomerFeedback(val bookingId: String) : JobsUiEvent
    data object OpenReport : JobsUiEvent
    data object DismissReport : JobsUiEvent
    data class SelectReportCategory(val category: ReportCategory) : JobsUiEvent
    data class UpdateReportDescription(val description: String) : JobsUiEvent
    data class SubmitReport(val bookingId: String, val reportedAccountId: String) : JobsUiEvent
    data object DismissReportConfirmation : JobsUiEvent
    data class OpenReschedule(val initialDate: String = "", val initialTime: String = "") : JobsUiEvent
    data object DismissReschedule : JobsUiEvent
    data class UpdateRescheduleDate(val date: String) : JobsUiEvent
    data class UpdateRescheduleTime(val time: String) : JobsUiEvent
    data class UpdateRescheduleReason(val reason: String) : JobsUiEvent
    data class SubmitReschedule(val bookingId: String) : JobsUiEvent
    data class RespondToReschedule(val bookingId: String, val rescheduleId: String, val decision: RescheduleDecision) : JobsUiEvent
}

sealed interface JobsEffect {
    data class OpenBooking(val bookingId: String) : JobsEffect
    data class OpenJob(val jobId: String, val invitationId: String? = null) : JobsEffect
}

data class JobsDetailTarget(val requestId: String, val invitationId: String?, val bookingId: String? = null)

data class RequestImageState(val bytes: ByteArray? = null, val loading: Boolean = true, val failed: Boolean = false)
