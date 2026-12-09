package org.lenny.project.support.data

import kotlin.time.Instant
import kotlinx.serialization.Serializable
import org.lenny.project.support.domain.SupportRequestDetail
import org.lenny.project.support.domain.SupportRequestStatus
import org.lenny.project.support.domain.SupportRequestType

@Serializable
internal data class CreateSupportCaseRequestDto(
    val type: String,
    val description: String,
    val bookingId: String? = null
)

@Serializable
internal data class SupportRequestPageDto(
    val items: List<SupportCaseDto>,
    val page: Int,
    val hasNext: Boolean
)

@Serializable
internal data class SupportCaseDto(
    val id: String,
    val type: String,
    val description: String,
    val status: String,
    val bookingId: String? = null,
    val requestId: String? = null,
    val resolutionOutcome: String? = null,
    val resolvedAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)

internal fun SupportCaseDto.toDomain(): SupportRequestDetail {
    require(id.isNotBlank())
    return SupportRequestDetail(
        id = id,
        type = SupportRequestType.valueOf(type),
        description = description,
        status = SupportRequestStatus.valueOf(status),
        bookingId = bookingId,
        requestId = requestId,
        resolutionOutcome = resolutionOutcome,
        resolvedAt = resolvedAt?.let { Instant.parse(it) },
        createdAt = Instant.parse(createdAt),
        updatedAt = Instant.parse(updatedAt)
    )
}
