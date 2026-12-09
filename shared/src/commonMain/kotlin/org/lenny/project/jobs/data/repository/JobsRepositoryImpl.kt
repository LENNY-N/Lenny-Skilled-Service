package org.lenny.project.jobs.data.repository

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.lenny.project.setup.data.dto.ProviderOnboardingStatusResponse
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.home.data.dto.CategoryResponse
import org.lenny.project.jobs.data.dto.*
import org.lenny.project.jobs.domain.model.*
import org.lenny.project.jobs.domain.repository.JobsRepository
import kotlin.math.roundToLong

internal class JobsRepositoryImpl(
    private val service: Service,
    private val categoryDao: CategoryDao,
    private val sessionManager: SessionManager? = null,
    private val submittedProposalsStore: SubmittedProposalsStore = InMemorySubmittedProposalsStore(),
    private val submittedFeedbackStore: SubmittedFeedbackStore = InMemorySubmittedFeedbackStore()
) : JobsRepository {
    private var cachedWeeklyCategoryIds: Set<String>? = null
    override suspend fun getProviderBookings(): List<JobRequest> {
        val invitations = invitationIdsByRequest()
        return allPages<ProviderBookingResponse>(service::getProviderBookings)
            .map { it.toDomain(invitations[it.requestId]) }
    }

    override suspend fun getProviderBooking(bookingId: String): JobRequest? {
        val response = service.getProviderBooking(bookingId)
        if (response.status.value == 404) return null
        val booking = response.checked().body<ProviderBookingResponse>()
        val invitationId = invitationIdsByRequest()[booking.requestId]
        return booking.toDomain(invitationId)
    }

    private suspend fun invitationIdsByRequest(): Map<String, String> = try {
        allPages<ProviderInvitationResponse>(service::getProviderInvitations)
            .associate { it.requestId to it.invitationId }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        emptyMap()
    }

    override suspend fun getCustomerBookings(status: String?): List<CustomerBooking> = coroutineScope {
        val bookingsDeferred = async {
            allPages<CustomerBookingResponse> { page, size -> service.getCustomerBookings(page, size, status) }
        }
        val requestsDeferred = async {
            try {
                allPages<CustomerServiceRequestResponse>(service::getCustomerServiceRequests).associateBy { it.id }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                emptyMap()
            }
        }
        val requestsById = requestsDeferred.await()
        bookingsDeferred.await().map { booking ->
            booking.toDomain(request = requestsById[booking.requestId])
        }
    }

    override suspend fun getCustomerBooking(bookingId: String): CustomerBooking? = coroutineScope {
        val response = service.getCustomerBooking(bookingId)
        if (response.status.value == 404) return@coroutineScope null
        val booking = response.checked().body<CustomerBookingResponse>()
        val requestDeferred = async {
            try {
                val requestResponse = service.getCustomerServiceRequestDetails(booking.requestId)
                if (requestResponse.status.isSuccess()) requestResponse.body<CustomerServiceRequestResponse>() else null
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }
        val proposalDeferred = async {
            try {
                val proposalResponse = service.getCustomerProposal(booking.proposalId)
                if (proposalResponse.status.isSuccess()) proposalResponse.body<CustomerProposalResponse>().proposal else null
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
        }
        booking.toDomain(request = requestDeferred.await(), proposal = proposalDeferred.await())
    }

    private suspend fun CustomerBookingResponse.toDomain(
        request: CustomerServiceRequestResponse? = null,
        proposal: ProposalResponse? = null
    ): CustomerBooking {
        val category = request?.categoryId?.takeIf { it.isNotBlank() }?.let { categoryName(it) }.orEmpty()
        val resolvedTitle = request?.title?.trim()?.takeIf { it.isNotBlank() } ?: category
        return CustomerBooking(
            id = id,
            requestId = requestId,
            proposalId = proposalId,
            providerId = providerId,
            status = resolvedBookingStatus(status, cancelledAt, cancellationReason, statusHistory),
            agreedPrice = agreedPrice,
            currency = currency,
            description = description.ifBlank { request?.description.orEmpty() },
            generalArea = generalArea.ifBlank { request?.generalArea.orEmpty() },
            exactLocation = exactLocation.orEmpty().ifBlank { request?.exactLocation.orEmpty() },
            locationUrl = locationUrl?.takeIf(String::isNotBlank) ?: request?.locationUrl,
            scheduledStart = scheduledStart,
            scheduledEnd = scheduledEnd,
            title = resolvedTitle,
            category = category,
            conditions = proposal?.conditions.orEmpty(),
            expectedTimeline = proposal?.expectedTimeline.orEmpty(),
            specialInstructions = request?.specialInstructions.orEmpty(),
            cancellationReason = cancellationReason,
            availableActions = parseAvailableActions(availableActions),
            canProposeReschedule = canProposeReschedule,
            reschedule = reschedule?.toDomain(),
            sessions = sessions.mapIndexed { index, session -> session.toDomain(index + 1) }
        )
    }

    private suspend fun ProviderBookingResponse.toDomain(invitationId: String? = null): JobRequest {
        val local = scheduledLocalStart ?: (kotlin.time.Instant.parse(scheduledStart) + kotlin.time.Duration.parse("3h")).toString()
        return JobRequest(
            id = requestId, bookingId = id, kind = if (invitationId != null) JobsTab.INVITED else JobsTab.POSTED,
            customerId = customerId,
            customerName = customerName.orEmpty(), title = title, category = categoryName(categoryId),
            description = description, location = generalArea, exactLocation = exactLocation,
            invitationId = invitationId,
            customerPhone = customerPhone,
            locationUrl = locationUrl,
            preferredDate = local.substringBefore('T'), timeWindow = local.substringAfter('T').take(5),
            budgetMin = agreedPrice.toIntString(), budgetMax = agreedPrice.toIntString(),
            status = resolvedBookingStatus(status, cancelledAt, cancellationReason, statusHistory),
            availableActions = parseAvailableActions(availableActions),
            canProposeReschedule = canProposeReschedule,
            reschedule = reschedule?.toDomain(),
            sessions = sessions.mapIndexed { index, session -> session.toDomain(index + 1) }
        )
    }

    override suspend fun loadImage(attachmentId: String): ByteArray =
        service.downloadRequestAttachment(attachmentId).checked().body()

    override suspend fun uploadImage(requestId: String, photoId: Int, bytes: ByteArray) {
        require(bytes.isNotEmpty())
        val extension = when {
            bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "jpg"
            bytes.size >= 8 && bytes.take(4).toByteArray().contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)) -> "png"
            bytes.size >= 12 && bytes.copyOfRange(8, 12).decodeToString() == "WEBP" -> "webp"
            bytes.size >= 6 && bytes.copyOfRange(0, 3).decodeToString() == "GIF" -> "gif"
            bytes.size >= 12 && bytes.copyOfRange(4, 8).decodeToString() == "ftyp" -> "heic"
            else -> error("Unsupported image format")
        }
        val filename = "request-photo-$photoId.$extension"
        // Reconcile with the server as an upload can succeed even if its response is lost.
        val existing = service.getCustomerServiceRequestDetails(requestId).checked().body<CustomerServiceRequestResponse>()
        if (existing.attachments.any { it.originalFilename == filename }) return
        val type = if (extension == "jpg") "image/jpeg" else "image/$extension"
        service.uploadRequestAttachment(requestId, bytes, filename, type).checked()
    }

    override fun observeJobs(role: JobsRole, accountId: String) =
        observeJobsFeed(role, accountId).map { it.jobs }

    override fun observeJobsFeed(role: JobsRole, accountId: String) = flow {
        if (accountId.isBlank()) {
            emit(JobsFeed(emptyList()))
            return@flow
        }
        var verificationRequirement: JobsVerificationRequirement? = null
        val jobs = when (role) {
            JobsRole.CUSTOMER -> allPages<CustomerServiceRequestResponse>(service::getCustomerServiceRequests)
                .map { it.toDomain(accountId) }
            JobsRole.PROVIDER -> coroutineScope {
                val invitations = async {
                    allPages<ProviderInvitationResponse>(service::getProviderInvitations).map { it.toDomain() }
                }
                val postings = async {
                    try {
                        allPages<ProviderJobResponse>(service::getMatchedJobs).map { it.toDomain() }
                    } catch (error: MarketplaceApiException) {
                        if (error.status !in setOf(403, 409) ||
                            error.code != "PROVIDER_NOT_MARKETPLACE_ELIGIBLE") throw error
                        verificationRequirement = providerVerificationRequirement()
                        emptyList()
                    }
                }
                invitations.await() + postings.await()
            }
        }
        emit(JobsFeed(jobs, verificationRequirement))
    }

    override suspend fun getCustomerRequests(): List<JobRequest> =
        allPages<CustomerServiceRequestResponse>(service::getCustomerServiceRequests)
            .map { it.toDomain() }

    private suspend fun providerVerificationRequirement(): JobsVerificationRequirement = try {
        val status = service.getProviderOnboarding().checked().body<ProviderOnboardingStatusResponse>()
        when (status.verificationStatus?.uppercase()) {
            "PENDING", "SUBMITTED", "UNDER_REVIEW", "IN_REVIEW" -> JobsVerificationRequirement.UNDER_REVIEW
            "NOT_SUBMITTED", "UNVERIFIED", "REJECTED" -> JobsVerificationRequirement.REQUIRED
            else -> JobsVerificationRequirement.CHECK_STATUS
        }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        JobsVerificationRequirement.CHECK_STATUS
    }

    override suspend fun getRequest(requestId: String, role: JobsRole, invitationId: String?): JobRequest? =
        when {
            role == JobsRole.CUSTOMER -> {
                val response = service.getCustomerServiceRequestDetails(requestId)
                if (response.status.value == 404) null
                else response.checked().body<CustomerServiceRequestResponse>().toDomain()
            }
            invitationId != null -> {
                val response = service.getProviderInvitationDetails(invitationId)
                if (response.status.value in setOf(403, 404)) {
                    fetchProviderProposalsFromServer(includeWithdrawn = true)?.get(requestId)
                        ?.toApplicationRequest()?.copy(kind = JobsTab.INVITED, invitationId = invitationId)
                }
                else response.checked().body<ProviderInvitationResponse>().toDomain()
                    .takeIf { it.id == requestId }
            }
            else -> {
                val response = service.getProviderJob(requestId)
                if (response.status.value !in setOf(403, 404)) {
                    response.checked().body<ProviderJobResponse>().toDomain()
                } else {
                    val proposal = fetchProviderProposalsFromServer(includeWithdrawn = true)?.get(requestId)
                    if (proposal != null) proposal.toApplicationRequest()
                    else getProviderBookings().firstOrNull { it.id == requestId }
                }
            }
        }

    override suspend fun cancelRequest(requestId: String) {
        service.cancelCustomerServiceRequest(requestId).checked()
    }

    override suspend fun respondToInvitation(invitationId: String, accept: Boolean) {
        if (accept) service.acceptProviderInvitation(invitationId).checked()
        else service.declineProviderInvitation(invitationId).checked()
    }

    override suspend fun createDirectInvitation(
        providerId: String,
        categoryId: String,
        description: String,
        exactLocation: String,
        generalArea: String,
        preferredDate: String,
        preferredStartTime: String?,
        preferredEndTime: String?,
        budgetMin: Double?,
        budgetMax: Double?,
        urgency: String?,
        specialInstructions: String?,
        title: String?,
        locationUrl: String?
    ): Result<String> = try {
        val input = ServiceRequestInput(
            categoryId, description, generalArea, exactLocation, preferredDate,
            preferredStartTime, preferredEndTime, budgetMin, budgetMax, urgency, specialInstructions, title, locationUrl
        )
        Result.success(createRequest(input, type = "DIRECT_INVITATION", providerId = providerId))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun createPosting(input: ServiceRequestInput): String =
        createRequest(input, type = "JOB_POSTING")

    private suspend fun createRequest(input: ServiceRequestInput, type: String, providerId: String? = null): String {
        val description = input.description.trim()
        require(description.length in MIN_SERVICE_DESCRIPTION_LENGTH..4000)
        val address = serviceLocationAddress(input.exactLocation)
        val link = input.locationUrl?.trim()?.takeIf(String::isNotBlank) ?: serviceLocationLink(input.exactLocation)
        require(address.length <= MAX_SERVICE_ADDRESS_LENGTH)
        require(link == null || isGoogleMapsLink(link))
        require(address.isNotBlank() || link != null)
        val request = CreateServiceRequestRequest(
            type = type,
            categoryId = input.categoryId,
            description = description,
            title = input.title,
            exactLocation = address.takeIf(String::isNotBlank),
            locationUrl = link,
            generalArea = input.generalArea,
            preferredDate = input.preferredDate,
            providerId = providerId,
            preferredStartTime = input.preferredStartTime,
            preferredEndTime = input.preferredEndTime,
            budgetMin = input.budgetMin,
            budgetMax = input.budgetMax,
            urgency = input.urgency,
            specialInstructions = input.specialInstructions
        )
        val isInvitation = type == "DIRECT_INVITATION"
        val response = try {
            service.createCustomerServiceRequest(request)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (isInvitation) logInvitationFailure("transport", error)
            throw error
        }
        if (!response.status.isSuccess()) {
            val body = try {
                response.bodyAsText()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
            val problem = parseInvitationProblem(body)
            val diagnostic = invitationRejectionLog(response.status.value, problem, input, providerId)
            println(if (isInvitation) diagnostic else diagnostic.replace("LennyInvitation:", "LennyPosting:"))
            throw MarketplaceApiException(response.status.value, problem.invitationErrorCode())
        }

        response.checked()
        return try {
            response.body<CreatedRequest>().id
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (isInvitation) logInvitationFailure("response_decode", error, response.status.value)
            throw error
        }
    }

    override suspend fun requestPublication(requestId: String) {
        service.requestPublication(requestId).checked()
    }

    override suspend fun getPostingFee(requestId: String): PostingFee {
        val response = service.getPostingFee(requestId).checked()
        val raw = response.bodyAsText()
        println("LennyPayment: getPostingFee requestId=$requestId http=${response.status.value} body=$raw")
        return json.decodeFromString<PostingFeeResponse>(raw).let {
            PostingFee(
                it.amount,
                it.currency,
                it.status.orEmpty(),
                it.failureReason?.takeIf(String::isNotBlank)
            )
        }
    }

    override suspend fun startPostingPayment(requestId: String): PostingPayment =
        service.startPostingPayment(requestId).checked().body<PostingPaymentResponse>().let {
            val url = it.checkoutUrl ?: it.nextAction?.url
            val reason = it.failureReason?.takeIf(String::isNotBlank)
                ?: it.nextAction?.instructions?.takeIf(String::isNotBlank)
            PostingPayment(
                url?.takeIf { candidate -> candidate.startsWith("https://", ignoreCase = true) },
                it.status,
                it.published,
                it.verifiedAt,
                reason
            )
        }

    override suspend fun submitPostingPayment(
        requestId: String,
        bankAccount: String,
        transactionReference: String
    ): PostingPayment {
        println("LennyPayment: submitPostingPayment requestId=$requestId bankAccount='$bankAccount' ft='$transactionReference'")
        val response = service.submitPostingPayment(requestId, bankAccount, transactionReference).checked()
        val raw = response.bodyAsText()
        println("LennyPayment: submitPostingPayment http=${response.status.value} body=$raw")
        return json.decodeFromString<PostingPaymentResponse>(raw).let {
            val reason = it.failureReason?.takeIf(String::isNotBlank)
                ?: it.nextAction?.instructions?.takeIf(String::isNotBlank)
            PostingPayment(null, it.status, it.published, it.verifiedAt, reason)
        }
    }
//    override suspend fun getPostingFee(requestId: String): PostingFee =
//        service.getPostingFee(requestId).checked().body<PostingFeeResponse>().let {
//            PostingFee(
//                it.amount,
//                it.currency,
//                it.status.orEmpty(),
//                it.failureReason?.takeIf(String::isNotBlank)
//            )
//        }
//
//    override suspend fun startPostingPayment(requestId: String): PostingPayment =
//        service.startPostingPayment(requestId).checked().body<PostingPaymentResponse>().let {
//            val url = it.checkoutUrl ?: it.nextAction?.url
//            val reason = it.failureReason?.takeIf(String::isNotBlank)
//                ?: it.nextAction?.instructions?.takeIf(String::isNotBlank)
//            PostingPayment(
//                url?.takeIf { candidate -> candidate.startsWith("https://", ignoreCase = true) },
//                it.status,
//                it.published,
//                it.verifiedAt,
//                reason
//            )
//        }
//
//    override suspend fun submitPostingPayment(
//        requestId: String,
//        bankAccount: String,
//        transactionReference: String
//    ): PostingPayment = service.submitPostingPayment(requestId, bankAccount, transactionReference)
//        .checked().body<PostingPaymentResponse>().let {
//            val reason = it.failureReason?.takeIf(String::isNotBlank)
//                ?: it.nextAction?.instructions?.takeIf(String::isNotBlank)
//            PostingPayment(null, it.status, it.published, it.verifiedAt, reason)
//        }

    override suspend fun getProposals(requestId: String): List<JobProposal> =
        allPages<CustomerProposalResponse> { page, size -> service.getCustomerProposals(requestId, page, size) }
            .map { response -> response.proposal.toDomain(requestId) }

    override suspend fun submitProposal(requestId: String, proposal: ProposalInput): JobProposal {
        val created = service.submitProposal(
            requestId,
            ProposalRequest(
                proposedPrice = proposal.proposedPrice,
                expectedTimeline = proposal.expectedTimeline,
                providerMessage = proposal.providerMessage,
                weeklyOccurrences = proposal.weeklyOccurrences
            )
        ).checked().body<ProposalResponse>().toDomain(fallbackRequestId = requestId)
        submittedProposalsStore.saveProposal(currentAccountId(), requestId, created)
        return created
    }

    override suspend fun withdrawProposal(proposalId: String, requestId: String?): JobProposal {
        val withdrawn = service.withdrawProposal(proposalId).checked().body<ProposalResponse>()
            .toDomain(fallbackRequestId = requestId.orEmpty())
        val targetRequestId = withdrawn.requestId.ifBlank { requestId.orEmpty() }
        if (targetRequestId.isNotBlank()) {
            val accountId = currentAccountId()
            submittedProposalsStore.removeProposal(accountId, targetRequestId)
            submittedProposalsStore.clearConflict(accountId, targetRequestId)
        }
        return withdrawn
    }

    override suspend fun getSubmittedProposal(requestId: String): JobProposal? =
        fetchProviderProposalsFromServer(includeWithdrawn = true)?.get(requestId)
            ?: submittedProposalsStore.getProposal(currentAccountId(), requestId)

    override suspend fun getSubmittedProposals(): Map<String, JobProposal> =
        fetchProviderProposalsFromServer()
            ?: submittedProposalsStore.getProposals(currentAccountId())

    override suspend fun getProviderApplications(knownRequests: List<JobRequest>): List<JobRequest> {
        val knownById = knownRequests.associateBy { it.id }
        return loadProviderProposals().values.map { proposal ->
            val request = knownById[proposal.requestId] ?: run {
                val response = service.getProviderJob(proposal.requestId)
                if (response.status.value in setOf(403, 404)) proposal.toApplicationRequest()
                else response.checked().body<ProviderJobResponse>().toDomain()
            }
            request.copy(myProposalId = proposal.id, myProposalStatus = proposal.status)
        }
    }

    // Closed requests may no longer expose job details. Keep the real application
    // visible, using the UI's existing empty-field labels rather than invented job data.
    private fun JobProposal.toApplicationRequest() = JobRequest(
        id = requestId,
        kind = JobsTab.POSTED,
        customerId = "",
        customerName = "",
        title = "",
        category = "",
        myProposalId = id,
        myProposalStatus = status,
        postedAt = createdAt
    )

    private suspend fun loadProviderProposals(): Map<String, JobProposal> {
        val items = allPages<ProposalResponse>(service::getProviderProposals)
            .map { it.toDomain() }
            .filter { it.requestId.isNotBlank() }
        val byRequest = linkedMapOf<String, JobProposal>()
        for (proposal in items) {
            val existing = byRequest[proposal.requestId]
            if (existing == null || proposal.createdAt >= existing.createdAt) {
                byRequest[proposal.requestId] = proposal
            }
        }
        submittedProposalsStore.replaceProposals(currentAccountId(), byRequest.filterValues { it.status != "WITHDRAWN" })
        return byRequest
    }

    private suspend fun fetchProviderProposalsFromServer(includeWithdrawn: Boolean = false): Map<String, JobProposal>? = try {
        loadProviderProposals().filterValues { includeWithdrawn || it.status != "WITHDRAWN" }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    override suspend fun getSubmittedConflictRequestIds(): Set<String> =
        submittedProposalsStore.getConflictRequestIds(currentAccountId())

    override suspend fun markProposalSubmittedConflict(requestId: String) {
        submittedProposalsStore.markConflict(currentAccountId(), requestId)
    }

    private suspend fun currentAccountId(): String =
        sessionManager?.restoreUser()?.id ?: sessionManager?.currentUser?.value?.id.orEmpty()

    private fun ProposalResponse.toDomain(fallbackRequestId: String = "") = JobProposal(
        id = id,
        providerId = providerId,
        proposedPrice = proposedPrice,
        expectedTimeline = expectedTimeline,
        providerMessage = providerMessage,
        status = status,
        createdAt = createdAt,
        requestId = requestId.ifBlank { fallbackRequestId },
        conditions = conditions,
        weeklyOccurrences = weeklyOccurrences.coerceAtLeast(1)
    )

    override suspend fun acceptProposal(proposalId: String, window: BookingWindow): BookingWindow {
        val response = service.acceptProposal(
            proposalId,
            AcceptProposalRequest(window.scheduledStart, window.scheduledEnd)
        ).checked()
        val created = runCatching { response.body<AcceptProposalBookingResponse>() }.getOrNull()
        return if (created != null && created.scheduledStart.isNotBlank()) {
            BookingWindow(created.scheduledStart, created.scheduledEnd ?: window.scheduledEnd)
        } else {
            window
        }
    }

    override suspend fun submitProviderFeedback(
        bookingId: String,
        rating: Int,
        comment: String?
    ): Result<Unit> = submitFeedback(bookingId, JobsRole.CUSTOMER, rating, comment) { payload ->
        service.submitProviderFeedback(bookingId, payload)
    }

    override suspend fun hasSubmittedProviderFeedback(bookingId: String): Boolean =
        submittedFeedbackStore.isSubmitted(currentAccountId(), JobsRole.CUSTOMER, bookingId)

    override suspend fun submitCustomerFeedback(
        bookingId: String,
        rating: Int,
        comment: String?
    ): Result<Unit> = submitFeedback(bookingId, JobsRole.PROVIDER, rating, comment) { payload ->
        service.submitCustomerFeedback(bookingId, payload)
    }

    override suspend fun hasSubmittedCustomerFeedback(bookingId: String): Boolean =
        submittedFeedbackStore.isSubmitted(currentAccountId(), JobsRole.PROVIDER, bookingId)

    override suspend fun submitReport(
        reportedAccountId: String,
        category: org.lenny.project.jobs.domain.model.ReportCategory,
        description: String,
        relatedEntityType: org.lenny.project.jobs.domain.model.ReportEntityType?,
        relatedEntityId: String?
    ): Result<Unit> {
        val trimmedAccountId = reportedAccountId.trim()
        val trimmedDescription = description.trim()
        if (trimmedAccountId.isBlank() || trimmedDescription.isBlank() || trimmedDescription.length > 2000) {
            return Result.failure(IllegalArgumentException("Invalid report parameters"))
        }
        return try {
            service.createReport(
                org.lenny.project.jobs.data.dto.CreateReportRequest(
                    reportedAccountId = trimmedAccountId,
                    category = category.name,
                    description = trimmedDescription,
                    relatedEntityType = relatedEntityType?.name,
                    relatedEntityId = relatedEntityId?.trim()?.takeIf { it.isNotEmpty() }
                )
            ).checked()
            Result.success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    override suspend fun startProviderBooking(bookingId: String, actionPath: String?): Result<BookingActionResult> =
        performBookingAction { service.startProviderBooking(bookingId, actionPath) }

    override suspend fun reportProviderBookingComplete(bookingId: String, actionPath: String?): Result<BookingActionResult> =
        performBookingAction { service.reportProviderBookingComplete(bookingId, actionPath) }

    override suspend fun confirmCustomerBookingCompletion(bookingId: String, actionPath: String?): Result<BookingActionResult> =
        performBookingAction { service.confirmCustomerBookingCompletion(bookingId, actionPath) }

    override suspend fun cancelCustomerBooking(
        bookingId: String,
        reason: String?,
        actionPath: String?
    ): Result<BookingActionResult> = performBookingAction {
        service.cancelCustomerBooking(bookingId, reason, actionPath)
    }

    override suspend fun cancelProviderBooking(
        bookingId: String,
        reason: String?,
        actionPath: String?
    ): Result<BookingActionResult> = performBookingAction {
        service.cancelProviderBooking(bookingId, reason, actionPath)
    }

    override suspend fun proposeCustomerBookingReschedule(
        bookingId: String,
        scheduledStart: String,
        reason: String?
    ): Result<CustomerBooking> = try {
        val normalizedReason = reason?.trim()?.takeIf { it.isNotEmpty() }
        val response = service.proposeCustomerBookingReschedule(
            bookingId = bookingId,
            request = ProposeBookingRescheduleRequest(
                scheduledStart = scheduledStart,
                reason = normalizedReason
            )
        ).checked().body<CustomerBookingResponse>()
        Result.success(response.toDomain())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun respondToCustomerBookingReschedule(
        bookingId: String,
        rescheduleId: String,
        decision: org.lenny.project.jobs.domain.model.RescheduleDecision
    ): Result<CustomerBooking> = try {
        val response = service.respondToCustomerBookingReschedule(
            bookingId = bookingId,
            rescheduleId = rescheduleId,
            request = RespondToBookingRescheduleRequest(decision.name)
        ).checked().body<CustomerBookingResponse>()
        Result.success(response.toDomain())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun proposeProviderBookingReschedule(
        bookingId: String,
        scheduledStart: String,
        reason: String?
    ): Result<JobRequest> = try {
        val normalizedReason = reason?.trim()?.takeIf { it.isNotEmpty() }
        val response = service.proposeProviderBookingReschedule(
            bookingId = bookingId,
            request = ProposeBookingRescheduleRequest(
                scheduledStart = scheduledStart,
                reason = normalizedReason
            )
        ).checked().body<ProviderBookingResponse>()
        Result.success(response.toDomain())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    override suspend fun respondToProviderBookingReschedule(
        bookingId: String,
        rescheduleId: String,
        decision: org.lenny.project.jobs.domain.model.RescheduleDecision
    ): Result<JobRequest> = try {
        val response = service.respondToProviderBookingReschedule(
            bookingId = bookingId,
            rescheduleId = rescheduleId,
            request = RespondToBookingRescheduleRequest(decision.name)
        ).checked().body<ProviderBookingResponse>()
        Result.success(response.toDomain())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private suspend inline fun performBookingAction(
        call: () -> HttpResponse
    ): Result<BookingActionResult> = try {
        val body = call().checked().body<BookingActionResponse>()
        Result.success(BookingActionResult(status = body.status, availableActions = parseAvailableActions(body.availableActions)))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private suspend inline fun submitFeedback(
        bookingId: String,
        role: JobsRole,
        rating: Int,
        comment: String?,
        call: (org.lenny.project.jobs.data.dto.BookingFeedbackRequest) -> HttpResponse
    ): Result<Unit> {
        require(rating in 1..5) { "Rating must be between 1 and 5" }
        val normalizedComment = comment?.trim()?.takeIf { it.isNotEmpty() }
        return try {
            call(org.lenny.project.jobs.data.dto.BookingFeedbackRequest(rating, normalizedComment)).checked()
            submittedFeedbackStore.markSubmitted(currentAccountId(), role, bookingId)
            Result.success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if ((error as? MarketplaceApiException)?.status == 409) {
                submittedFeedbackStore.markSubmitted(currentAccountId(), role, bookingId)
            }
            Result.failure(error)
        }
    }

    override suspend fun isWeeklyBookingCategory(categoryId: String, categoryName: String): Boolean {
        val normalizedId = categoryId.trim()
        val normalizedName = categoryName.trim().lowercase()
        if (normalizedName == "house cleaning" || normalizedName == "tutoring") return true
        if (normalizedId.isBlank()) return false

        val eligibleIds = cachedWeeklyCategoryIds ?: loadWeeklyEligibleCategoryIds()?.also {
            cachedWeeklyCategoryIds = it
        }
        if (eligibleIds != null) return normalizedId in eligibleIds

        val daoName = categoryName(normalizedId).trim().lowercase()
        return daoName == "house cleaning" || daoName == "tutoring"
    }

    private suspend fun loadWeeklyEligibleCategoryIds(): Set<String>? = try {
        val response = service.getCategories()
        if (!response.status.isSuccess()) return null
        val categories = response.body<List<CategoryResponse>>()
        val eligibleParentNames = setOf("house cleaning", "tutoring")
        val allById = linkedMapOf<String, CategoryResponse>()
        fun collect(items: List<CategoryResponse>) {
            for (item in items) {
                allById[item.id] = item
                if (item.subcategories.isNotEmpty()) collect(item.subcategories)
            }
        }
        collect(categories)

        val rootIds = allById.values
            .filter { it.name.en.trim().lowercase() in eligibleParentNames }
            .map { it.id }
            .toMutableSet()

        fun isUnderEligibleRoot(category: CategoryResponse): Boolean {
            if (category.id in rootIds) return true
            var parentId = category.parentId
            val visited = hashSetOf(category.id)
            while (!parentId.isNullOrBlank() && visited.add(parentId)) {
                if (parentId in rootIds) return true
                parentId = allById[parentId]?.parentId
            }
            return false
        }

        val eligible = hashSetOf<String>()
        fun addSubtree(category: CategoryResponse) {
            eligible += category.id
            category.subcategories.forEach(::addSubtree)
        }
        for (item in allById.values) {
            if (isUnderEligibleRoot(item)) addSubtree(item)
        }
        eligible
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private suspend fun categoryName(categoryId: String): String =
        categoryDao.getAll().firstOrNull { it.id == categoryId }?.nameEn.orEmpty()

    private suspend fun CustomerServiceRequestResponse.toDomain(accountId: String = "") = JobRequest(
        id = id,
        kind = if (type == "DIRECT_INVITATION") JobsTab.INVITED else JobsTab.POSTED,
        customerId = accountId,
        customerName = "",
        providerId = providerId,
        title = title?.trim()?.takeIf { it.isNotBlank() } ?: categoryName(categoryId),
        category = categoryName(categoryId),
        categoryId = categoryId,
        attachments = attachments.map { RequestAttachment(it.id, it.originalFilename, it.contentType) },
        description = description.orEmpty(),
        location = generalArea,
        preferredDate = preferredDate,
        preferredStartTime = preferredStartTime,
        preferredEndTime = preferredEndTime,
        timeWindow = schedule(preferredStartTime, preferredEndTime),
        budgetMin = budgetMin?.toIntString().orEmpty(),
        budgetMax = budgetMax?.toIntString().orEmpty(),
        urgency = urgency,
        instructions = specialInstructions.orEmpty(),
        status = status,
        invitationStatus = invitationStatus,
        exactLocation = exactLocation,
        locationUrl = locationUrl
    )

    private suspend fun ProviderInvitationResponse.toDomain() = JobRequest(
        id = requestId,
        kind = JobsTab.INVITED,
        customerId = customerId,
        customerName = customerName.orEmpty(),
        title = title?.trim()?.takeIf { it.isNotBlank() } ?: categoryName(categoryId),
        category = categoryName(categoryId),
        categoryId = categoryId,
        attachments = attachments.map { RequestAttachment(it.id, it.originalFilename, it.contentType) },
        description = description.orEmpty(),
        location = generalArea,
        preferredDate = preferredDate,
        preferredStartTime = preferredStartTime,
        preferredEndTime = preferredEndTime,
        timeWindow = schedule(preferredStartTime, preferredEndTime),
        budgetMin = budgetMin?.toIntString().orEmpty(),
        budgetMax = budgetMax?.toIntString().orEmpty(),
        urgency = urgency,
        instructions = specialInstructions.orEmpty(),
        status = invitationStatus,
        invitationId = invitationId,
        postedAt = createdAt,
        invitationStatus = invitationStatus,
        myProposalId = myProposal?.id,
        myProposalStatus = myProposal?.status
    )

    private suspend fun ProviderJobResponse.toDomain() = JobRequest(
        id = id,
        kind = JobsTab.POSTED,
        customerId = customerId,
        customerName = customerName.orEmpty(),
        title = title?.trim()?.takeIf { it.isNotBlank() } ?: categoryName(categoryId),
        category = categoryName(categoryId),
        categoryId = categoryId,
        attachments = attachments.map { RequestAttachment(it.id, it.originalFilename, it.contentType) },
        description = description.orEmpty(),
        location = generalArea,
        preferredDate = preferredDate,
        preferredStartTime = preferredStartTime,
        preferredEndTime = preferredEndTime,
        timeWindow = schedule(preferredStartTime, preferredEndTime),
        budgetMin = budgetMin?.toIntString().orEmpty(),
        budgetMax = budgetMax?.toIntString().orEmpty(),
        instructions = specialInstructions.orEmpty(),
        status = status,
        postedAt = publishedAt,
        myProposalId = myProposal?.id,
        myProposalStatus = myProposal?.status
    )

    private fun Double.toIntString(): String = roundToLong().toString()

    private fun schedule(start: String?, end: String?): String = listOfNotNull(start, end).joinToString(" - ")

    private suspend fun HttpResponse.checked(): HttpResponse {
        if (!status.isSuccess()) {
            val rawBody = runCatching { bodyAsText() }.getOrNull().orEmpty()
            println("LennyPayment: httpError status=${status.value} body=$rawBody")
            val (code, detail) = try {
                val problem = json.parseToJsonElement(rawBody) as? JsonObject
                val parsedCode = (problem?.get("code") as? JsonPrimitive)?.contentOrNull
                val parsedDetail = listOf("detail", "message", "error", "title")
                    .firstNotNullOfOrNull { key ->
                        (problem?.get(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                    }
                parsedCode to parsedDetail
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { null to null }
            throw MarketplaceApiException(status.value, code, detail)
        }
        return this
    }

    private val json = Json { ignoreUnknownKeys = true }

    private suspend inline fun <reified T> allPages(
        crossinline fetch: suspend (page: Int, size: Int) -> HttpResponse
    ): List<T> = buildList {
        var page = 0
        do {
            val body = fetch(page++, 20).checked().body<JsonElement>()
            if (body is JsonArray) {
                addAll(json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(
                    kotlinx.serialization.serializer<T>()
                ), body))
                break
            }
            val result = json.decodeFromJsonElement(kotlinx.serialization.serializer<Page<T>>(), body)
            addAll(result.items)
        } while (result.hasNext)
    }

    @Serializable
    private data class Page<T>(val items: List<T>, val hasNext: Boolean = false)

    @Serializable
    private data class CreatedRequest(val id: String)
}
