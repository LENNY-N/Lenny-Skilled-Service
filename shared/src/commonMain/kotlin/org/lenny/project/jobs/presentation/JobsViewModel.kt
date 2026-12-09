package org.lenny.project.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.customers.domain.ProviderCustomersRepository
import org.lenny.project.customers.presentation.CustomerProfileUiState
import org.lenny.project.jobs.components.BookingReportUiState
import org.lenny.project.jobs.components.FeedbackErrorReason
import org.lenny.project.jobs.components.MAX_REPORT_DESCRIPTION_LENGTH
import org.lenny.project.jobs.components.MAX_RESCHEDULE_REASON_LENGTH
import org.lenny.project.jobs.components.ReportErrorReason
import org.lenny.project.jobs.components.RescheduleErrorReason
import org.lenny.project.jobs.components.RescheduleUiState
import org.lenny.project.jobs.components.buildAddisScheduledStartIso
import org.lenny.project.jobs.components.toFeedbackErrorReason
import org.lenny.project.jobs.components.toRescheduleError
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.model.CustomerJobsTab
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsFeed
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.ReportEntityType
import org.lenny.project.jobs.domain.model.RescheduleDecision
import org.lenny.project.jobs.domain.model.canCancelPosting
import org.lenny.project.providers.domain.repository.ProviderNotFoundException
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.jobs.domain.model.isPendingInvitation
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult

