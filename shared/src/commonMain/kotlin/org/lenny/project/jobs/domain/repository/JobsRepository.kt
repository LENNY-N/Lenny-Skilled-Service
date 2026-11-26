package org.lenny.project.jobs.domain.repository

import kotlinx.coroutines.flow.Flow
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole

import org.lenny.project.jobs.domain.model.BookingWindow
import org.lenny.project.jobs.domain.model.JobProposal
import org.lenny.project.jobs.domain.model.PostingFee
import org.lenny.project.jobs.domain.model.PostingPayment
import org.lenny.project.jobs.domain.model.ProposalInput
import org.lenny.project.jobs.domain.model.ServiceRequestInput

interface JobsRepository {
    suspend fun getProviderBookings(): List<JobRequest> = emptyList()
    suspend fun getProviderBooking(bookingId: String): JobRequest? = null
    suspend fun getCustomerBookings(status: String? = null): List<CustomerBooking> = emptyList()
    suspend fun getCustomerBooking(bookingId: String): CustomerBooking? = null

    suspend fun uploadImage(requestId: String, photoId: Int, bytes: ByteArray): Unit = throw NotImplementedError()
    suspend fun loadImage(attachmentId: String): ByteArray = throw NotImplementedError()

    suspend fun getRequest(requestId: String, role: JobsRole, invitationId: String? = null): JobRequest? =
        null

    suspend fun cancelRequest(requestId: String): Unit = throw NotImplementedError()
    suspend fun respondToInvitation(invitationId: String, accept: Boolean): Unit = throw NotImplementedError()
    suspend fun createPosting(input: ServiceRequestInput): String = throw NotImplementedError()
    suspend fun requestPublication(requestId: String): Unit = throw NotImplementedError()
    suspend fun getPostingFee(requestId: String): PostingFee = throw NotImplementedError()
    suspend fun startPostingPayment(requestId: String): PostingPayment = throw NotImplementedError()
    suspend fun getProposals(requestId: String): List<JobProposal> = throw NotImplementedError()
    suspend fun submitProposal(requestId: String, proposal: ProposalInput): JobProposal = throw NotImplementedError()
    suspend fun withdrawProposal(proposalId: String, requestId: String? = null): JobProposal = throw NotImplementedError()
    suspend fun getSubmittedProposal(requestId: String): JobProposal? = null
    suspend fun getSubmittedProposals(): Map<String, JobProposal> = emptyMap()
    suspend fun getSubmittedConflictRequestIds(): Set<String> = emptySet()
    suspend fun markProposalSubmittedConflict(requestId: String) {}
    suspend fun acceptProposal(proposalId: String, window: BookingWindow): BookingWindow = throw NotImplementedError()
    fun add(request: JobRequest): String = throw UnsupportedOperationException()
    fun observeJobs(role: JobsRole, accountId: String): Flow<List<JobRequest>>

    suspend fun createDirectInvitation(
        providerId: String,
        categoryId: String,
        description: String,
        exactLocation: String,
        generalArea: String,
        preferredDate: String,
        preferredStartTime: String? = null,
        preferredEndTime: String? = null,
        budgetMin: Double? = null,
        budgetMax: Double? = null,
        urgency: String? = null,
        specialInstructions: String? = null,
        title: String? = null
    ): Result<String> = Result.failure(NotImplementedError())
}
