package org.lenny.project.proposals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.MissingFieldException
import org.lenny.project.home.Proposal
import org.lenny.project.jobs.domain.model.BookingWindow
import org.lenny.project.jobs.domain.model.JobProposal
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.MAX_WEEKLY_OCCURRENCES
import org.lenny.project.jobs.domain.model.MIN_WEEKLY_OCCURRENCES
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.jobs.domain.model.ProposalInput
import org.lenny.project.jobs.domain.model.bookingWindow
import org.lenny.project.jobs.domain.model.acceptsProposals
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.addisDate
import org.lenny.project.jobs.presentation.validServiceDate
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.setup.domain.model.normalizeProviderTime
import kotlin.math.roundToLong

internal data class JobProposalsUiState(
    val job: JobRequest? = null,
    val proposals: List<Proposal> = emptyList(),
    val submittedProposal: JobProposal? = null,
    val submittedWithoutLocalDetails: Boolean = false,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val loadFailed: Boolean = false,
    val error: ProposalError? = null,
    val errorDetail: String? = null,
    val isWeeklyEligible: Boolean = false,
    val weeklyOccurrences: Int = 1,
    val price: String = "",
    val timeline: String = "",
    val message: String = "",
    val date: String = "",
    val start: String = "",
    val end: String = ""
)

internal enum class ProposalError {
    INVALID_PROPOSAL,
    INVALID_WINDOW,
    CONFLICT,
    PROVIDER_NOT_ELIGIBLE,
    SUBMISSION_FAILED
}

internal sealed interface JobProposalsUiEvent {
    data class Load(val requestId: String, val role: JobsRole, val invitationId: String? = null) : JobProposalsUiEvent
    data object Refresh : JobProposalsUiEvent
    data class WeeklyOccurrencesChanged(val count: Int) : JobProposalsUiEvent
    data class PriceChanged(val value: String) : JobProposalsUiEvent
    data class TimelineChanged(val value: String) : JobProposalsUiEvent
    data class MessageChanged(val value: String) : JobProposalsUiEvent
    data class DateChanged(val value: String) : JobProposalsUiEvent
    data class StartChanged(val value: String) : JobProposalsUiEvent
    data class EndChanged(val value: String) : JobProposalsUiEvent
    data object Submit : JobProposalsUiEvent
    data object Withdraw : JobProposalsUiEvent
    data class Book(val proposalId: String) : JobProposalsUiEvent
    data object DismissEligibilityDialog : JobProposalsUiEvent
}

internal sealed interface JobProposalsEffect {
    data object Submitted : JobProposalsEffect
    data object Withdrawn : JobProposalsEffect
    data class Booked(val proposal: Proposal, val window: BookingWindow) : JobProposalsEffect
}