@OptIn(ExperimentalCoroutinesApi::class)
class JobsViewModel(
    private val repository: JobsRepository,
    private val role: JobsRole,
    accountId: String,
    private val detail: JobsDetailTarget? = null,
    private val providersRepository: ProvidersRepository? = null,
    private val customersRepository: ProviderCustomersRepository? = null,
    private val messagingRepository: MessagingRepository? = null
) : ViewModel() {
    private val providerTab = MutableStateFlow(org.lenny.project.jobs.domain.model.ProviderJobsTab.PENDING)
    private val customerTab = MutableStateFlow(CustomerJobsTab.ACTIVE)
    private val selectedTab = MutableStateFlow(JobsTab.INVITED)
    private val updateState = MutableStateFlow(JobsUiState(isLoading = false))
    private val retries = MutableStateFlow(0)
    private val customerJobs = mutableMapOf<CustomerProfileTarget, Job>()
    private val effectChannel = Channel<JobsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private var hasLoadedOnce = false
    private var lastLoadedState: JobsUiState? = null

    private val requests = retries.flatMapLatest {
        flow {
            if (!hasLoadedOnce) emit(JobsUiState())
            val source = if (detail == null) repository.observeJobsFeed(role, accountId)
            else flow { emit(JobsFeed(listOfNotNull(if (detail.bookingId != null) repository.getProviderBooking(detail.bookingId)
                else repository.getRequest(detail.requestId, role, detail.invitationId)))) }
            emitAll(source.map { feed ->
                var applicationsFailed = false
                val jobs = if (role == JobsRole.PROVIDER && detail == null && accountId.isNotBlank()) {
                    try {
                        val applications = repository.getProviderApplications(feed.jobs)
                        (feed.jobs + applications).associateBy { it.id }.values.toList()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        applicationsFailed = true
                        feed.jobs
                    }
                } else feed.jobs
                var bookingsFailed = false
                val bookings = if (detail == null && accountId.isNotBlank()) try {
                    when (role) {
                        JobsRole.PROVIDER -> repository.getProviderBookings()
                        JobsRole.CUSTOMER -> repository.getCustomerBookings().map { it.toJobRequest(accountId) }
                    }
                } catch (error: CancellationException) { throw error }
                catch (_: Exception) { bookingsFailed = true; emptyList() } else emptyList()
                val profiles = mutableMapOf<String, org.lenny.project.home.Provider>()
                val failures = mutableSetOf<String>()
                val missing = mutableSetOf<String>()
                if (role == JobsRole.CUSTOMER) {
                    (jobs + bookings).mapNotNull { it.providerId }.distinct().forEach { id ->
                        val result = providersRepository?.getProvider(id)
                        kotlinx.coroutines.currentCoroutineContext().ensureActive()
                        val provider = result?.getOrNull()
                        if (provider != null) {
                            profiles[id] = provider
                        } else if (result?.exceptionOrNull() is ProviderNotFoundException) {
                            missing.add(id)
                        } else {
                            failures.add(id)
                        }
                    }
                } else {
                    (jobs + bookings).mapNotNull { it.providerId }.distinct().forEach { id ->
                        val result = providersRepository?.getProvider(id)
                        kotlinx.coroutines.currentCoroutineContext().ensureActive()
                        result?.getOrNull()?.let { profiles[id] = it } ?: failures.add(id)
                    }
                }
                val submitted = if (role == JobsRole.PROVIDER) repository.getSubmittedProposals() else emptyMap()
                val resolvedJobs = if (role == JobsRole.PROVIDER) jobs.map { job ->
                    submitted[job.id]?.let { proposal ->
                        job.copy(myProposalId = proposal.id, myProposalStatus = proposal.status)
                    } ?: job
                } else jobs
                val submittedIds = if (role == JobsRole.PROVIDER) {
                    submitted.keys + repository.getSubmittedConflictRequestIds()
                } else emptySet()
                if (role == JobsRole.PROVIDER && customersRepository != null) {
                    loadCustomers((jobs + bookings).map { CustomerProfileTarget(it.id, it.invitationId) }.distinct())
                }
                val alreadyReviewed = detail?.bookingId?.let { id ->
                    role == JobsRole.PROVIDER && repository.hasSubmittedCustomerFeedback(id)
                } == true
                val blockedIds = if (detail == null && accountId.isNotBlank()) {
                    (messagingRepository?.getBlockedUsers() as? MessagingResult.Success)
                        ?.data
                        ?.map { it.blockedAccountId }
                        ?.toSet()
                        .orEmpty()
                } else emptySet()
                hasLoadedOnce = true
                updateState.update {
                    it.copy(
                        isRefreshing = false,
                        customerFeedback = if (alreadyReviewed) {
                            it.customerFeedback.copy(isSubmitted = true, isSheetOpen = false)
                        } else {
                            it.customerFeedback
                        }
                    )
                }
                JobsUiState(jobs = resolvedJobs, bookings = bookings, bookingsFailed = bookingsFailed,
                    applicationsFailed = applicationsFailed,
                    verificationRequirement = feed.verificationRequirement,
                    isLoading = false, providers = profiles, providerFailures = failures,
                    missingProviders = missing,
                    blockedAccountIds = blockedIds,
                    submittedProposals = submitted, submittedRequestIds = submittedIds).also {
                    lastLoadedState = it
                }
            })
        }.catch { error ->
            if (error is CancellationException) throw error
            updateState.update { it.copy(isRefreshing = false) }
            emit(lastLoadedState ?: JobsUiState(isLoading = false, loadFailed = true))
        }
    }

    val uiState: StateFlow<JobsUiState> = combine(requests, selectedTab, customerTab, updateState, providerTab) { state, tab, custTab, update, providerSelection ->
        state.copy(
            selectedTab = tab,
            customerTab = custTab,
            providerTab = providerSelection,
            isRefreshing = update.isRefreshing,
            isUpdating = update.isUpdating,
            updateFailed = update.updateFailed,
            images = update.images,
            customers = update.customers,
            customerFeedback = update.customerFeedback,
            report = update.report,
            reschedule = update.reschedule
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JobsUiState())

    fun onEvent(event: JobsUiEvent) {
        when (event) {
            is JobsUiEvent.ProviderTabSelected -> providerTab.value = event.tab
            is JobsUiEvent.CustomerTabSelected -> customerTab.value = event.tab
            is JobsUiEvent.TabSelected -> selectedTab.value = event.tab
            is JobsUiEvent.JobClicked -> (if (role == JobsRole.PROVIDER) uiState.value.visibleProviderJobs else uiState.value.visibleCustomerJobs)
                .firstOrNull { (it.bookingId ?: it.id) == event.jobId }?.let {
                    effectChannel.trySend(it.bookingId?.let { id -> JobsEffect.OpenBooking(id) } ?: JobsEffect.OpenJob(it.id, it.invitationId))
                }
            is JobsUiEvent.LoadImage -> loadImage(event.attachmentId)
            JobsUiEvent.Retry -> retries.update { it + 1 }
            JobsUiEvent.Refresh -> {
                if (updateState.value.isRefreshing || updateState.value.isUpdating) return
                updateState.update { it.copy(isRefreshing = true) }
                retries.update { it + 1 }
            }
            JobsUiEvent.CancelRequest -> {
                val job = uiState.value.jobs.firstOrNull() ?: return
                if (detail != null && role == JobsRole.CUSTOMER && (job.isPendingInvitation || job.canCancelPosting)) {
                    updateRequest { repository.cancelRequest(detail.requestId) }
                }
            }
            is JobsUiEvent.RespondToInvitation -> {
                val job = uiState.value.jobs.firstOrNull() ?: return
                val invitationId = detail?.invitationId ?: return
                if (role == JobsRole.PROVIDER && job.isPendingInvitation) {
                    updateRequest { repository.respondToInvitation(invitationId, event.accept) }
                }
            }
            is JobsUiEvent.StartBooking -> updateRequest {
                repository.startProviderBooking(event.bookingId, event.actionPath).getOrThrow()
            }
            is JobsUiEvent.ReportBookingComplete -> updateRequest {
                repository.reportProviderBookingComplete(event.bookingId, event.actionPath).getOrThrow()
            }
            is JobsUiEvent.CancelBooking -> updateRequest {
                repository.cancelProviderBooking(event.bookingId, event.reason, event.actionPath).getOrThrow()
            }
            JobsUiEvent.OpenCustomerFeedback -> updateState.update {
                if (it.customerFeedback.isSubmitted) it
                else it.copy(customerFeedback = it.customerFeedback.copy(isSheetOpen = true, errorReason = null))
            }
            JobsUiEvent.DismissCustomerFeedback -> updateState.update {
                if (it.customerFeedback.isSubmitting) it
                else it.copy(customerFeedback = it.customerFeedback.copy(isSheetOpen = false, errorReason = null))
            }
            is JobsUiEvent.SelectCustomerRating -> updateState.update {
                it.copy(customerFeedback = it.customerFeedback.copy(rating = event.rating.coerceIn(1, 5), errorReason = null))
            }
            is JobsUiEvent.UpdateCustomerFeedbackComment -> updateState.update {
                it.copy(customerFeedback = it.customerFeedback.copy(comment = event.comment, errorReason = null))
            }
            is JobsUiEvent.SubmitCustomerFeedback -> submitCustomerFeedback(event.bookingId)
            JobsUiEvent.OpenReport -> updateState.update {
                it.copy(report = it.report.copy(isSheetOpen = true, errorReason = null))
            }
            JobsUiEvent.DismissReport -> updateState.update {
                if (it.report.isSubmitting) it
                else it.copy(report = it.report.copy(isSheetOpen = false, errorReason = null))
            }
            is JobsUiEvent.SelectReportCategory -> updateState.update {
                it.copy(report = it.report.copy(selectedCategory = event.category, errorReason = null))
            }
            is JobsUiEvent.UpdateReportDescription -> updateState.update {
                it.copy(report = it.report.copy(description = event.description, errorReason = null))
            }
            is JobsUiEvent.SubmitReport -> submitReport(event.bookingId, event.reportedAccountId)
            JobsUiEvent.DismissReportConfirmation -> updateState.update {
                it.copy(report = it.report.copy(showSubmittedConfirmation = false))
            }
            is JobsUiEvent.OpenReschedule -> updateState.update {
                if (it.isUpdating) it
                else it.copy(
                    reschedule = RescheduleUiState(
                        isSheetOpen = true,
                        selectedDate = event.initialDate.ifBlank { addisDate() },
                        selectedTime = event.initialTime.take(5)
                    )
                )
            }
            JobsUiEvent.DismissReschedule -> updateState.update {
                if (it.reschedule.isSubmitting) it
                else it.copy(reschedule = it.reschedule.copy(isSheetOpen = false, errorReason = null, serverErrorDetail = null))
            }
            is JobsUiEvent.UpdateRescheduleDate -> updateState.update {
                it.copy(reschedule = it.reschedule.copy(selectedDate = event.date, errorReason = null, serverErrorDetail = null))
            }
            is JobsUiEvent.UpdateRescheduleTime -> updateState.update {
                it.copy(reschedule = it.reschedule.copy(selectedTime = event.time, errorReason = null, serverErrorDetail = null))
            }
            is JobsUiEvent.UpdateRescheduleReason -> updateState.update {
                it.copy(reschedule = it.reschedule.copy(reason = event.reason, errorReason = null, serverErrorDetail = null))
            }
            is JobsUiEvent.SubmitReschedule -> submitReschedule(event.bookingId)
            is JobsUiEvent.RespondToReschedule -> updateRequest {
                repository.respondToProviderBookingReschedule(event.bookingId, event.rescheduleId, event.decision).getOrThrow()
            }
        }
    }

    private fun submitReschedule(bookingId: String) {
        val current = updateState.value.reschedule
        if (current.isSubmitting) return
        val scheduledStartIso = buildAddisScheduledStartIso(current.selectedDate, current.selectedTime)
        if (scheduledStartIso == null) {
            updateState.update {
                it.copy(reschedule = it.reschedule.copy(errorReason = RescheduleErrorReason.INVALID_DATE_TIME, serverErrorDetail = null))
            }
            return
        }
        val trimmedReason = current.reason.trim()
        if (trimmedReason.length > MAX_RESCHEDULE_REASON_LENGTH) {
            updateState.update {
                it.copy(reschedule = it.reschedule.copy(errorReason = RescheduleErrorReason.REASON_TOO_LONG, serverErrorDetail = null))
            }
            return
        }
        viewModelScope.launch {
            updateState.update {
                it.copy(reschedule = it.reschedule.copy(isSubmitting = true, errorReason = null, serverErrorDetail = null))
            }
            val result = repository.proposeProviderBookingReschedule(
                bookingId = bookingId,
                scheduledStart = scheduledStartIso,
                reason = trimmedReason.takeIf { it.isNotEmpty() }
            )
            result.fold(
                onSuccess = {
                    updateState.update { it.copy(reschedule = RescheduleUiState()) }
                    retries.update { it + 1 }
                },
                onFailure = { error ->
                    val (reason, detail) = error.toRescheduleError()
                    updateState.update {
                        it.copy(
                            reschedule = it.reschedule.copy(
                                isSubmitting = false,
                                errorReason = reason,
                                serverErrorDetail = detail
                            )
                        )
                    }
                }
            )
        }
    }

    private fun submitReport(bookingId: String, reportedAccountId: String) {
        val current = updateState.value.report
        if (current.isSubmitting) return
        val trimmedDescription = current.description.trim()
        if (trimmedDescription.isEmpty() || trimmedDescription.length > MAX_REPORT_DESCRIPTION_LENGTH) {
            updateState.update { it.copy(report = it.report.copy(errorReason = ReportErrorReason.VALIDATION)) }
            return
        }
        if (reportedAccountId.isBlank()) {
            updateState.update { it.copy(report = it.report.copy(errorReason = ReportErrorReason.GENERIC)) }
            return
        }
        viewModelScope.launch {
            updateState.update { it.copy(report = it.report.copy(isSubmitting = true, errorReason = null)) }
            val result = repository.submitReport(
                reportedAccountId = reportedAccountId,
                category = current.selectedCategory,
                description = trimmedDescription,
                relatedEntityType = ReportEntityType.BOOKING,
                relatedEntityId = bookingId
            )
            if (result.isSuccess) {
                updateState.update {
                    it.copy(report = BookingReportUiState(showSubmittedConfirmation = true))
                }
            } else {
                updateState.update {
                    it.copy(
                        report = it.report.copy(
                            isSubmitting = false,
                            errorReason = ReportErrorReason.GENERIC
                        )
                    )
                }
            }
        }
    }

    private fun submitCustomerFeedback(bookingId: String) {
        val current = updateState.value.customerFeedback
        if (current.isSubmitting || current.isSubmitted || current.rating !in 1..5) return
        viewModelScope.launch {
            updateState.update {
                it.copy(customerFeedback = it.customerFeedback.copy(isSubmitting = true, errorReason = null))
            }
            val result = repository.submitCustomerFeedback(
                bookingId = bookingId,
                rating = current.rating,
                comment = current.comment
            )
            if (result.isSuccess) {
                updateState.update {
                    it.copy(
                        customerFeedback = it.customerFeedback.copy(
                            isSheetOpen = false,
                            isSubmitting = false,
                            isSubmitted = true,
                            errorReason = null
                        )
                    )
                }
                retries.update { it + 1 }
            } else {
                val reason = result.exceptionOrNull()?.toFeedbackErrorReason() ?: FeedbackErrorReason.GENERIC
                updateState.update {
                    it.copy(
                        customerFeedback = it.customerFeedback.copy(
                            isSubmitting = false,
                            isSubmitted = reason == FeedbackErrorReason.ALREADY_SUBMITTED,
                            errorReason = reason
                        )
                    )
                }
            }
        }
    }

    private fun loadCustomers(targets: List<CustomerProfileTarget>) {
        val repository = customersRepository ?: return
        targets.forEach { target ->
            if (target.requestId.isBlank() && target.invitationId.isNullOrBlank()) return@forEach
            val existing = updateState.value.customers[target]
            if (customerJobs[target]?.isActive == true) return@forEach
            if (existing != null && !existing.failed && !existing.photoFailed) return@forEach

            customerJobs[target] = viewModelScope.launch {
                val cachedProfile = existing?.profile
                if (cachedProfile == null) {
                    updateState.update {
                        it.copy(customers = it.customers + (target to CustomerProfileUiState(isLoading = true)))
                    }
                }
                val profile = cachedProfile ?: try {
                    repository.getProfile(target)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    updateState.update {
                        it.copy(customers = it.customers + (target to CustomerProfileUiState(isLoading = false, failed = true)))
                    }
                    return@launch
                }
                if (!profile.hasPhoto) {
                    updateState.update {
                        it.copy(customers = it.customers + (target to CustomerProfileUiState(isLoading = false, profile = profile)))
                    }
                    return@launch
                }
                updateState.update {
                    it.copy(customers = it.customers + (target to CustomerProfileUiState(isLoading = false, profile = profile, photoLoading = true)))
                }
                val photoState = try {
                    CustomerProfileUiState(isLoading = false, profile = profile, photo = repository.getPhoto(target))
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    CustomerProfileUiState(isLoading = false, profile = profile, photoFailed = true)
                }
                updateState.update {
                    it.copy(customers = it.customers + (target to photoState))
                }
            }
        }
    }

    private fun loadImage(id: String) {
        if (uiState.value.jobs.none { job -> job.attachments.any { it.id == id && it.contentType.startsWith("image/") } }) return
        val existing = updateState.value.images[id]
        if (existing != null && !existing.failed) return
        updateState.update { it.copy(images = it.images + (id to RequestImageState())) }
        viewModelScope.launch {
            val image = try {
                RequestImageState(bytes = repository.loadImage(id), loading = false)
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { RequestImageState(loading = false, failed = true) }
            updateState.update { it.copy(images = it.images + (id to image)) }
        }
    }

    private fun updateRequest(action: suspend () -> Unit) {
        if (updateState.value.isUpdating) return
        updateState.update { it.copy(isUpdating = true, updateFailed = false) }
        viewModelScope.launch {
            try {
                action()
                retries.update { it + 1 }
                updateState.update { it.copy(isUpdating = false, updateFailed = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                retries.update { it + 1 }
                updateState.update { it.copy(isUpdating = false, updateFailed = true) }
            }
        }
    }
}

private fun CustomerBooking.toJobRequest(accountId: String): JobRequest = JobRequest(
    id = requestId,
    bookingId = id,
    kind = JobsTab.POSTED,
    customerId = accountId,
    customerName = "",
    providerId = providerId.takeIf { it.isNotBlank() },
    title = title.ifBlank { description.lineSequence().firstOrNull()?.trim().orEmpty() },
    category = category,
    description = description,
    location = generalArea,
    exactLocation = exactLocation.takeIf { it.isNotBlank() },
    locationUrl = locationUrl,
    preferredDate = scheduledDateText,
    timeWindow = scheduledTimeRangeText,
    budgetMin = agreedPrice.toInt().toString(),
    budgetMax = agreedPrice.toInt().toString(),
    instructions = specialInstructions,
    status = status,
    availableActions = availableActions
)
