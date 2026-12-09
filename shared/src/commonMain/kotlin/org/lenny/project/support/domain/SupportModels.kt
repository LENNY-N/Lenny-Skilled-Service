package org.lenny.project.support.domain

import kotlin.time.Instant

enum class SupportRequestType { SUPPORT, BOOKING_DISPUTE }
enum class SupportRequestStatus { OPEN, IN_REVIEW, RESOLVED, CLOSED }

data class SupportBookingSummary(
    val bookingId: String,
    val title: String,
    val counterpartyName: String,
    val scheduledDate: String,
    val status: String
)

data class SupportRequestDetail(
    val id: String,
    val type: SupportRequestType,
    val description: String,
    val status: SupportRequestStatus,
    val bookingId: String? = null,
    val requestId: String? = null,
    val resolutionOutcome: String? = null,
    val resolvedAt: Instant? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

typealias SupportRequestSummary = SupportRequestDetail

enum class SupportFailure {
    NETWORK, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, SERVER, INVALID_RESPONSE, VALIDATION
}

sealed interface SupportResult<out T> {
    data class Success<T>(val value: T) : SupportResult<T>
    data class Failure(val reason: SupportFailure) : SupportResult<Nothing>
}

interface SupportRepository {
    suspend fun listRequests(): SupportResult<List<SupportRequestSummary>>
    suspend fun getRequestDetail(requestId: String): SupportResult<SupportRequestDetail>
    suspend fun createRequest(
        type: SupportRequestType,
        description: String,
        bookingId: String?
    ): SupportResult<SupportRequestDetail>
    suspend fun loadUserBookings(): SupportResult<List<SupportBookingSummary>>
}
