package org.lenny.project.proposals

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.User
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.home.Provider
import org.lenny.project.jobs.data.repository.InMemorySubmittedProposalsStore
import org.lenny.project.jobs.data.repository.JobsRepositoryImpl
import org.lenny.project.jobs.domain.model.JobProposal
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.ProposalInput
import org.lenny.project.jobs.presentation.JobsDetailTarget
import org.lenny.project.jobs.presentation.JobsViewModel
import org.lenny.project.proposals.presentation.JobProposalsEffect
import org.lenny.project.proposals.presentation.JobProposalsUiEvent
import org.lenny.project.proposals.presentation.JobProposalsViewModel
import org.lenny.project.proposals.presentation.ProposalError
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.setup.TestSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderSubmittedProposalTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test fun submitPersistsProposalAndWithdrawClearsItPerAccount() = runTest {
        val store = InMemorySubmittedProposalsStore()
        val providerA = TestSession(
            User("provider-a", "a@example.com", AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER))
        )
        val providerB = TestSession(
            User("provider-b", "b@example.com", AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER))
        )
        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/providers/me/requests/request-1/proposals" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    respond(
                        """{
                            "id":"proposal-1",
                            "requestId":"request-1",
                            "providerId":"provider-a",
                            "proposedPrice":1200.0,
                            "expectedTimeline":"2 hours",
                            "providerMessage":"I can fix the pipe today.",
                            "conditions":"Parts extra",
                            "status":"PENDING",
                            "createdAt":"2026-11-25T10:00:00Z"
                        }""",
                        headers = jsonHeaders
                    )
                }
                "/api/v1/providers/me/proposals/proposal-1/withdraw" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    respond(
                        """{
                            "id":"proposal-1",
                            "requestId":"request-1",
                            "providerId":"provider-a",
                            "proposedPrice":1200.0,
                            "expectedTimeline":"2 hours",
                            "providerMessage":"I can fix the pipe today.",
                            "status":"WITHDRAWN",
                            "createdAt":"2026-11-25T10:00:00Z"
                        }""",
                        headers = jsonHeaders
                    )
                }
                else -> error("Unexpected endpoint: ${request.url.encodedPath}")
            }
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val repoA = JobsRepositoryImpl(Service(client, providerA), EmptyCategories, providerA, store)
            val repoB = JobsRepositoryImpl(Service(client, providerB), EmptyCategories, providerB, store)

            val created = repoA.submitProposal("request-1", ProposalInput(1200.0, "2 hours", "I can fix the pipe today."))
            assertEquals("proposal-1", created.id)
            assertEquals("Parts extra", created.conditions)
            assertEquals(created, repoA.getSubmittedProposal("request-1"))
            assertNull(repoB.getSubmittedProposal("request-1"))

            val withdrawn = repoA.withdrawProposal("proposal-1", "request-1")
            assertEquals("WITHDRAWN", withdrawn.status)
            assertNull(repoA.getSubmittedProposal("request-1"))
            assertTrue(repoA.getSubmittedProposals().isEmpty())
        } finally {
            client.close()
        }
    }

    @Test fun loadsPreExistingServerProposalsAndMyProposalSummaryWithoutLocalCache() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = InMemorySubmittedProposalsStore()
        val session = TestSession(
            User("provider-1", "p@example.com", AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER))
        )
        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/providers/me/jobs/request-pre" -> respond(
                    """{
                        "requestId":"request-pre",
                        "categoryId":"cat-1",
                        "customerId":"cust-1",
                        "customerName":"Sara",
                        "title":"Roof leak",
                        "description":"Leak near chimney",
                        "generalArea":"Bole",
                        "preferredDate":"2026-12-08",
                        "myProposal":{"id":"prop-pre","status":"PENDING"}
                    }""",
                    headers = jsonHeaders
                )
                "/api/v1/providers/me/proposals" -> respond(
                    """{
                        "items":[
                            {
                                "id":"prop-pre",
                                "requestId":"request-pre",
                                "providerId":"provider-1",
                                "proposedPrice":2400.0,
                                "expectedTimeline":"4 hours",
                                "providerMessage":"I already sent this from another device.",
                                "conditions":"Ladder required",
                                "status":"PENDING",
                                "createdAt":"2026-11-24T09:30:00Z"
                            },
                            {
                                "id":"prop-withdrawn",
                                "requestId":"request-old",
                                "providerId":"provider-1",
                                "proposedPrice":500.0,
                                "expectedTimeline":"1 hour",
                                "providerMessage":"Withdrawn earlier",
                                "status":"WITHDRAWN",
                                "createdAt":"2026-11-23T09:30:00Z"
                            }
                        ],
                        "page":0,"size":20,"totalItems":2,"totalPages":1,"hasNext":false
                    }""",
                    headers = jsonHeaders
                )
                else -> error("Unexpected endpoint: ${request.url.encodedPath}")
            }
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        val repository = JobsRepositoryImpl(Service(client, session), EmptyCategories, session, store)
        val jobsVm = JobsViewModel(repository, JobsRole.PROVIDER, "provider-1", JobsDetailTarget("request-pre", null))
        val reviewVm = JobProposalsViewModel(repository, StubProvidersRepository)
        val jobsCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { jobsVm.uiState.collect {} }
        try {
            jobsVm.uiState.first { !it.isLoading }
            assertTrue(jobsVm.uiState.value.hasSubmittedProposal("request-pre"))
            assertFalse(jobsVm.uiState.value.hasSubmittedProposal("request-old"))
            assertEquals("prop-pre", jobsVm.uiState.value.jobs.single().myProposalId)

            reviewVm.onEvent(JobProposalsUiEvent.Load("request-pre", JobsRole.PROVIDER))
            reviewVm.uiState.first { !it.isLoading }
            val loaded = assertNotNull(reviewVm.uiState.value.submittedProposal)
            assertEquals("prop-pre", loaded.id)
            assertEquals(2400.0, loaded.proposedPrice)
            assertEquals("4 hours", loaded.expectedTimeline)
            assertEquals("I already sent this from another device.", loaded.providerMessage)
            assertEquals("Ladder required", loaded.conditions)
        } finally {
            jobsCollector.cancel()
            jobsVm.viewModelScope.cancel()
            reviewVm.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
            client.close()
        }
    }

    @Test fun viewModelLoadsSubmittedProposalWithdrawsAndHandlesConflict() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var submitStatus = HttpStatusCode.OK
        val store = InMemorySubmittedProposalsStore()
        val session = TestSession(
            User("provider-1", "p@example.com", AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER))
        )
        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/providers/me/jobs/request-1" -> respond(
                    """{
                        "requestId":"request-1",
                        "categoryId":"cat-1",
                        "title":"Kitchen sink leak",
                        "description":"Leak under sink",
                        "generalArea":"Bole",
                        "preferredDate":"2026-12-05"
                    }""",
                    headers = jsonHeaders
                )
                "/api/v1/providers/me/requests/request-1/proposals" -> {
                    if (submitStatus == HttpStatusCode.Conflict) {
                        respond("{}", HttpStatusCode.Conflict, jsonHeaders)
                    } else {
                        respond(
                            """{
                                "id":"proposal-9",
                                "requestId":"request-1",
                                "providerId":"provider-1",
                                "proposedPrice":850.0,
                                "expectedTimeline":"1-2 hours",
                                "providerMessage":"Ready to repair this afternoon.",
                                "status":"PENDING",
                                "createdAt":"2026-11-25T11:00:00Z"
                            }""",
                            headers = jsonHeaders
                        )
                    }
                }
                "/api/v1/providers/me/proposals/proposal-9/withdraw" -> respond(
                    """{
                        "id":"proposal-9",
                        "requestId":"request-1",
                        "providerId":"provider-1",
                        "proposedPrice":850.0,
                        "expectedTimeline":"1-2 hours",
                        "providerMessage":"Ready to repair this afternoon.",
                        "status":"WITHDRAWN",
                        "createdAt":"2026-11-25T11:00:00Z"
                    }""",
                    headers = jsonHeaders
                )
                else -> error("Unexpected endpoint: ${request.url.encodedPath}")
            }
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }

        val repository = JobsRepositoryImpl(Service(client, session), EmptyCategories, session, store)
        val submitVm = JobProposalsViewModel(repository, StubProvidersRepository)
        val reviewVm = JobProposalsViewModel(repository, StubProvidersRepository)
        val jobsVm = JobsViewModel(repository, JobsRole.PROVIDER, "provider-1", JobsDetailTarget("request-1", null))
        val effects = mutableListOf<JobProposalsEffect>()
        val reviewEffects = mutableListOf<JobProposalsEffect>()
        val jobsCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { jobsVm.uiState.collect {} }
        val submitCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { submitVm.effects.collect { effects += it } }
        val reviewCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { reviewVm.effects.collect { reviewEffects += it } }
        try {
            submitVm.onEvent(JobProposalsUiEvent.Load("request-1", JobsRole.PROVIDER))
            submitVm.uiState.first { !it.isLoading }
            assertNull(submitVm.uiState.value.submittedProposal)

            submitVm.onEvent(JobProposalsUiEvent.PriceChanged("850"))
            submitVm.onEvent(JobProposalsUiEvent.TimelineChanged("1-2 hours"))
            submitVm.onEvent(JobProposalsUiEvent.MessageChanged("Ready to repair this afternoon."))
            submitVm.onEvent(JobProposalsUiEvent.Submit)
            submitVm.uiState.first { !it.isSubmitting && it.submittedProposal != null }

            assertEquals(listOf<JobProposalsEffect>(JobProposalsEffect.Submitted), effects)
            assertEquals("proposal-9", submitVm.uiState.value.submittedProposal?.id)

            jobsVm.onEvent(org.lenny.project.jobs.presentation.JobsUiEvent.Retry)
            jobsVm.uiState.first { !it.isLoading && it.hasSubmittedProposal("request-1") }
            assertTrue(jobsVm.uiState.value.hasSubmittedProposal("request-1"))

            reviewVm.onEvent(JobProposalsUiEvent.Load("request-1", JobsRole.PROVIDER))
            reviewVm.uiState.first { !it.isLoading }
            val loadedProposal = assertNotNull(reviewVm.uiState.value.submittedProposal)
            assertEquals(850.0, loadedProposal.proposedPrice)
            assertEquals("1-2 hours", loadedProposal.expectedTimeline)
            assertEquals("Ready to repair this afternoon.", loadedProposal.providerMessage)

            reviewVm.onEvent(JobProposalsUiEvent.Withdraw)
            reviewVm.uiState.first { !it.isSubmitting && it.submittedProposal == null }
            assertEquals(listOf<JobProposalsEffect>(JobProposalsEffect.Withdrawn), reviewEffects)
            assertNull(reviewVm.uiState.value.submittedProposal)

            jobsVm.onEvent(org.lenny.project.jobs.presentation.JobsUiEvent.Retry)
            jobsVm.uiState.first { !it.isLoading && !it.hasSubmittedProposal("request-1") }
            assertFalse(jobsVm.uiState.value.hasSubmittedProposal("request-1"))

            // Simulate 409 Conflict when proposal was submitted elsewhere
            submitStatus = HttpStatusCode.Conflict
            val conflictVm = JobProposalsViewModel(repository, StubProvidersRepository)
            try {
                conflictVm.onEvent(JobProposalsUiEvent.Load("request-1", JobsRole.PROVIDER))
                conflictVm.uiState.first { !it.isLoading }
                conflictVm.onEvent(JobProposalsUiEvent.PriceChanged("900"))
                conflictVm.onEvent(JobProposalsUiEvent.TimelineChanged("2 hours"))
                conflictVm.onEvent(JobProposalsUiEvent.MessageChanged("Trying again"))
                conflictVm.onEvent(JobProposalsUiEvent.Submit)
                conflictVm.uiState.first { it.error != null && !it.isSubmitting }
                assertEquals(ProposalError.CONFLICT, conflictVm.uiState.value.error)
                assertTrue(conflictVm.uiState.value.submittedWithoutLocalDetails)
            } finally {
                conflictVm.viewModelScope.cancel()
            }
        } finally {
            jobsCollector.cancel()
            submitCollector.cancel()
            reviewCollector.cancel()
            submitVm.viewModelScope.cancel()
            reviewVm.viewModelScope.cancel()
            jobsVm.viewModelScope.cancel()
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

    private object StubProvidersRepository : ProvidersRepository {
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

        override suspend fun getProvider(providerId: String): Result<Provider> =
            Result.failure(IllegalStateException("Not used"))
    }
}
