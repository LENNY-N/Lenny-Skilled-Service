package org.lenny.project.jobs

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.lenny.project.home.JobStatus
import org.lenny.project.home.Provider
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.CustomerBookingDetailsViewModel
import org.lenny.project.providers.domain.repository.ProvidersRepository
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerBookingDetailsViewModelTest {
    @Test fun loadsMapsAndRetriesCustomerBookingDetails() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var shouldFail = true
        var bookingToReturn: CustomerBooking? = CustomerBooking(
            id = "booking-1",
            requestId = "req-1",
            proposalId = "prop-1",
            providerId = "prov-1",
            status = "IN_PROGRESS",
            agreedPrice = 1500.0,
            description = "Leaking pipe under sink",
            generalArea = "Bole",
            exactLocation = "Bole Atlas, House 42",
            scheduledStart = "2026-12-05T06:00:00Z",
            scheduledEnd = "2026-12-05T08:00:00Z",
            title = "Sink Repair",
            category = "Plumbing",
            conditions = "Parts excluded",
            expectedTimeline = "2-3 hours",
            specialInstructions = "Ring doorbell"
        )
        val jobsRepo = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = emptyFlow<List<JobRequest>>()
            override suspend fun getCustomerBooking(bookingId: String): CustomerBooking? {
                check(!shouldFail)
                return bookingToReturn
            }
        }
        val providersRepo = object : ProvidersRepository {
            override suspend fun searchProviders(
                categoryId: String?, serviceArea: String?, available: Boolean?,
                minRating: Double?, minExperience: Int?, page: Int, size: Int
            ) = Result.success(emptyList<Provider>())

            override suspend fun getProvider(providerId: String): Result<Provider> = Result.success(
                Provider(
                    id = "prov-1",
                    name = "Dawit Tadesse",
                    trade = "Plumber",
                    rating = 4.8f,
                    reviewCount = 20,
                    distanceKm = 2.1f,
                    area = "Bole",
                    hourlyRate = 500
                )
            )
        }
        val model = CustomerBookingDetailsViewModel(jobsRepo, providersRepo)
        try {
            model.load("booking-1")
            advanceUntilIdle()
            assertFalse(model.uiState.value.isLoading)
            assertTrue(model.uiState.value.loadFailed)
            assertNull(model.uiState.value.booking)

            shouldFail = false
            model.refresh()
            advanceUntilIdle()

            assertFalse(model.uiState.value.isLoading)
            assertFalse(model.uiState.value.loadFailed)
            val data = assertNotNull(model.uiState.value.booking)
            assertEquals("Sink Repair", data.activeJob.title)
            assertEquals(JobStatus.IN_PROGRESS, data.activeJob.status)
            assertEquals("Dawit Tadesse", data.activeJob.provider.name)
            assertEquals("2026-12-05", data.activeJob.scheduledDate)
            assertEquals("09:00 – 11:00", data.activeJob.scheduledTime)
            assertEquals("Bole Atlas, House 42", data.activeJob.address)
            assertEquals("Bole", data.generalArea)
            assertEquals(1500, data.activeJob.agreedRate)
            assertEquals(2, data.activeJob.estimatedHours)
            assertEquals("Parts excluded", data.conditions)
            assertEquals("2-3 hours", data.durationLabel)
            assertEquals("Ring doorbell", data.activeJob.notes)

            bookingToReturn = null
            model.load("missing")
            advanceUntilIdle()
            assertFalse(model.uiState.value.isLoading)
            assertFalse(model.uiState.value.loadFailed)
            assertNull(model.uiState.value.booking)
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }
}