internal class JobProposalsViewModel(
    private val repository: JobsRepository,
    private val providers: ProvidersRepository
) : ViewModel() {
    private val state = MutableStateFlow(JobProposalsUiState())
    val uiState = state.asStateFlow()
    private val effectsChannel = Channel<JobProposalsEffect>(Channel.BUFFERED)
    val effects = effectsChannel.receiveAsFlow()
    private var target: JobProposalsUiEvent.Load? = null
    private var completed = false
    private var loadJob: Job? = null

    fun onEvent(event: JobProposalsUiEvent) {
        when (event) {
            is JobProposalsUiEvent.Load -> if (target != event) {
                target = event
                completed = false
                load(event)
            }
            JobProposalsUiEvent.Refresh -> target?.let(::load)
            is JobProposalsUiEvent.WeeklyOccurrencesChanged -> state.update {
                it.copy(
                    weeklyOccurrences = event.count.coerceIn(MIN_WEEKLY_OCCURRENCES, MAX_WEEKLY_OCCURRENCES),
                    error = null,
                    errorDetail = null
                )
            }
            is JobProposalsUiEvent.PriceChanged -> state.update { it.copy(price = event.value) }
            is JobProposalsUiEvent.TimelineChanged -> state.update { it.copy(timeline = event.value) }
            is JobProposalsUiEvent.MessageChanged -> state.update { it.copy(message = event.value) }
            is JobProposalsUiEvent.DateChanged -> state.update { it.copy(date = event.value, error = null) }
            is JobProposalsUiEvent.StartChanged -> state.update { it.copy(start = event.value, error = null) }
            is JobProposalsUiEvent.EndChanged -> state.update { it.copy(end = event.value, error = null) }
            JobProposalsUiEvent.Submit -> submit()
            JobProposalsUiEvent.Withdraw -> withdraw()
            is JobProposalsUiEvent.Book -> book(event.proposalId)
            JobProposalsUiEvent.DismissEligibilityDialog -> state.update {
                if (it.error == ProposalError.PROVIDER_NOT_ELIGIBLE) it.copy(error = null) else it
            }
        }
    }

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    private fun load(target: JobProposalsUiEvent.Load) {
        state.update { it.copy(isLoading = true, loadFailed = false) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            var phase = "request"
            try {
                val job = repository.getRequest(target.requestId, target.role, target.invitationId)
                val submittedProposal = if (target.role == JobsRole.PROVIDER) {
                    repository.getSubmittedProposal(target.requestId)
                } else null
                val hasSubmittedConflict = target.role == JobsRole.PROVIDER &&
                    submittedProposal == null &&
                    target.requestId in repository.getSubmittedConflictRequestIds()
                val proposals = if (job != null && target.role == JobsRole.CUSTOMER) {
                    val providerDetails = mutableMapOf<String, org.lenny.project.home.Provider>()
                    val targetRequests = mutableListOf(job)
                    if (job.kind == JobsTab.INVITED) {
                        val siblings = try {
                            val inactiveStatuses = setOf("CANCELLED", "CANCELED", "DECLINED", "WITHDRAWN", "EXPIRED")
                            repository.getCustomerRequests().filter {
                                it.id != job.id &&
                                    it.kind == JobsTab.INVITED &&
                                    it.categoryId == job.categoryId &&
                                    it.preferredDate == job.preferredDate &&
                                    it.title.trim() == job.title.trim() &&
                                    it.description.trim() == job.description.trim() &&
                                    it.location.trim() == job.location.trim() &&
                                    it.budgetMin == job.budgetMin &&
                                    it.budgetMax == job.budgetMax &&
                                    it.status.uppercase() !in inactiveStatuses &&
                                    it.invitationStatus?.uppercase() !in inactiveStatuses
                            }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            emptyList()
                        }
                        targetRequests += siblings
                    }
                    phase = "proposals"
                    targetRequests.flatMap { req ->
                        val reqProposals = if (req.id == job.id) {
                            repository.getProposals(req.id)
                        } else {
                            try {
                                repository.getProposals(req.id)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                        reqProposals.map { proposal ->
                            phase = "provider"
                            val provider = providerDetails[proposal.providerId] ?: providers.getProvider(proposal.providerId)
                                .getOrThrow().also { providerDetails[proposal.providerId] = it }
                            val ownerRequestId = proposal.requestId.ifBlank { req.id }
                            Proposal(
                                id = proposal.id,
                                provider = provider,
                                jobTitle = req.title,
                                expectedTimeline = proposal.expectedTimeline,
                                providerMessage = proposal.providerMessage,
                                additionalConditions = proposal.conditions.orEmpty(),
                                jobLocation = req.location,
                                jobCategory = req.category,
                                scopeDescription = req.description,
                                budget = listOf(req.budgetMin, req.budgetMax).filter { it.isNotBlank() }.joinToString(" - "),
                                receivedAt = proposal.createdAt,
                                postedTimeAgo = "",
                                priceText = proposal.proposedPrice.roundToLong().toString(),
                                canAccept = proposal.status in setOf("PENDING", "SUBMITTED") &&
                                    req.acceptsProposals,
                                isOpenForProposals = req.status == "OPEN",
                                requestId = ownerRequestId,
                                weeklyOccurrences = proposal.weeklyOccurrences.coerceAtLeast(1)
                            )
                        }
                    }.distinctBy { it.id }
                } else emptyList()
                val isWeeklyEligible = if (job != null) {
                    repository.isWeeklyBookingCategory(job.categoryId, job.category)
                } else false
                val preferredTimes = job?.timeWindow?.let(::parsePreferredTimeWindow)
                state.update {
                    it.copy(
                        job = job,
                        proposals = proposals,
                        submittedProposal = submittedProposal,
                        submittedWithoutLocalDetails = hasSubmittedConflict,
                        isLoading = false,
                        isWeeklyEligible = isWeeklyEligible,
                        weeklyOccurrences = if (isWeeklyEligible) it.weeklyOccurrences.coerceIn(MIN_WEEKLY_OCCURRENCES, MAX_WEEKLY_OCCURRENCES) else 1,
                        date = it.date.ifBlank { job?.preferredDate.orEmpty() },
                        start = it.start.ifBlank { preferredTimes?.first.orEmpty() },
                        end = it.end.ifBlank { preferredTimes?.second.orEmpty() }
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val missingFields = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<MissingFieldException>().firstOrNull()?.missingFields
                    ?.filter { it.matches(Regex("[A-Za-z][A-Za-z0-9_]*")) }.orEmpty()
                println("LennyProposals: phase=$phase exception=${error::class.simpleName} status=${(error as? MarketplaceApiException)?.status} missingFields=$missingFields")
                state.update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    private fun submit() {
        val current = state.value
        val request = target?.takeIf { it.role == JobsRole.PROVIDER } ?: return
        val job = current.job ?: return
        if (!job.acceptsProposals || current.submittedProposal != null || current.submittedWithoutLocalDetails) return
        val price = current.price.trim().toDoubleOrNull()
        val occurrences = current.weeklyOccurrences
        if (price == null || !price.isFinite() || price <= 0 || current.timeline.isBlank() || current.message.isBlank() ||
            (current.isWeeklyEligible && occurrences !in MIN_WEEKLY_OCCURRENCES..MAX_WEEKLY_OCCURRENCES)
        ) {
            state.update { it.copy(error = ProposalError.INVALID_PROPOSAL, errorDetail = null) }
            return
        }
        mutate(onConflict = {
            repository.markProposalSubmittedConflict(request.requestId)
            state.update { it.copy(submittedWithoutLocalDetails = true) }
        }) {
            val created = repository.submitProposal(
                request.requestId,
                ProposalInput(
                    proposedPrice = price,
                    expectedTimeline = current.timeline.trim(),
                    providerMessage = current.message.trim(),
                    weeklyOccurrences = if (current.isWeeklyEligible) occurrences else null
                )
            )
            state.update { it.copy(submittedProposal = created, submittedWithoutLocalDetails = false) }
            JobProposalsEffect.Submitted
        }
    }

    private fun withdraw() {
        val current = state.value
        val request = target?.takeIf { it.role == JobsRole.PROVIDER } ?: return
        val proposal = current.submittedProposal ?: return
        if (current.job?.acceptsProposals != true || proposal.status !in setOf("PENDING", "SUBMITTED")) return
        mutate {
            repository.withdrawProposal(proposal.id, request.requestId)
            state.update { it.copy(submittedProposal = null, submittedWithoutLocalDetails = false) }
            JobProposalsEffect.Withdrawn
        }
    }

    private fun book(id: String) {
        val current = state.value
        val proposal = current.proposals.firstOrNull { it.id == id && it.canAccept } ?: return
        /*
        val window = bookingWindow(current.date, current.start.trim(), current.end.trim(), proposal.provider.bookingHours)
        if (window == null) {
            state.update { it.copy(error = ProposalError.INVALID_WINDOW) }
            return
        }
        */
        val window = buildDefaultBookingWindow(current.job, current.date, current.start, current.end)
        mutate {
            val confirmedWindow = repository.acceptProposal(proposal.id, window)
            JobProposalsEffect.Booked(proposal, confirmedWindow)
        }
    }

    private fun buildDefaultBookingWindow(
        job: JobRequest?,
        fallbackDate: String,
        fallbackStart: String,
        fallbackEnd: String
    ): BookingWindow {
        val date = listOfNotNull(job?.preferredDate, fallbackDate)
            .map(String::trim)
            .firstOrNull { validServiceDate(it) }
            ?: addisDate()
        val preferredTimes = job?.timeWindow?.let(::parsePreferredTimeWindow)
        val singleStart = job?.timeWindow?.let { normalizeProviderTime(it)?.take(5) }
        val start = preferredTimes?.first
            ?: singleStart
            ?: fallbackStart.trim().takeIf { normalizeProviderTime(it) != null }?.let { normalizeProviderTime(it)?.take(5) }
            ?: "09:00"
        val end = preferredTimes?.second
            ?: fallbackEnd.trim().takeIf { normalizeProviderTime(it) != null }?.let { normalizeProviderTime(it)?.take(5) }
        return BookingWindow(
            scheduledStart = "${date}T${start.take(5)}:00+03:00",
            scheduledEnd = end?.let { "${date}T${it.take(5)}:00+03:00" }
        )
    }

    private fun mutate(
        onConflict: (suspend () -> Unit)? = null,
        action: suspend () -> JobProposalsEffect
    ) {
        if (state.value.isSubmitting || completed) return
        state.update { it.copy(isSubmitting = true, error = null, errorDetail = null) }
        viewModelScope.launch {
            try {
                val effect = action()
                completed = true
                effectsChannel.send(effect)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val apiError = error as? MarketplaceApiException
                val reason = when {
                    apiError?.status in setOf(403, 409) &&
                        apiError?.code == "PROVIDER_NOT_MARKETPLACE_ELIGIBLE" -> ProposalError.PROVIDER_NOT_ELIGIBLE
                    apiError?.status == 409 -> ProposalError.CONFLICT
                    else -> ProposalError.SUBMISSION_FAILED
                }
                if (reason == ProposalError.CONFLICT) {
                    onConflict?.invoke()
                }
                state.update {
                    it.copy(
                        error = reason,
                        errorDetail = apiError?.detail?.trim()?.takeIf(String::isNotEmpty)
                    )
                }
                if (reason == ProposalError.CONFLICT) target?.let(::load)
            } finally {
                state.update { it.copy(isSubmitting = false) }
            }
        }
    }

    private fun parsePreferredTimeWindow(timeWindow: String): Pair<String, String>? {
        val parts = timeWindow.split(" - ").mapNotNull { normalizeProviderTime(it)?.take(5) }
        return if (parts.size == 2 && parts[0] < parts[1]) parts[0] to parts[1] else null
    }
}
