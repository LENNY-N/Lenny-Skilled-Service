package org.lenny.project.jobs

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.jobs.data.repository.SessionJobsRepository
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class JobsViewModelTest {
    @Test fun eligibilityNoticeKeepsInvitationsAndBookingsAndClearsAfterApproval() = runTest {
        val invitation = request(JobsTab.INVITED, provider = "provider").copy(id = "invite-request")
        val booking = request(JobsTab.POSTED, provider = "provider")
            .copy(id = "booked-request", bookingId = "booking-1", status = "CONFIRMED")
        var approved = false
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = flow { emit(listOf(invitation)) }
            override fun observeJobsFeed(role: JobsRole, accountId: String) = flow {
                emit(org.lenny.project.jobs.domain.model.JobsFeed(listOf(invitation),
                    if (approved) null else org.lenny.project.jobs.domain.model.JobsVerificationRequirement.UNDER_REVIEW))
            }
            override suspend fun getProviderBookings() = listOf(booking)
        }
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val model = JobsViewModel(repository, JobsRole.PROVIDER, "provider")
        val collection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        try {
            advanceUntilIdle()
            assertFalse(model.uiState.value.loadFailed)
            assertEquals(listOf(invitation), model.uiState.value.jobs)
            assertEquals(listOf(booking), model.uiState.value.bookings)
            assertEquals(org.lenny.project.jobs.domain.model.JobsVerificationRequirement.UNDER_REVIEW,
                model.uiState.value.verificationRequirement)
            approved = true
            model.onEvent(JobsUiEvent.Retry)
            advanceUntilIdle()
            assertNull(model.uiState.value.verificationRequirement)
        } finally {
            collection.cancel()
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun tabSelectionFiltersRequestsAndSurvivesLiveUpdates() = runTest {
        val repository = SessionJobsRepository()
        val invitation = repository.add(request(JobsTab.INVITED, provider = "provider"))
        withModel(repository) { model ->
            assertFalse(model.uiState.value.isLoading)
            assertEquals(listOf(invitation), model.uiState.value.visibleJobs.map { it.id })
            model.onEvent(JobsUiEvent.TabSelected(JobsTab.POSTED))
            runCurrent()
            assertTrue(model.uiState.value.visibleJobs.isEmpty())
            val posted = repository.add(request(JobsTab.POSTED))
            runCurrent()
            assertEquals(JobsTab.POSTED, model.uiState.value.selectedTab)
            assertEquals(listOf(posted), model.uiState.value.visibleJobs.map { it.id })
            assertEquals(2, model.uiState.value.jobs.size)
        }
    }

    @Test fun retriesAfterFailureAndKeepsTheSelectedTab() = runTest {
        val repository = FailingJobsRepository()
        withModel(repository) { model ->
            assertTrue(model.uiState.value.loadFailed)
            assertFalse(model.uiState.value.isLoading)
            model.onEvent(JobsUiEvent.TabSelected(JobsTab.POSTED))
            repository.fail = false
            model.onEvent(JobsUiEvent.Retry)
            runCurrent()
            assertFalse(model.uiState.value.loadFailed)
            assertEquals(JobsTab.POSTED, model.uiState.value.selectedTab)
            assertEquals("posted", model.uiState.value.visibleJobs.single().id)
            assertEquals(2, repository.attempts)
        }
    }

    @Test fun navigationOnlyOpensRequestsVisibleToTheCurrentRoleAndTab() = runTest {
        val repository = SessionJobsRepository()
        val invitation = repository.add(request(JobsTab.INVITED, provider = "provider"))
        val posted = repository.add(request(JobsTab.POSTED))
        withModel(repository) { model ->
            val effects = mutableListOf<JobsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
            model.onEvent(JobsUiEvent.JobClicked("unknown"))
            model.onEvent(JobsUiEvent.JobClicked(posted))
            model.onEvent(JobsUiEvent.JobClicked(invitation))
            runCurrent()
            assertEquals(listOf<JobsEffect>(JobsEffect.OpenJob(invitation)), effects)
            model.onEvent(JobsUiEvent.TabSelected(JobsTab.POSTED))
            runCurrent()
            assertEquals(1, effects.size)
        }
    }

    @Test fun providerCannotReReviewCustomerAfterFeedbackIsSubmittedAcrossReloads() = runTest {
        val reviewedBookings = mutableSetOf<String>()
        var submitCalls = 0
        val bookingJob = request(JobsTab.POSTED, customer = "cust-1", provider = "prov-1")
            .copy(id = "req-1", bookingId = "booking-1", status = "COMPLETED")
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = flow { emit(listOf(bookingJob)) }
            override suspend fun getProviderBooking(bookingId: String): JobRequest? =
                bookingJob.takeIf { bookingId == "booking-1" }
            override suspend fun hasSubmittedCustomerFeedback(bookingId: String): Boolean =
                bookingId in reviewedBookings
            override suspend fun submitCustomerFeedback(bookingId: String, rating: Int, comment: String?): Result<Unit> {
                submitCalls++
                reviewedBookings += bookingId
                return Result.success(Unit)
            }
        }
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val firstModel = JobsViewModel(repository, JobsRole.PROVIDER, "prov-1", JobsDetailTarget("req-1", null, "booking-1"))
        val firstCollection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { firstModel.uiState.collect {} }
        var reloadedModel: JobsViewModel? = null
        var reloadedCollection: kotlinx.coroutines.Job? = null
        try {
            advanceUntilIdle()
            assertFalse(firstModel.uiState.value.customerFeedback.isSubmitted)

            firstModel.onEvent(JobsUiEvent.OpenCustomerFeedback)
            assertTrue(firstModel.uiState.value.customerFeedback.isSheetOpen)
            firstModel.onEvent(JobsUiEvent.SelectCustomerRating(4))
            firstModel.onEvent(JobsUiEvent.SubmitCustomerFeedback("booking-1"))
            advanceUntilIdle()

            assertTrue(firstModel.uiState.value.customerFeedback.isSubmitted)
            assertFalse(firstModel.uiState.value.customerFeedback.isSheetOpen)
            assertEquals(1, submitCalls)

            firstModel.onEvent(JobsUiEvent.OpenCustomerFeedback)
            firstModel.onEvent(JobsUiEvent.SubmitCustomerFeedback("booking-1"))
            advanceUntilIdle()
            assertFalse(firstModel.uiState.value.customerFeedback.isSheetOpen)
            assertEquals(1, submitCalls)

            reloadedModel = JobsViewModel(repository, JobsRole.PROVIDER, "prov-1", JobsDetailTarget("req-1", null, "booking-1"))
            reloadedCollection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { reloadedModel.uiState.collect {} }
            advanceUntilIdle()

            assertTrue(reloadedModel.uiState.value.customerFeedback.isSubmitted)
            reloadedModel.onEvent(JobsUiEvent.OpenCustomerFeedback)
            assertFalse(reloadedModel.uiState.value.customerFeedback.isSheetOpen)
        } finally {
            firstCollection.cancel()
            reloadedCollection?.cancel()
            firstModel.viewModelScope.cancel()
            reloadedModel?.viewModelScope?.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun TestScope.withModel(repository: JobsRepository, block: suspend (JobsViewModel) -> Unit) {
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    val model = JobsViewModel(repository, JobsRole.CUSTOMER, "customer")
    val collection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
    try {
        runCurrent()
        block(model)
    } finally {
        collection.cancel()
        model.viewModelScope.cancel()
        runCurrent()
        Dispatchers.resetMain()
    }
}

private class FailingJobsRepository : JobsRepository {
    var fail = true
    var attempts = 0
    override fun observeJobs(role: JobsRole, accountId: String): Flow<List<JobRequest>> = flow {
        attempts++
        check(!fail)
        emit(listOf(request(JobsTab.POSTED).copy(id = "posted")))
    }
    override fun add(request: JobRequest): String = error("Not used")
}
