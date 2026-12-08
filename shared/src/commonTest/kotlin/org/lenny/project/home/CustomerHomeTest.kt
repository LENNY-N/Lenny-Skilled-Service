package org.lenny.project.home

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.lenny.project.auth.core.preferences.CustomerSetupDefaults
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.home.data.repository.CustomerHomeRepositoryImpl
import org.lenny.project.home.domain.model.CustomerHomeHeader
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.home.presentation.customerhome.*
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.setup.TestPreferences
import org.lenny.project.setup.TestSession
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerHomeTest {
    @Test
    fun categoriesUsePublicRouteBackendIdsAndPreferredLanguage() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/categories", request.url.encodedPath)
            assertNull(request.headers[HttpHeaders.Authorization])
            respond("""[
                {"id":"plumbing","name":{"en":"Plumbing","am":"Local plumbing"},"active":true,"subcategories":[],"createdAt":"now"},
                {"id":"inactive","name":{"en":"Hidden","am":"Hidden"},"active":false,"subcategories":[]},
                {"id":"child","parentId":"plumbing","name":{"en":"Child","am":"Child"},"active":true,"subcategories":[]},
                {"id":"painting","name":{"en":"Painting","am":""},"active":true,"subcategories":[]}
            ]""", headers = jsonHeaders)
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val repository = repository(client)
            assertEquals(
                listOf(HomeCategory("plumbing", "Local plumbing", "Plumbing"), HomeCategory("painting", "Painting")),
                repository.getCategories()
            )
            val saved = repository.getSavedHeader()
            assertEquals("am", saved.language)
            assertEquals("Bole", saved.location)
        } finally { client.close() }
    }

    @Test
    fun emptyCategoriesAndHttpFailuresRemainDistinct() = runTest {
        var failed = false
        val client = HttpClient(MockEngine {
            if (failed) respond("{}", HttpStatusCode.ServiceUnavailable, headers = jsonHeaders)
            else respond("[]", headers = jsonHeaders)
        }) { install(ContentNegotiation) { json() } }
        try {
            val repository = repository(client)
            assertTrue(repository.getCategories().isEmpty())
            failed = true
            assertFailsWith<IllegalStateException> { repository.getCategories() }
        } finally { client.close() }
    }

    @Test
    fun profileMapsBackendNameAndLocationWithoutOverridingSavedLanguage() = runTest {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/customers/me/profile", request.url.encodedPath)
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            respond("""{"accountId":"customer","fullName":"Sara Tadesse","serviceAreaId":"yeka","serviceAreaName":"Yeka","preferredLanguage":"en","setupComplete":false,"createdAt":"now","updatedAt":"now"}""", headers = jsonHeaders)
        }) { install(ContentNegotiation) { json() } }
        try {
            val repository = repository(client)
            assertEquals("am", repository.getSavedHeader().language)
            assertEquals("Sara Tadesse", repository.getProfileHeader().fullName)
            assertEquals("Yeka", repository.getProfileHeader().location)
        } finally { client.close() }
    }

    @Test
    fun viewModelRetainsSavedHeaderOnFailureAndRetriesSectionsIndependently() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var modelToClear: CustomerHomeViewModel? = null
        try {
            var profileFailed = true
            var categoriesFailed = true
            var profileCalls = 0
            var categoryCalls = 0
            val repository = object : CustomerHomeRepository {
                override suspend fun getSavedHeader() = CustomerHomeHeader("Saved Name", "am", "Bole")
                override suspend fun getProfileHeader(): CustomerHomeHeader {
                    profileCalls++
                    check(!profileFailed)
                    return CustomerHomeHeader("Sara Tadesse", "en", "Yeka")
                }
                override suspend fun getCategories(): List<HomeCategory> {
                    categoryCalls++
                    check(!categoriesFailed)
                    return listOf(HomeCategory("plumbing", "Local plumbing", "Plumbing"))
                }
            }
            val model = CustomerHomeViewModel(repository)
            modelToClear = model
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
            advanceUntilIdle()
            assertEquals(CustomerHomeHeader("Saved Name", "am", "Bole"), model.uiState.value.header)
            assertTrue(model.uiState.value.profileLoadFailed)
            assertTrue(model.uiState.value.categoriesLoadFailed)
            assertFalse(model.uiState.value.isLoadingProfile)
            assertFalse(model.uiState.value.isLoadingCategories)
            assertTrue(model.uiState.value.hasCompletedInitialLoad)
            assertFalse(model.uiState.value.isInitialLoading)
            categoriesFailed = false
            model.onEvent(CustomerHomeUiEvent.RetryCategories)
            advanceUntilIdle()
            assertEquals(1, profileCalls)
            assertEquals(2, categoryCalls)
            assertFalse(model.uiState.value.categoriesLoadFailed)
            profileFailed = false
            model.onEvent(CustomerHomeUiEvent.RetryProfile)
            advanceUntilIdle()
            assertEquals(CustomerHomeHeader("Sara Tadesse", "am", "Yeka"), model.uiState.value.header)
            assertFalse(model.uiState.value.profileLoadFailed)
            val category = model.uiState.value.categories.single()
            model.onEvent(CustomerHomeUiEvent.CategoryClicked(category))
            advanceUntilIdle()
            assertEquals(CustomerHomeNavigation.OpenCategory("Plumbing", category.id), model.uiState.value.navigation)
            assertEquals(CustomerHomeNavigation.OpenCategory("Plumbing", category.id), model.takeNavigation())
            assertNull(model.uiState.value.navigation)
            assertNull(model.takeNavigation())
        } finally {
            backgroundScope.coroutineContext.cancelChildren()
            modelToClear?.viewModelScope?.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun initialLoadingWaitsForBothRequestsButDoesNotBlockLaterRefreshes() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var profileResponse = CompletableDeferred<CustomerHomeHeader>()
        var categoriesResponse = CompletableDeferred<List<HomeCategory>>()
        val repository = object : CustomerHomeRepository {
            override suspend fun getSavedHeader() = CustomerHomeHeader("Saved Name", "am", "Bole")
            override suspend fun getProfileHeader() = profileResponse.await()
            override suspend fun getCategories() = categoriesResponse.await()
        }
        val model = CustomerHomeViewModel(repository)
        try {
            runCurrent()
            assertTrue(model.uiState.value.isInitialLoading)
            profileResponse.complete(CustomerHomeHeader("Sara Tadesse", "am", "Yeka"))
            runCurrent()
            assertFalse(model.uiState.value.isLoadingProfile)
            assertTrue(model.uiState.value.isInitialLoading)
            val categories = listOf(HomeCategory("plumbing", "Plumbing"))
            categoriesResponse.complete(categories)
            runCurrent()
            assertFalse(model.uiState.value.isInitialLoading)
            assertTrue(model.uiState.value.hasCompletedInitialLoad)
            profileResponse = CompletableDeferred()
            categoriesResponse = CompletableDeferred()
            model.onEvent(CustomerHomeUiEvent.Refresh)
            runCurrent()
            assertTrue(model.uiState.value.isLoadingProfile)
            assertTrue(model.uiState.value.isLoadingCategories)
            assertFalse(model.uiState.value.isInitialLoading)
            assertEquals(categories, model.uiState.value.categories)
            assertEquals("Sara Tadesse", model.uiState.value.header.fullName)
            categoriesResponse.completeExceptionally(IllegalStateException("Unavailable"))
            profileResponse.complete(CustomerHomeHeader("Updated Name", "am", "Yeka"))
            runCurrent()
            assertTrue(model.uiState.value.categoriesLoadFailed)
            assertEquals(categories, model.uiState.value.categories)
            assertFalse(model.uiState.value.isInitialLoading)
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun bookedJobsFilterTerminalStatusesResolveProvidersAndSupportRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var failBookings = true
        val homeRepo = object : CustomerHomeRepository {
            override suspend fun getSavedHeader() = CustomerHomeHeader("Saved Name", "en", "Bole")
            override suspend fun getProfileHeader() = CustomerHomeHeader("Sara", "en", "Bole")
            override suspend fun getCategories() = emptyList<HomeCategory>()
        }
        val jobsRepo = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = kotlinx.coroutines.flow.emptyFlow<List<JobRequest>>()
            override suspend fun getCustomerBookings(status: String?): List<CustomerBooking> {
                check(!failBookings)
                return listOf(
                    CustomerBooking(
                        id = "booking-1",
                        requestId = "req-1",
                        proposalId = "prop-1",
                        providerId = "prov-1",
                        status = "CONFIRMED",
                        agreedPrice = 1200.0,
                        description = "Sink repair",
                        generalArea = "Bole",
                        exactLocation = "House 12",
                        scheduledStart = "2026-12-05T06:00:00Z",
                        scheduledEnd = "2026-12-05T08:00:00Z",
                        title = "Kitchen Sink Repair",
                        category = "Plumbing"
                    ),
                    CustomerBooking(
                        id = "booking-2",
                        requestId = "req-2",
                        proposalId = "prop-2",
                        providerId = "prov-2",
                        status = "COMPLETION_PENDING",
                        agreedPrice = 900.0,
                        description = "Outlet fix",
                        generalArea = "Yeka",
                        exactLocation = "Apt 4",
                        scheduledStart = "2026-12-06T11:00:00Z",
                        scheduledEnd = "2026-12-06T12:00:00Z",
                        title = "Outlet Check",
                        category = "Electrical"
                    ),
                    CustomerBooking(
                        id = "booking-3",
                        requestId = "req-3",
                        proposalId = "prop-3",
                        providerId = "prov-1",
                        status = "COMPLETED",
                        agreedPrice = 800.0,
                        scheduledStart = "2026-11-20T06:00:00Z",
                        title = "Done Job"
                    )
                )
            }
        }
        val providersRepo = object : ProvidersRepository {
            override suspend fun searchProviders(
                categoryId: String?, serviceArea: String?, available: Boolean?,
                minRating: Double?, minExperience: Int?, budgetMax: Double?, sort: String?,
                page: Int, size: Int
            ) = Result.success(emptyList<Provider>())

            override suspend fun getProvider(providerId: String): Result<Provider> = when (providerId) {
                "prov-1" -> Result.success(
                    Provider(
                        id = "prov-1",
                        name = "Abebe Alemayehu",
                        trade = "Plumber",
                        rating = 4.9f,
                        reviewCount = 12,
                        distanceKm = 1.0f,
                        area = "Bole",
                        hourlyRate = 500
                    )
                )
                else -> Result.failure(IllegalStateException("Provider unavailable"))
            }
        }
        val model = CustomerHomeViewModel(homeRepo, jobsRepository = jobsRepo, providersRepository = providersRepo)
        try {
            advanceUntilIdle()
            assertTrue(model.uiState.value.bookedJobsLoadFailed)
            assertFalse(model.uiState.value.isLoadingBookedJobs)
            assertTrue(model.uiState.value.bookedJobs.isEmpty())

            failBookings = false
            model.onEvent(CustomerHomeUiEvent.RetryBookedJobs)
            advanceUntilIdle()

            assertFalse(model.uiState.value.bookedJobsLoadFailed)
            val jobs = model.uiState.value.bookedJobs
            assertEquals(listOf("booking-1", "booking-2"), jobs.map { it.id })
            assertEquals("Abebe Alemayehu", jobs[0].provider)
            assertEquals("Plumber", jobs[0].trade)
            assertEquals("Confirmed", jobs[0].status)
            assertEquals("2026-12-05 · 09:00 – 11:00", jobs[0].schedule)
            assertFalse(jobs[0].inProgress)

            assertEquals("", jobs[1].provider)
            assertEquals("Electrical", jobs[1].trade)
            assertEquals("In Progress", jobs[1].status)
            assertTrue(jobs[1].inProgress)

            model.onEvent(CustomerHomeUiEvent.JobClicked(jobs[0]))
            assertEquals(CustomerHomeNavigation.OpenJob(jobs[0]), model.takeNavigation())
            model.onEvent(CustomerHomeUiEvent.SeeAllJobsClicked)
            assertEquals(CustomerHomeNavigation.OpenAllJobs, model.takeNavigation())

            assertFalse(model.uiState.value.isCategoriesExpanded)
            model.onEvent(CustomerHomeUiEvent.ToggleCategoriesExpanded)
            assertTrue(model.uiState.value.isCategoriesExpanded)
            model.onEvent(CustomerHomeUiEvent.ToggleCategoriesExpanded)
            assertFalse(model.uiState.value.isCategoriesExpanded)
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    private fun repository(client: HttpClient): CustomerHomeRepository {
        val session = TestSession()
        val service = Service(client, session)
        val preferences = object : CustomerSetupPreferences by TestPreferences() {
            override suspend fun getDefaults(accountId: String): CustomerSetupDefaults {
                assertEquals("customer", accountId)
                return CustomerSetupDefaults("am", ServiceArea("bole", "Bole"))
            }
        }
        return CustomerHomeRepositoryImpl(service, CustomerSetupRepositoryImpl(service), preferences, session)
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
}
