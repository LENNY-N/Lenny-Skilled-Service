package org.lenny.project.providers

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.home.Provider
import org.lenny.project.providers.data.repository.ProvidersRepositoryImpl
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.providers.presentation.MatchingProvidersUiEvent
import org.lenny.project.providers.presentation.MatchingProvidersViewModel
import org.lenny.project.setup.TestSession
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MatchingProvidersViewModelTest {

    @Test
    fun loadsRecommendedProvidersPreservesBackendOrderAndRevertsAfterOtherSort() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val repo = FakeProvidersRepository(
            providers = listOf(
                provider(id = "p-recommended-1", rating = 4.2f, hourlyRate = 400),
                provider(id = "p-recommended-2", rating = 4.9f, hourlyRate = 550)
            )
        )
        val viewModel = MatchingProvidersViewModel(repo)
        try {
            viewModel.onEvent(
                MatchingProvidersUiEvent.Load(
                    categoryId = "cat-plumbing",
                    serviceArea = "Bole",
                    budgetMax = 600.0
                )
            )
            runCurrent()

            assertEquals(1, repo.searchCalls)
            assertEquals("cat-plumbing", repo.lastCategoryId)
            assertEquals("Bole", repo.lastServiceArea)
            assertEquals(600.0, repo.lastBudgetMax)
            assertEquals("recommended", repo.lastSort)
            assertEquals("Recommended", viewModel.uiState.value.sortBy)
            assertEquals(
                listOf("p-recommended-1", "p-recommended-2"),
                viewModel.uiState.value.filteredProviders.map { it.id }
            )

            // Duplicate load with identical criteria uses in-memory cache
            viewModel.onEvent(
                MatchingProvidersUiEvent.Load(
                    categoryId = "cat-plumbing",
                    serviceArea = "Bole",
                    budgetMax = 600.0
                )
            )
            runCurrent()
            assertEquals(1, repo.searchCalls)

            // Switching sort changes order, switching back to Recommended restores backend order
            viewModel.onEvent(MatchingProvidersUiEvent.SortChanged("Rating: High to Low"))
            assertEquals(
                listOf("p-recommended-2", "p-recommended-1"),
                viewModel.uiState.value.filteredProviders.map { it.id }
            )
            viewModel.onEvent(MatchingProvidersUiEvent.SortChanged("Recommended"))
            assertEquals(
                listOf("p-recommended-1", "p-recommended-2"),
                viewModel.uiState.value.filteredProviders.map { it.id }
            )

            // Changing budgetMax triggers a new backend search
            viewModel.onEvent(
                MatchingProvidersUiEvent.Load(
                    categoryId = "cat-plumbing",
                    serviceArea = "Bole",
                    budgetMax = 1000.0
                )
            )
            runCurrent()
            assertEquals(2, repo.searchCalls)
            assertEquals(1000.0, repo.lastBudgetMax)
        } finally {
            viewModel.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun repositoryForwardsRecommendedSortAndBudgetMaxQueryParameters() = runTest {
        var capturedSort: String? = null
        var capturedBudgetMax: String? = null
        var capturedCategoryId: String? = null
        var capturedServiceArea: String? = null

        val client = HttpClient(MockEngine { request ->
            capturedSort = request.url.parameters["sort"]
            capturedBudgetMax = request.url.parameters["budgetMax"]
            capturedCategoryId = request.url.parameters["categoryId"]
            capturedServiceArea = request.url.parameters["serviceArea"]
            respond(
                """{"items":[],"page":0,"size":20,"totalItems":0,"totalPages":0,"hasNext":false}""",
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }) {
            defaultRequest { url("https://example.test/") }
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val repository = ProvidersRepositoryImpl(Service(client, TestSession()))
            val result = repository.searchProviders(
                categoryId = "cat-1",
                serviceArea = "Bole",
                budgetMax = 1200.0,
                sort = "recommended"
            )
            assertEquals(emptyList(), result.getOrThrow())
            assertEquals("recommended", capturedSort)
            assertEquals("1200.0", capturedBudgetMax)
            assertEquals("cat-1", capturedCategoryId)
            assertEquals("Bole", capturedServiceArea)
        } finally {
            client.close()
        }
    }

    @Test
    fun repositoryExcludesCurrentSignedInUserFromSearchResults() = runTest {
        val client = HttpClient(MockEngine {
            respond(
                """
                {
                  "items": [
                    {
                      "providerId": "customer",
                      "professionalDescription": "Self provider profile",
                      "pricingSummary": "500 ETB/hr",
                      "serviceArea": "Bole",
                      "experienceYears": 4,
                      "available": true,
                      "verificationApproved": true,
                      "ratingCount": 5,
                      "profileUpdatedAt": "2026-12-01T10:00:00Z",
                      "profilePhotoAvailable": false,
                      "displayName": "My Own Profile"
                    },
                    {
                      "providerId": "other-provider",
                      "professionalDescription": "Other provider profile",
                      "pricingSummary": "600 ETB/hr",
                      "serviceArea": "Bole",
                      "experienceYears": 6,
                      "available": true,
                      "verificationApproved": true,
                      "ratingCount": 12,
                      "profileUpdatedAt": "2026-12-01T10:00:00Z",
                      "profilePhotoAvailable": false,
                      "displayName": "Other Provider"
                    }
                  ],
                  "page": 0,
                  "size": 20,
                  "totalItems": 2,
                  "totalPages": 1,
                  "hasNext": false
                }
                """.trimIndent(),
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }) {
            defaultRequest { url("https://example.test/") }
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        try {
            val session = TestSession()
            val repository = ProvidersRepositoryImpl(Service(client, session), session)
            val providers = repository.searchProviders(categoryId = "cat-1").getOrThrow()
            assertEquals(listOf("other-provider"), providers.map { it.id })
        } finally {
            client.close()
        }
    }

    private fun provider(id: String, rating: Float, hourlyRate: Int) = Provider(
        id = id,
        name = "Provider $id",
        trade = "Plumbing",
        rating = rating,
        reviewCount = 10,
        distanceKm = 2.0f,
        area = "Bole",
        hourlyRate = hourlyRate,
        isVerified = true,
        isAvailable = true
    )

    private class FakeProvidersRepository(
        private val providers: List<Provider>
    ) : ProvidersRepository {
        var searchCalls = 0
        var lastCategoryId: String? = null
        var lastServiceArea: String? = null
        var lastBudgetMax: Double? = null
        var lastSort: String? = null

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
        ): Result<List<Provider>> {
            searchCalls++
            lastCategoryId = categoryId
            lastServiceArea = serviceArea
            lastBudgetMax = budgetMax
            lastSort = sort
            return Result.success(providers)
        }

        override suspend fun getProvider(providerId: String): Result<Provider> =
            Result.failure(UnsupportedOperationException())
    }
}
