package org.lenny.project.customers

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.Json
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.customers.data.ProviderCustomersRepositoryImpl
import org.lenny.project.customers.domain.*
import org.lenny.project.customers.presentation.*
import org.lenny.project.home.ProviderReview
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.setup.TestSession
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderCustomerProfileTest {
    @Test fun fetchesProfilesAndPhotosThroughTheirAuthorizedJobOrInvitationContext() = runTest {
        val paths = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            paths += request.url.encodedPath
            assertEquals("Bearer test-token", request.headers[HttpHeaders.Authorization])
            if (request.url.encodedPath.endsWith("/profile-photo")) {
                respond(byteArrayOf(1, 2, 3), headers = headersOf(HttpHeaders.ContentType, "image/jpeg"))
            } else respond("""{"customerId":"customer-1","fullName":"Sara Mekonnen","generalArea":"Bole",
                "profilePhotoUrl":"https://external.example/customer.jpg","averageRating":4.9,"reviewCount":18,
                "district":{"id":"bole","name":"Bole","nameAm":"Bole AM","city":"Addis Ababa"}}""",
                headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val repository = ProviderCustomersRepositoryImpl(Service(client, TestSession()))
            for (target in listOf(CustomerProfileTarget("request-1"), CustomerProfileTarget("request-1", "invitation-1"))) {
                val profile = repository.getProfile(target)
                assertEquals("Sara Mekonnen", profile.fullName)
                assertEquals("Bole", profile.generalArea)
                assertEquals("Bole AM", profile.districtNameAm)
                assertEquals(4.9, profile.averageRating)
                assertEquals(18L, profile.reviewCount)
                assertTrue(profile.hasPhoto)
                assertContentEquals(byteArrayOf(1, 2, 3), repository.getPhoto(target))
            }
            assertEquals(listOf("/api/v1/providers/me/jobs/request-1/customer",
                "/api/v1/providers/me/jobs/request-1/customer/profile-photo",
                "/api/v1/providers/me/invitations/invitation-1/customer",
                "/api/v1/providers/me/invitations/invitation-1/customer/profile-photo"), paths)
        } finally { client.close() }
    }

    @Test fun preservesNoPhotoAndNoReviewsAndPropagatesAuthorizationFailure() = runTest {
        var forbidden = false
        val client = HttpClient(MockEngine {
            if (forbidden) respond("{}", HttpStatusCode.Forbidden, headersOf(HttpHeaders.ContentType, "application/json"))
            else respond("""{"customerId":"customer-1","fullName":"Sara","generalArea":"Bole","reviewCount":0}""",
                headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            val repository = ProviderCustomersRepositoryImpl(Service(client, TestSession()))
            val target = CustomerProfileTarget("request-1")
            val profile = repository.getProfile(target)
            assertNull(profile.averageRating)
            assertFalse(profile.hasPhoto)
            assertEquals(0L, profile.reviewCount)
            forbidden = true
            assertEquals(403, assertFailsWith<MarketplaceApiException> { repository.getProfile(target) }.status)
        } finally { client.close() }
    }

    @Test fun photoFailureKeepsTheProfileAndCanRetryWithoutReloadingMetadata() = runTest {
        var metadataCalls = 0
        var photoCalls = 0
        val repository = object : ProviderCustomersRepository {
            override suspend fun getProfile(target: CustomerProfileTarget): CustomerProfile {
                metadataCalls++
                return CustomerProfile("customer", "Sara", "Bole", hasPhoto = true)
            }
            override suspend fun getPhoto(target: CustomerProfileTarget): ByteArray {
                photoCalls++
                if (photoCalls == 1) error("Photo unavailable")
                return byteArrayOf(1, 2)
            }

            override suspend fun getReviews(customerId: String, page: Int, size: Int): Result<List<ProviderReview>> =
                Result.success(emptyList())
        }
        withModel(repository) { model ->
            model.onEvent(CustomerProfileUiEvent.Load(CustomerProfileTarget("request-1")))
            runCurrent()
            assertEquals("Sara", model.uiState.value.profile?.fullName)
            assertFalse(model.uiState.value.failed)
            assertTrue(model.uiState.value.photoFailed)
            model.onEvent(CustomerProfileUiEvent.RetryPhoto)
            runCurrent()
            assertContentEquals(byteArrayOf(1, 2), model.uiState.value.photo)
            assertEquals(1, metadataCalls)
            assertEquals(2, photoCalls)
        }
    }

    @Test fun retriesAnUnavailableProfileAndSkipsPhotoFetchWhenThereIsNoPhoto() = runTest {
        var calls = 0
        var photoCalls = 0
        val repository = object : ProviderCustomersRepository {
            override suspend fun getProfile(target: CustomerProfileTarget): CustomerProfile {
                calls++
                if (calls == 1) throw MarketplaceApiException(403)
                return CustomerProfile("customer", "Sara", "Bole")
            }
            override suspend fun getPhoto(target: CustomerProfileTarget): ByteArray { photoCalls++; return byteArrayOf(1) }

            override suspend fun getReviews(customerId: String, page: Int, size: Int): Result<List<ProviderReview>> =
                Result.success(emptyList())
        }
        withModel(repository) { model ->
            model.onEvent(CustomerProfileUiEvent.Load(CustomerProfileTarget("request-1")))
            runCurrent()
            assertTrue(model.uiState.value.failed)
            model.onEvent(CustomerProfileUiEvent.Retry)
            runCurrent()
            assertFalse(model.uiState.value.failed)
            assertEquals("Sara", model.uiState.value.profile?.fullName)
            assertEquals(2, calls)
            assertEquals(0, photoCalls)
        }
    }

    @Test fun changingCustomerContextNeverShowsThePreviousPhoto() = runTest {
        val oldPhoto = CompletableDeferred<ByteArray>()
        val repository = object : ProviderCustomersRepository {
            override suspend fun getProfile(target: CustomerProfileTarget) = CustomerProfile(
                target.requestId, target.requestId, "Bole", hasPhoto = true)
            override suspend fun getPhoto(target: CustomerProfileTarget): ByteArray =
                if (target.requestId == "old") withContext(NonCancellable) { oldPhoto.await() } else byteArrayOf(2)

            override suspend fun getReviews(customerId: String, page: Int, size: Int): Result<List<ProviderReview>> =
                Result.success(emptyList())
        }
        withModel(repository) { model ->
            model.onEvent(CustomerProfileUiEvent.Load(CustomerProfileTarget("old")))
            runCurrent()
            assertTrue(model.uiState.value.photoLoading)
            model.onEvent(CustomerProfileUiEvent.Load(CustomerProfileTarget("new")))
            runCurrent()
            oldPhoto.complete(byteArrayOf(1))
            runCurrent()
            assertEquals("new", model.uiState.value.profile?.id)
            assertContentEquals(byteArrayOf(2), model.uiState.value.photo)
        }
    }

    private suspend fun TestScope.withModel(repository: ProviderCustomersRepository,
        block: suspend (ProviderCustomerViewModel) -> Unit) {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val model = ProviderCustomerViewModel(repository)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        try { block(model) }
        finally { collector.cancel(); model.viewModelScope.cancel(); runCurrent(); Dispatchers.resetMain() }
    }
}
