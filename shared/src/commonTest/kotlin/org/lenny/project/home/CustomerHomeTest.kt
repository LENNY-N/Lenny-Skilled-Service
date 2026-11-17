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
            assertEquals(CustomerHomeNavigation.OpenCategory("Plumbing"), model.uiState.value.navigation)
            assertEquals(CustomerHomeNavigation.OpenCategory("Plumbing"), model.takeNavigation())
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
