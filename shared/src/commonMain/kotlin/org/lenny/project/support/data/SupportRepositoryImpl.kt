package org.lenny.project.support.data

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.support.domain.SupportAttachmentDraft
import org.lenny.project.support.domain.SupportBookingSummary
import org.lenny.project.support.domain.SupportCategory
import org.lenny.project.support.domain.SupportFailure
import org.lenny.project.support.domain.SupportRepository
import org.lenny.project.support.domain.SupportRequestDetail
import org.lenny.project.support.domain.SupportRequestSummary
import org.lenny.project.support.domain.SupportRequestType
import org.lenny.project.support.domain.SupportResult

internal class SupportRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val jobsRepository: JobsRepository
) : SupportRepository {

    override suspend fun listRequests(): SupportResult<List<SupportRequestSummary>> = request {
        val items = mutableListOf<SupportRequestSummary>()
        var page = 0
        do {
            val response = checked { service.getSupportRequests(page = page, size = PAGE_SIZE) }
                .body<SupportRequestPageDto>()
            if (response.page != page || (response.hasNext && response.items.isEmpty())) {
                throw InvalidSupportResponse()
            }
            items += response.items.map { it.toDomain() }
            page++
        } while (response.hasNext)
        items.distinctBy { it.id }.sortedByDescending { it.updatedAt }
    }

    override suspend fun getRequestDetail(requestId: String): SupportResult<SupportRequestDetail> = request {
        require(requestId.isNotBlank())
        checked { service.getSupportRequestDetail(requestId) }
            .body<SupportRequestDetailDto>()
            .toDomain()
    }

    override suspend fun createRequest(
        type: SupportRequestType,
        category: SupportCategory,
        subject: String,
        description: String,
        bookingId: String?,
        attachments: List<SupportAttachmentDraft>
    ): SupportResult<SupportRequestDetail> = request {
        require(subject.isNotBlank())
        require(description.isNotBlank())
        if (type == SupportRequestType.BOOKING) {
            require(!bookingId.isNullOrBlank())
        }
        checked {
            service.createSupportRequest(
                type = type.name,
                category = category.name,
                subject = subject.trim(),
                description = description.trim(),
                bookingId = bookingId?.takeIf { it.isNotBlank() },
                attachments = attachments
            )
        }.body<SupportRequestDetailDto>().toDomain()
    }

    override suspend fun submitAdditionalInfo(
        requestId: String,
        message: String,
        attachments: List<SupportAttachmentDraft>
    ): SupportResult<SupportRequestDetail> = request {
        require(requestId.isNotBlank())
        require(message.isNotBlank() || attachments.isNotEmpty())
        checked {
            service.submitSupportAdditionalInfo(
                requestId = requestId,
                message = message.trim(),
                attachments = attachments
            )
        }.body<SupportRequestDetailDto>().toDomain()
    }

    override suspend fun loadUserBookings(): List<SupportBookingSummary> {
        val user = session.currentUser.value ?: return emptyList()
        return try {
            val combined = mutableListOf<SupportBookingSummary>()
            if (AccountRole.SERVICE_PROVIDER in user.roles) {
                combined += jobsRepository.getProviderBookings().mapNotNull { job ->
                    val bookingId = job.bookingId ?: job.id.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    SupportBookingSummary(
                        bookingId = bookingId,
                        title = job.title.ifBlank { job.category },
                        counterpartyName = job.customerName,
                        scheduledDate = job.preferredDate,
                        status = job.status
                    )
                }
            }
            if (AccountRole.CUSTOMER in user.roles || combined.isEmpty()) {
                combined += jobsRepository.getCustomerBookings().map { booking ->
                    SupportBookingSummary(
                        bookingId = booking.id,
                        title = booking.title.ifBlank { booking.category },
                        counterpartyName = "",
                        scheduledDate = booking.scheduledStart.take(10),
                        status = booking.status
                    )
                }
            }
            combined.distinctBy { it.bookingId }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun checked(call: suspend () -> HttpResponse): HttpResponse {
        requireAuthenticated()
        val response = call()
        requireAuthenticated()
        if (!response.status.isSuccess()) throw SupportHttpFailure(response.status.value)
        return response
    }

    private fun requireAuthenticated() {
        if (session.currentUser.value == null) {
            throw SupportHttpFailure(401)
        }
    }

    private suspend fun <T> request(block: suspend () -> T): SupportResult<T> = try {
        val value = block()
        requireAuthenticated()
        SupportResult.Success(value)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: SupportHttpFailure) {
        SupportResult.Failure(
            when (failure.status) {
                400, 422 -> SupportFailure.VALIDATION
                401 -> SupportFailure.UNAUTHENTICATED
                403 -> SupportFailure.FORBIDDEN
                404 -> SupportFailure.NOT_FOUND
                else -> SupportFailure.SERVER
            }
        )
    } catch (_: SerializationException) {
        SupportResult.Failure(SupportFailure.INVALID_RESPONSE)
    } catch (_: ContentConvertException) {
        SupportResult.Failure(SupportFailure.INVALID_RESPONSE)
    } catch (_: NoTransformationFoundException) {
        SupportResult.Failure(SupportFailure.INVALID_RESPONSE)
    } catch (_: IllegalArgumentException) {
        SupportResult.Failure(SupportFailure.VALIDATION)
    } catch (_: InvalidSupportResponse) {
        SupportResult.Failure(SupportFailure.INVALID_RESPONSE)
    } catch (_: Exception) {
        SupportResult.Failure(SupportFailure.NETWORK)
    }

    private class SupportHttpFailure(val status: Int) : Exception()
    private class InvalidSupportResponse : Exception()

    private companion object {
        const val PAGE_SIZE = 50
    }
}
