package org.lenny.project.jobs.domain.model

enum class JobsRole { CUSTOMER, PROVIDER }

enum class JobsTab { INVITED, POSTED }

/** A request is pending until an actual provider agreement exists. */
data class JobRequest(
    val id: String = "",
    val kind: JobsTab,
    val customerId: String,
    val customerName: String,
    val providerId: String? = null,
    val providerName: String? = null,
    val title: String,
    val category: String,
    val services: List<String> = emptyList(),
    val description: String = "",
    val location: String = "",
    val preferredDate: String = "",
    val timeWindow: String = "",
    val budgetMin: String = "",
    val budgetMax: String = "",
    val instructions: String = "",
    val message: String = "",
    val status: String = "",
    val invitationId: String? = null,
    val invitationStatus: String? = null,
    val exactLocation: String? = null,
    val attachments: List<RequestAttachment> = emptyList(),
    val bookingId: String? = null,
    val postedAt: String? = null,
    val myProposalId: String? = null,
    val myProposalStatus: String? = null
)

val JobRequest.isPendingInvitation: Boolean
    get() = kind == JobsTab.INVITED && status !in setOf("CANCELLED", "CANCELED", "BOOKED") &&
        (invitationStatus == "PENDING" || invitationStatus == null && status in setOf("PENDING", "INVITED"))

val JobRequest.acceptsProposals: Boolean
    get() = status == "OPEN" || kind == JobsTab.INVITED && invitationStatus == "ACCEPTED" &&
        status !in setOf("BOOKED", "CANCELLED", "CANCELED", "COMPLETED", "CLOSED")


data class RequestAttachment(val id: String, val filename: String, val contentType: String)

val JobRequest.canCancelPosting: Boolean
    get() = kind == JobsTab.POSTED && status in setOf("DRAFT", "AWAITING_POSTING_FEE", "OPEN")


enum class ProviderJobsTab { ACTIVE, PENDING, HISTORY }

fun providerJobsForTab(requests: List<JobRequest>, bookings: List<JobRequest>, tab: ProviderJobsTab): List<JobRequest> {
    val bookedRequests = bookings.map { it.id }.toSet()
    val terminal = setOf("COMPLETED", "CANCELLED", "CANCELED")
    return when (tab) {
        ProviderJobsTab.ACTIVE -> bookings.filter { it.status !in terminal }
        ProviderJobsTab.PENDING -> requests.filter {
            it.id !in bookedRequests && it.status !in terminal &&
                it.invitationStatus !in setOf("DECLINED", "WITHDRAWN", "EXPIRED") && (it.status == "OPEN" ||
                it.kind == JobsTab.INVITED && it.invitationStatus in setOf("PENDING", "ACCEPTED") ||
                it.kind == JobsTab.INVITED && it.invitationStatus == null && it.status in setOf("PENDING", "INVITED", "ACCEPTED"))
        }
        ProviderJobsTab.HISTORY -> bookings.filter { it.status in terminal } + requests.filter {
            it.id !in bookedRequests && (it.status in terminal || it.invitationStatus in setOf("DECLINED", "WITHDRAWN", "EXPIRED") ||
                it.kind == JobsTab.INVITED && it.status in setOf("DECLINED", "WITHDRAWN", "EXPIRED"))
        }
    }
}
