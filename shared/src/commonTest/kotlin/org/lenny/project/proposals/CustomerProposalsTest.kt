package org.lenny.project.proposals

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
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
import org.lenny.project.jobs.domain.model.BookingWindow
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.ProviderBookingHours
import org.lenny.project.proposals.presentation.JobProposalsEffect
import org.lenny.project.proposals.presentation.JobProposalsUiEvent
import org.lenny.project.proposals.presentation.JobProposalsViewModel
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.setup.TestSession
import org.lenny.project.utils.RelativeTimeValue
import org.lenny.project.utils.relativeTimeValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerProposalsTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun relativeTimeFormatsTimestampsIntoHumanReadableBuckets() {
        val now = Instant.parse("2026-11-25T15:05:13Z")
        assertEquals(RelativeTimeValue.MinutesAgo(30), relativeTimeValue("2026-11-25T14:35:12.987654Z", now))
        assertEquals(RelativeTimeValue.HoursAgo(2), relativeTimeValue("2026-11-25T16:05:13+03:00", now))
        assertEquals(RelativeTimeValue.DaysAgo(1), relativeTimeValue("2026-11-24T15:05:13Z", now))
        assertEquals(RelativeTimeValue.Raw("2h ago"), relativeTimeValue("2h ago", now))
        assertEquals(RelativeTimeValue.Raw(""), relativeTimeValue("   ", now))
    }

    @Test
    fun customerProposalsLoadWithRawTimestampSubmittedTagAndProviderPhoto() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        val session = TestSession(
            User("customer-1", "c@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER))
        )
        var acceptedPayload: Pair<String, String>? = null
        val client = HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = testDispatcher
            addHandler { request ->
                when (request.url.encodedPath) {
                    "/api/v1/customers/me/requests/request-1" -> respond(
                        """{
                            "id":"request-1",
                            "type":"JOB_POSTING",
                            "status":"OPEN",
                            "categoryId":"cat-1",
                            "title":"Kitchen sink leak",
                            "description":"Leak under sink",
                            "exactLocation":"Private street",
                            "generalArea":"Bole",
                            "preferredDate":"2026-12-05",
                            "preferredStartTime":"09:00:00",
                            "preferredEndTime":"11:00:00",
                            "published":true,
                            "postingFeeRequired":false,
                            "createdAt":"2026-11-25T10:00:00Z",
                            "updatedAt":"2026-11-25T10:00:00Z"
                        }""",
                        headers = jsonHeaders
                    )
                    "/api/v1/customers/me/requests/request-1/proposals" -> respond(
                        """[{
                            "proposal":{
                                "id":"proposal-1",
                                "requestId":"request-1",
                                "providerId":"provider-1",
                                "proposedPrice":1200.0,
                                "expectedTimeline":"2 hours",
                                "providerMessage":"I can repair this today.",
                                "conditions":"Materials billed separately upon approval.",
                                "status":"PENDING",
                                "createdAt":"2026-11-25T14:35:12.987654Z"
                            },
                            "provider":{"providerId":"provider-1"}
                        }]""",
                        headers = jsonHeaders
                    )
                    "/api/v1/customers/me/proposals/proposal-1/accept" -> {
                        assertEquals(HttpMethod.Post, request.method)
                        val body = Json.parseToJsonElement(
                            (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                        ).jsonObject
                        acceptedPayload = body["scheduledStart"]!!.jsonPrimitive.content to
                            body["scheduledEnd"]!!.jsonPrimitive.content
                        respond(
                            """{
                                "id":"booking-1",
                                "requestId":"request-1",
                                "proposalId":"proposal-1",
                                "providerId":"provider-1",
                                "status":"CONFIRMED",
                                "agreedPrice":1200.0,
                                "currency":"ETB",
                                "description":"Leak under sink",
                                "exactLocation":"Private street",
                                "generalArea":"Bole",
                                "confirmedAt":"2026-11-26T00:00:00Z",
                                "scheduledStart":"2026-12-05T09:00:00+03:00",
                                "scheduledEnd":"2026-12-05T11:00:00+03:00",
                                "statusHistory":[]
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

        val providerWithPhoto = Provider(
            id = "provider-1",
            name = "Abebe Alemayehu",
            trade = "Plumbing",
            rating = 4.8f,
            reviewCount = 12,
            distanceKm = 1.5f,
            area = "Bole",
            hourlyRate = 500,
            bookingHours = listOf(ProviderBookingHours("SATURDAY", "08:00:00", "17:00:00")),
            profilePhotoUrl = "https://api.lenny.example/api/v1/providers/provider-1/photo",
            profilePhotoPath = "/api/v1/providers/provider-1/photo"
        )
        val providersRepo = object : ProvidersRepository {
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

            override suspend fun getProvider(providerId: String) = Result.success(providerWithPhoto)
        }

        val repository = JobsRepositoryImpl(Service(client, session), EmptyCategories, session)
        val vm = JobProposalsViewModel(repository, providersRepo)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        try {
            vm.onEvent(JobProposalsUiEvent.Load("request-1", JobsRole.CUSTOMER))
            advanceUntilIdle()

            val loaded = vm.uiState.value.proposals.single()
            assertEquals("2026-11-25T14:35:12.987654Z", loaded.receivedAt)
            assertEquals("2026-11-25T14:35:12.987654Z", loaded.submittedTimeAgo)
            assertEquals("Materials billed separately upon approval.", loaded.additionalConditions)
            assertEquals("2026-12-05", vm.uiState.value.date)
            assertEquals("09:00", vm.uiState.value.start)
            assertEquals("11:00", vm.uiState.value.end)
            assertEquals("https://api.lenny.example/api/v1/providers/provider-1/photo", loaded.provider.profilePhotoUrl)
            assertEquals("/api/v1/providers/provider-1/photo", loaded.provider.profilePhotoPath)

            vm.onEvent(JobProposalsUiEvent.Book("proposal-1"))
            advanceUntilIdle()

            assertEquals(
                "2026-12-05T09:00:00+03:00" to "2026-12-05T11:00:00+03:00",
                acceptedPayload
            )
            val effect = vm.effects.first() as JobProposalsEffect.Booked
            assertEquals("proposal-1", effect.proposal.id)
            assertEquals(
                BookingWindow("2026-12-05T09:00:00+03:00", "2026-12-05T11:00:00+03:00"),
                effect.window
            )
        } finally {
            collector.cancel()
            vm.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
            client.close()
        }
    }

    @Test
    fun confirmBookingDefaultsStartTimeAndOmitsOptionalEndTimeWhenRequestHasNoTimes() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        val session = TestSession(
            User("customer-1", "c@example.com", AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER))
        )
        var capturedPayload: kotlinx.serialization.json.JsonObject? = null
        val client = HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = testDispatcher
            addHandler { request ->
                when (request.url.encodedPath) {
                    "/api/v1/customers/me/requests/request-2" -> respond(
                        """{
                            "id":"request-2",
                            "type":"JOB_POSTING",
                            "status":"OPEN",
                            "categoryId":"cat-1",
                            "title":"Outlet repair",
                            "description":"Replace living room outlet",
                            "exactLocation":"Private street",
                            "generalArea":"Bole",
                            "preferredDate":"2026-12-06",
                            "published":true,
                            "postingFeeRequired":false,
                            "createdAt":"2026-11-25T10:00:00Z",
                            "updatedAt":"2026-11-25T10:00:00Z"
                        }""",
                        headers = jsonHeaders
                    )
                    "/api/v1/customers/me/requests/request-2/proposals" -> respond(
                        """[{
                            "proposal":{
                                "id":"proposal-2",
                                "requestId":"request-2",
                                "providerId":"provider-1",
                                "proposedPrice":800.0,
                                "expectedTimeline":"1 hour",
                                "providerMessage":"Ready anytime.",
                                "status":"PENDING",
                                "createdAt":"2026-11-25T14:35:12Z"
                            },
                            "provider":{"providerId":"provider-1"}
                        }]""",
                        headers = jsonHeaders
                    )
                    "/api/v1/customers/me/proposals/proposal-2/accept" -> {
                        capturedPayload = Json.parseToJsonElement(
                            (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                        ).jsonObject
                        respond(
                            """{
                                "id":"booking-2",
                                "requestId":"request-2",
                                "proposalId":"proposal-2",
                                "providerId":"provider-1",
                                "status":"CONFIRMED",
                                "agreedPrice":800.0,
                                "currency":"ETB",
                                "description":"Replace living room outlet",
                                "exactLocation":"Private street",
                                "generalArea":"Bole",
                                "confirmedAt":"2026-11-26T00:00:00Z",
                                "scheduledStart":"2026-12-06T09:00:00+03:00",
                                "scheduledEnd":"2026-12-06T10:00:00+03:00",
                                "statusHistory":[]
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

        val provider = Provider(
            id = "provider-1",
            name = "Abebe Alemayehu",
            trade = "Electrician",
            rating = 4.9f,
            reviewCount = 5,
            distanceKm = 1.0f,
            area = "Bole",
            hourlyRate = 400
        )
        val providersRepo = object : ProvidersRepository {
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

            override suspend fun getProvider(providerId: String) = Result.success(provider)
        }

        val repository = JobsRepositoryImpl(Service(client, session), EmptyCategories, session)
        val vm = JobProposalsViewModel(repository, providersRepo)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        try {
            vm.onEvent(JobProposalsUiEvent.Load("request-2", JobsRole.CUSTOMER))
            advanceUntilIdle()

            vm.onEvent(JobProposalsUiEvent.Book("proposal-2"))
            advanceUntilIdle()

            assertEquals("2026-12-06T09:00:00+03:00", capturedPayload?.get("scheduledStart")?.jsonPrimitive?.content)
            assertEquals(false, capturedPayload?.containsKey("scheduledEnd"))
            val effect = vm.effects.first() as JobProposalsEffect.Booked
            assertEquals(
                BookingWindow("2026-12-06T09:00:00+03:00", "2026-12-06T10:00:00+03:00"),
                effect.window
            )
        } finally {
            collector.cancel()
            vm.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
            client.close()
        }
    }

    private object EmptyCategories : CategoryDao {
        override fun observeAll() = flowOf(emptyList<CategoryEntity>())
        override suspend fun getAll() = emptyList<CategoryEntity>()
        override suspend fun upsertAll(categories: List<CategoryEntity>) = Unit
        override suspend fun deleteAll() = Unit
    }
}
