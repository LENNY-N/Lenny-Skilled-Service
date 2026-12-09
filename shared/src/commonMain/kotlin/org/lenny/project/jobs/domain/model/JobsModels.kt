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
    val categoryId: String = "",
    val services: List<String> = emptyList(),
    val description: String = "",
    val location: String = "",
    val preferredDate: String = "",
    val preferredStartTime: String? = null,
    val preferredEndTime: String? = null,
    val timeWindow: String = "",
    val budgetMin: String = "",
    val budgetMax: String = "",
    val urgency: String? = null,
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
    val myProposalStatus: String? = null,
    val customerPhone: String? = null,
    val locationUrl: String? = null,
    val availableActions: List<BookingActionItem> = emptyList(),
    val canProposeReschedule: Boolean = false,
    val reschedule: BookingReschedule? = null,
    val sessions: List<BookingSession> = emptyList()
)

val JobRequest.isClosedProviderApplication: Boolean
    get() = bookingId == null && myProposalStatus?.uppercase() in setOf("REJECTED", "WITHDRAWN", "EXPIRED")

val JobRequest.isPendingInvitation: Boolean
    get() = !isClosedProviderApplication && kind == JobsTab.INVITED && status !in setOf("CANCELLED", "CANCELED", "BOOKED") &&
        (invitationStatus == "PENDING" || invitationStatus == null && status in setOf("PENDING", "INVITED"))

val JobRequest.acceptsProposals: Boolean
    get() = !isClosedProviderApplication && (status == "OPEN" || kind == JobsTab.INVITED && invitationStatus == "ACCEPTED" &&
        status !in setOf("BOOKED", "CANCELLED", "CANCELED", "COMPLETED", "CLOSED"))


data class RequestAttachment(val id: String, val filename: String, val contentType: String)

val JobRequest.canCancelPosting: Boolean
    get() = kind == JobsTab.POSTED && status in setOf("DRAFT", "AWAITING_POSTING_FEE", "OPEN")


enum class ProviderJobsTab { ACTIVE, PENDING, HISTORY }

enum class CustomerJobsTab { ACTIVE, INVITED, POSTED, HISTORY }

fun customerJobsForTab(
    requests: List<JobRequest>,
    bookings: List<JobRequest>,
    tab: CustomerJobsTab,
    blockedAccountIds: Set<String> = emptySet()
): List<JobRequest> {
    val bookedRequestIds = bookings.map { it.id }.toSet()
    val terminalBookingStatuses = setOf("COMPLETED", "CANCELLED", "CANCELED")
    val terminalRequestStatuses = setOf("COMPLETED", "CANCELLED", "CANCELED", "DECLINED", "WITHDRAWN", "EXPIRED")
    fun JobRequest.isBlockedCounterpart(): Boolean = providerId != null && providerId in blockedAccountIds
    fun JobRequest.isClosedRequest(): Boolean =
        status.uppercase() in terminalRequestStatuses ||
            invitationStatus?.uppercase() in setOf("DECLINED", "WITHDRAWN", "EXPIRED")

    return when (tab) {
        CustomerJobsTab.ACTIVE -> bookings.filter {
            !it.isBlockedCounterpart() && it.status.uppercase() !in terminalBookingStatuses
        }
        CustomerJobsTab.INVITED -> requests.filter {
            it.kind == JobsTab.INVITED && it.id !in bookedRequestIds && !it.isClosedRequest() && !it.isBlockedCounterpart()
        }
        CustomerJobsTab.POSTED -> requests.filter {
            it.kind == JobsTab.POSTED && it.id !in bookedRequestIds && !it.isClosedRequest() && !it.isBlockedCounterpart()
        }
        CustomerJobsTab.HISTORY -> bookings.filter {
            it.isBlockedCounterpart() || it.status.uppercase() in terminalBookingStatuses
        } + requests.filter {
            it.id !in bookedRequestIds && (it.isBlockedCounterpart() || it.isClosedRequest())
        }
    }
}

fun providerJobsForTab(
    requests: List<JobRequest>,
    bookings: List<JobRequest>,
    tab: ProviderJobsTab,
    blockedAccountIds: Set<String> = emptySet()
): List<JobRequest> {
    val bookedRequests = bookings.map { it.id }.toSet()
    val terminal = setOf("COMPLETED", "CANCELLED", "CANCELED")
    fun JobRequest.isBlockedCounterpart(): Boolean = customerId.isNotBlank() && customerId in blockedAccountIds
    return when (tab) {
        ProviderJobsTab.ACTIVE -> bookings.filter { !it.isBlockedCounterpart() && it.status !in terminal }
        ProviderJobsTab.PENDING -> requests.filter {
            !it.isBlockedCounterpart() && !it.isClosedProviderApplication && it.id !in bookedRequests && it.status !in terminal &&
                it.invitationStatus !in setOf("DECLINED", "WITHDRAWN", "EXPIRED") && (it.status == "OPEN" ||
                it.kind == JobsTab.INVITED && it.invitationStatus in setOf("PENDING", "ACCEPTED") ||
                it.kind == JobsTab.INVITED && it.invitationStatus == null && it.status in setOf("PENDING", "INVITED", "ACCEPTED"))
        }
        ProviderJobsTab.HISTORY -> bookings.filter {
            it.isBlockedCounterpart() || it.status in terminal
        } + requests.filter {
            it.id !in bookedRequests && (it.isBlockedCounterpart() || it.isClosedProviderApplication || it.status in terminal ||
                it.invitationStatus in setOf("DECLINED", "WITHDRAWN", "EXPIRED") ||
                it.kind == JobsTab.INVITED && it.status in setOf("DECLINED", "WITHDRAWN", "EXPIRED"))
        }
    }
}
