package org.lenny.project.jobs

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.customers.domain.CustomerProfile
import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.customers.domain.ProviderCustomersRepository
import org.lenny.project.home.ProviderReview
import org.lenny.project.jobs.domain.model.*
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RequestActionsTest {
    @Test fun loadsTheInvitedProviderIdentityWithoutLosingTheRequest() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val job = JobRequest(id = "request-1", kind = JobsTab.INVITED, customerId = "customer",
            customerName = "Customer", providerId = "provider-1", title = "Tap repair", category = "Plumbing")
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = flowOf(listOf(job))
        }
        var fail = false
        val profiles = object : org.lenny.project.providers.domain.repository.ProvidersRepository {
            override suspend fun searchProviders(categoryId: String?, serviceArea: String?, available: Boolean?,
                minRating: Double?, minExperience: Int?, budgetMax: Double?, sort: String?, page: Int, size: Int) = Result.success(emptyList<org.lenny.project.home.Provider>())
            override suspend fun getProvider(providerId: String): Result<org.lenny.project.home.Provider> =
                if (fail) Result.failure(IllegalStateException("Unavailable")) else Result.success(
                    org.lenny.project.home.Provider(id = providerId, name = "Dawit Tesfaye", trade = "Plumbing",
                        rating = 4.5f, reviewCount = 1, distanceKm = Float.NaN, area = "Bole", hourlyRate = 500,
                        profilePhotoUrl = "https://example.com/photo.jpg"))
        }
        val model = JobsViewModel(repository, JobsRole.CUSTOMER, "customer", providersRepository = profiles)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        try {
            runCurrent()
            assertEquals("Dawit Tesfaye", model.uiState.value.providers["provider-1"]?.name)
            fail = true
            model.onEvent(JobsUiEvent.Retry)
            runCurrent()
            assertEquals(listOf(job), model.uiState.value.jobs)
            assertFalse(model.uiState.value.loadFailed)
            assertTrue("provider-1" in model.uiState.value.providerFailures)
        } finally { collector.cancel(); model.viewModelScope.cancel(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun loadsCustomerProfilesAndPhotosForProviderJobCards() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val invited = JobRequest(id = "req-1", kind = JobsTab.INVITED, customerId = "c1",
            customerName = "", title = "Tap repair", category = "Plumbing", invitationId = "inv-1",
            status = "PENDING", invitationStatus = "PENDING")
        val posted = JobRequest(id = "req-2", kind = JobsTab.POSTED, customerId = "c2",
            customerName = "", title = "Sink repair", category = "Plumbing", status = "OPEN")
        val booking = JobRequest(id = "req-3", bookingId = "book-1", kind = JobsTab.POSTED, customerId = "c3",
            customerName = "Hanna", title = "Pipe install", category = "Plumbing", status = "CONFIRMED")
        val repository = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = flowOf(listOf(invited, posted))
            override suspend fun getProviderBookings() = listOf(booking)
        }
        val customers = object : ProviderCustomersRepository {
            override suspend fun getProfile(target: CustomerProfileTarget) = when (target) {
                CustomerProfileTarget("req-1", "inv-1") -> CustomerProfile("c1", "Sara Mekonnen", "Bole", hasPhoto = true)
                CustomerProfileTarget("req-2", null) -> CustomerProfile("c2", "Dawit Abebe", "Kirkos", hasPhoto = true)
                CustomerProfileTarget("req-3", null) -> CustomerProfile("c3", "Hanna", "Yeka", hasPhoto = false)
                else -> error("Unexpected target $target")
            }

            override suspend fun getPhoto(target: CustomerProfileTarget): ByteArray = when (target) {
                CustomerProfileTarget("req-1", "inv-1") -> byteArrayOf(1, 2, 3)
                CustomerProfileTarget("req-2", null) -> error("Photo unavailable")
                else -> error("Unexpected photo target $target")
            }

            override suspend fun getReviews(customerId: String, page: Int, size: Int): Result<List<ProviderReview>> =
                Result.success(emptyList())
        }
        val model = JobsViewModel(repository, JobsRole.PROVIDER, "provider-1", customersRepository = customers)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        try {
            runCurrent()
            val invitedState = assertNotNull(model.uiState.value.customers[CustomerProfileTarget("req-1", "inv-1")])
            assertEquals("Sara Mekonnen", invitedState.profile?.fullName)
            assertContentEquals(byteArrayOf(1, 2, 3), invitedState.photo)
            assertFalse(invitedState.photoFailed)

            val postedState = assertNotNull(model.uiState.value.customers[CustomerProfileTarget("req-2", null)])
            assertEquals("Dawit Abebe", postedState.profile?.fullName)
            assertNull(postedState.photo)
            assertTrue(postedState.photoFailed)

            val bookingState = assertNotNull(model.uiState.value.customers[CustomerProfileTarget("req-3", null)])
            assertEquals("Hanna", bookingState.profile?.fullName)
            assertNull(bookingState.photo)
            assertFalse(bookingState.photoFailed)
        } finally { collector.cancel(); model.viewModelScope.cancel(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun cancelsOnlyEligibleCustomerPostingsAndPreventsDuplicateRequests() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for (role in JobsRole.entries) for (status in listOf("DRAFT", "AWAITING_POSTING_FEE", "OPEN", "BOOKED", "CANCELLED")) {
                var job = JobRequest(id = "request-1", kind = JobsTab.POSTED, customerId = "customer",
                    customerName = "Customer", title = "Tap repair", category = "Plumbing", status = status)
                var cancellations = 0
                val repository = object : JobsRepository {
                    override fun observeJobs(role: JobsRole, accountId: String) = flowOf(listOf(job))
                    override suspend fun getRequest(requestId: String, role: JobsRole, invitationId: String?) = job
                    override suspend fun cancelRequest(requestId: String) { cancellations++; job = job.copy(status = "CANCELLED") }
                }
                val model = JobsViewModel(repository, role, "customer", JobsDetailTarget("request-1", null))
                val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
                try {
                    runCurrent()
                    model.onEvent(JobsUiEvent.CancelRequest)
                    model.onEvent(JobsUiEvent.CancelRequest)
                    runCurrent()
                    val eligible = role == JobsRole.CUSTOMER && status in setOf("DRAFT", "AWAITING_POSTING_FEE", "OPEN")
                    assertEquals(if (eligible) 1 else 0, cancellations, "$role $status")
                    if (eligible) assertEquals("CANCELLED", model.uiState.value.jobs.single().status)
                } finally { collector.cancel(); model.viewModelScope.cancel(); runCurrent() }
            }
        } finally { Dispatchers.resetMain() }
    }
}
