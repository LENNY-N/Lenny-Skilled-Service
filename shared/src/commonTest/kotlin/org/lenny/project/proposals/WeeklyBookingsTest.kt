package org.lenny.project.proposals

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.User
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.home.Provider
import org.lenny.project.jobs.data.repository.JobsRepositoryImpl
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.proposals.presentation.JobProposalsEffect
import org.lenny.project.proposals.presentation.JobProposalsUiEvent
import org.lenny.project.proposals.presentation.JobProposalsViewModel
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.setup.TestSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WeeklyBookingsTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private val categoriesJson = """[
        {
            "id": "cat-cleaning",
            "name": {"en": "House Cleaning", "am": "የቤት ጽዳት"},
            "active": true,
            "parentId": null,
            "subcategories": [
                {
                    "id": "sub-deep-cleaning",
                    "name": {"en": "Deep Cleaning", "am": "ጥልቅ ጽዳት"},
                    "active": true,
                    "parentId": "cat-cleaning",
                    "subcategories": []
                }
            ]
        },
        {
            "id": "cat-tutoring",
            "name": {"en": "Tutoring", "am": "ትምህርት"},
            "active": true,
            "parentId": null,
            "subcategories": []
        },
        {
            "id": "sub-math-tutoring",
            "name": {"en": "Math Tutoring", "am": "ሂሳብ"},
            "active": true,
            "parentId": "cat-tutoring",
            "subcategories": []
        },
        {
            "id": "cat-plumbing",
            "name": {"en": "Plumbing", "am": "ቧንቧ"},
            "active": true,
            "parentId": null,
            "subcategories": []
        }
    ]"""

    @Test
    fun weeklyEligibilityIncludesHouseCleaningTutoringAndSubcategories() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val session = TestSession(User("prov-1", "p@example.com", AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER)))
        val client = HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = testDispatcher
            addHandler { request ->
                when (request.url.encodedPath) {
                    "/api/v1/categories" -> respond(categoriesJson, headers = jsonHeaders)
                    else -> respond("", status = HttpStatusCode.NotFound)
                }
            }
        })) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val repo = JobsRepositoryImpl(Service(client, session), EmptyCategories, session)
            assertTrue(repo.isWeeklyBookingCategory("cat-cleaning"))
            assertTrue(repo.isWeeklyBookingCategory("sub-deep-cleaning"))
            assertTrue(repo.isWeeklyBookingCategory("cat-tutoring"))
            assertTrue(repo.isWeeklyBookingCategory("sub-math-tutoring"))
            assertFalse(repo.isWeeklyBookingCategory("cat-plumbing"))
        } finally {
            client.close()
        }
    }

    @Test
    fun providerSubmitsWeeklyOccurrencesAndSeriesPrice() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        val session = TestSession(User("prov-1", "p@example.com", AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER)))
        var capturedBody: kotlinx.serialization.json.JsonObject? = null
        val client = HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = testDispatcher
            addHandler { request ->
                when (request.url.encodedPath) {
                    "/api/v1/categories" -> respond(categoriesJson, headers = jsonHeaders)
                    "/api/v1/providers/me/jobs/req-clean" -> respond(
                        """{
                            "requestId":"req-clean",
                            "description":"Weekly deep cleaning",
                            "generalArea":"Bole",
                            "preferredDate":"2026-12-10",
                            "status":"OPEN",
                            "categoryId":"sub-deep-cleaning",
                            "preferredStartTime":"09:00:00",
                            "preferredEndTime":"12:00:00"
                        }""",
                        headers = jsonHeaders
                    )
                    "/api/v1/providers/me/proposals" -> respond("[]", headers = jsonHeaders)
                    "/api/v1/providers/me/requests/req-clean/proposals" -> {
                        capturedBody = Json.parseToJsonElement(
                            (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                        ).jsonObject
                        respond(
                            """{
                                "id":"prop-1",
                                "requestId":"req-clean",
                                "providerId":"prov-1",
                                "proposedPrice":4000.0,
                                "expectedTimeline":"3 hours per session",
                                "providerMessage":"Available every week.",
                                "weeklyOccurrences":4,
                                "status":"PENDING",
                                "createdAt":"2026-12-09T00:00:00Z"
                            }""",
                            headers = jsonHeaders
                        )
                    }
                    else -> error("Unexpected endpoint: ${request.url.encodedPath}")
                }
            }
        })) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        val repo = JobsRepositoryImpl(Service(client, session), EmptyCategories, session)
        val vm = JobProposalsViewModel(repo, NoopProvidersRepository)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        try {
            vm.onEvent(JobProposalsUiEvent.Load("req-clean", JobsRole.PROVIDER))
            advanceUntilIdle()

            assertTrue(vm.uiState.value.isWeeklyEligible)
            assertEquals(1, vm.uiState.value.weeklyOccurrences)

            vm.onEvent(JobProposalsUiEvent.WeeklyOccurrencesChanged(4))
            vm.onEvent(JobProposalsUiEvent.PriceChanged("4000"))
            vm.onEvent(JobProposalsUiEvent.TimelineChanged("3 hours per session"))
            vm.onEvent(JobProposalsUiEvent.MessageChanged("Available every week."))
            vm.onEvent(JobProposalsUiEvent.Submit)
            advanceUntilIdle()

            assertEquals(4, capturedBody?.get("weeklyOccurrences")?.jsonPrimitive?.int)
            assertEquals(4000.0, capturedBody?.get("proposedPrice")?.jsonPrimitive?.content?.toDouble())
            assertEquals(4, vm.uiState.value.submittedProposal?.weeklyOccurrences)
            assertEquals(JobProposalsEffect.Submitted, vm.effects.first())
        } finally {
            collector.cancel()
            vm.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
            client.close()
        }
    }

    @Test
    fun bookingMapsReturnedSessionsArrayForCustomerAndProvider() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val session = TestSession(User("cust-1", "c@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER)))
        val sessionsJson = """[
            {"id":"s1","sessionNumber":1,"status":"SCHEDULED","scheduledStart":"2026-12-10T09:00:00+03:00","scheduledEnd":"2026-12-10T12:00:00+03:00"},
            {"id":"s2","sessionNumber":2,"status":"SCHEDULED","scheduledStart":"2026-12-17T09:00:00+03:00","scheduledEnd":"2026-12-17T12:00:00+03:00"}
        ]"""
        val client = HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = testDispatcher
            addHandler { request ->
                when (request.url.encodedPath) {
                    "/api/v1/customers/me/bookings/book-1" -> respond(
                        """{
                            "id":"book-1",
                            "requestId":"req-1",
                            "proposalId":"prop-1",
                            "providerId":"prov-1",
                            "status":"SCHEDULED",
                            "agreedPrice":2000.0,
                            "currency":"ETB",
                            "scheduledStart":"2026-12-10T09:00:00+03:00",
                            "scheduledEnd":"2026-12-10T12:00:00+03:00",
                            "sessions":$sessionsJson
                        }""",
                        headers = jsonHeaders
                    )
                    "/api/v1/providers/me/bookings/book-1" -> respond(
                        """{
                            "id":"book-1",
                            "requestId":"req-1",
                            "status":"SCHEDULED",
                            "title":"Math Tutoring",
                            "customerId":"cust-1",
                            "categoryId":"sub-math-tutoring",
                            "description":"Weekly math lessons",
                            "generalArea":"Bole",
                            "scheduledStart":"2026-12-10T09:00:00+03:00",
                            "scheduledEnd":"2026-12-10T12:00:00+03:00",
                            "agreedPrice":2000.0,
                            "sessions":$sessionsJson
                        }""",
                        headers = jsonHeaders
                    )
                    "/api/v1/providers/me/invitations" -> respond("[]", headers = jsonHeaders)
                    else -> respond("", status = HttpStatusCode.NotFound)
                }
            }
        })) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val repo = JobsRepositoryImpl(Service(client, session), EmptyCategories, session)
            val customerBooking = repo.getCustomerBooking("book-1")
            assertNotNull(customerBooking)
            assertEquals(2, customerBooking.sessions.size)
            assertEquals(1, customerBooking.sessions[0].sessionNumber)
            assertEquals("2026-12-17", customerBooking.sessions[1].scheduledDateText)

            val providerBooking = repo.getProviderBooking("book-1")
            assertNotNull(providerBooking)
            assertEquals(2, providerBooking.sessions.size)
            assertEquals("09:00 – 12:00", providerBooking.sessions[0].scheduledTimeRangeText)
        } finally {
            client.close()
        }
    }

    private object EmptyCategories : CategoryDao {
        override fun observeAll() = flowOf(emptyList<CategoryEntity>())
        override suspend fun getAll() = emptyList<CategoryEntity>()
        override suspend fun upsertAll(categories: List<CategoryEntity>) = Unit
        override suspend fun deleteAll() = Unit
    }

    private object NoopProvidersRepository : ProvidersRepository {
        override suspend fun searchProviders(
            categoryId: String?,
            serviceArea: String?,
            available: Boolean?,
            minRating: Double?,
            minExperience: Int?,
            budgetMax: Double?,
            sort: String?,
            page: Int,
            size: Int
        ) = Result.success(emptyList<Provider>())

        override suspend fun getProvider(providerId: String) = Result.failure<Provider>(NotImplementedError())
    }
}
