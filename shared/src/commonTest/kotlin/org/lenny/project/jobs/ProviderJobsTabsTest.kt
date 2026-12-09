package org.lenny.project.jobs

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.jobs.domain.model.*
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderJobsTabsTest {
    private fun job(id: String, status: String = "OPEN", booking: String? = null, invited: Boolean = false) =
        JobRequest(id = id, bookingId = booking, kind = if (invited) JobsTab.INVITED else JobsTab.POSTED,
            customerId = "customer", customerName = "Sara", title = "Tap repair", category = "Plumbing", status = status,
            invitationStatus = status.takeIf { invited })

    @Test fun separatesActivePendingAndHistoryWithoutDuplicatingBookedRequests() {
        val bookings = listOf(job("booked-request", "CONFIRMED", "booking-1"), job("done", "COMPLETED", "booking-2"))
        val requests = listOf(job("booked-request"), job("available"), job("invited", "PENDING", invited = true),
            job("declined", "DECLINED", invited = true), job("expired", "EXPIRED", invited = true))
        assertEquals(listOf("booked-request"), providerJobsForTab(requests, bookings, ProviderJobsTab.ACTIVE).map { it.id })
        assertEquals(listOf("available", "invited"), providerJobsForTab(requests, bookings, ProviderJobsTab.PENDING).map { it.id })
        assertEquals(listOf("done", "declined", "expired"), providerJobsForTab(requests, bookings, ProviderJobsTab.HISTORY).map { it.id })
    }

    @Test fun closedInvitationsNeverAppearInPendingEvenIfRequestWasOpen() {
        val declined = job("declined", "OPEN", invited = true).copy(invitationStatus = "DECLINED")
        val cancelled = job("cancelled", "CANCELLED", invited = true).copy(invitationStatus = "ACCEPTED")
        assertTrue(providerJobsForTab(listOf(declined, cancelled), emptyList(), ProviderJobsTab.PENDING).isEmpty())
        assertEquals(2, providerJobsForTab(listOf(declined, cancelled), emptyList(), ProviderJobsTab.HISTORY).size)
    }

    @Test fun unsuccessfulApplicationsMoveToHistoryRegardlessOfJobStatus() {
        val requests = listOf(
            job("lost", "BOOKED").copy(myProposalId = "p1", myProposalStatus = "REJECTED"),
            job("withdrawn").copy(myProposalId = "p2", myProposalStatus = "WITHDRAWN"),
            job("expired", "ACCEPTED", invited = true).copy(myProposalId = "p3", myProposalStatus = "EXPIRED"),
            job("pending").copy(myProposalId = "p4", myProposalStatus = "PENDING"),
            job("winner", "BOOKED").copy(myProposalId = "p5", myProposalStatus = "ACCEPTED")
        )
        val bookings = listOf(job("winner", "CONFIRMED", "booking-1"))
        assertEquals(listOf("pending"), providerJobsForTab(requests, bookings, ProviderJobsTab.PENDING).map { it.id })
        assertEquals(listOf("lost", "withdrawn", "expired"), providerJobsForTab(requests, bookings, ProviderJobsTab.HISTORY).map { it.id })
        assertEquals(listOf("winner"), providerJobsForTab(requests, bookings, ProviderJobsTab.ACTIVE).map { it.id })
        requests.take(3).forEach {
            assertFalse(it.acceptsProposals)
            assertFalse(it.isPendingInvitation)
        }
    }

    @Test fun applicationFailureIsRetriableAndHistoryKeepsItsNavigation() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var failApplications = true
        val lost = job("lost", "BOOKED").copy(myProposalId = "proposal-1", myProposalStatus = "REJECTED")
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = flowOf(listOf(job("available")))
            override suspend fun getProviderApplications(knownRequests: List<JobRequest>): List<JobRequest> {
                check(!failApplications)
                return listOf(lost)
            }
        }
        val model = JobsViewModel(repository, JobsRole.PROVIDER, "provider")
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        val effects = mutableListOf<JobsEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
        try {
            runCurrent()
            assertTrue(model.uiState.value.applicationsFailed)
            assertEquals(listOf("available"), model.uiState.value.visibleProviderJobs.map { it.id })
            model.onEvent(JobsUiEvent.ProviderTabSelected(ProviderJobsTab.HISTORY))
            failApplications = false
            model.onEvent(JobsUiEvent.Retry)
            runCurrent()
            assertFalse(model.uiState.value.applicationsFailed)
            assertEquals(listOf("lost"), model.uiState.value.visibleProviderJobs.map { it.id })
            model.onEvent(JobsUiEvent.JobClicked("lost"))
            runCurrent()
            assertEquals(listOf<JobsEffect>(JobsEffect.OpenJob("lost", null)), effects)
        } finally {
            collector.cancel()
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun tabSelectionSurvivesRefreshAndOpensBookingsByBookingId() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var failBookings = false
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = flowOf(listOf(job("available")))
            override suspend fun getProviderBookings(): List<JobRequest> {
                check(!failBookings)
                return listOf(job("booked-request", "CONFIRMED", "booking-1"))
            }
        }
        val model = JobsViewModel(repository, JobsRole.PROVIDER, "provider")
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        val effects = mutableListOf<JobsEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
        try {
            runCurrent()
            assertEquals(listOf("available"), model.uiState.value.visibleProviderJobs.map { it.id })
            model.onEvent(JobsUiEvent.ProviderTabSelected(ProviderJobsTab.ACTIVE))
            runCurrent()
            model.onEvent(JobsUiEvent.JobClicked("booking-1"))
            runCurrent()
            assertEquals(listOf<JobsEffect>(JobsEffect.OpenBooking("booking-1")), effects)
            model.onEvent(JobsUiEvent.Retry)
            runCurrent()
            assertEquals(ProviderJobsTab.ACTIVE, model.uiState.value.providerTab)
            failBookings = true
            model.onEvent(JobsUiEvent.Retry)
            runCurrent()
            assertTrue(model.uiState.value.bookingsFailed)
            assertFalse(model.uiState.value.loadFailed)
            model.onEvent(JobsUiEvent.ProviderTabSelected(ProviderJobsTab.PENDING))
            runCurrent()
            assertEquals(listOf("available"), model.uiState.value.visibleProviderJobs.map { it.id })
        } finally { collector.cancel(); model.viewModelScope.cancel(); runCurrent(); Dispatchers.resetMain() }
    }
}
