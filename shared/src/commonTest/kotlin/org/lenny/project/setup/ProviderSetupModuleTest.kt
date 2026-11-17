package org.lenny.project.setup

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.lenny.project.auth.core.preferences.*
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.setup.di.providerSetupModule
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderSetupModuleTest {
    @Test
    fun sharedModuleResolvesRepositoryAndViewModelUsingExistingSessionAndPreferencesBindings() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val client = HttpClient(MockEngine(MockEngineConfig().apply {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
            val headers = headersOf(HttpHeaders.ContentType, "application/json")
            when (request.url.encodedPath) {
                "/api/v1/providers/me/profile", "/api/v1/providers/me/categories" -> respond("{}", HttpStatusCode.NotFound, headers)
                "/api/v1/providers/me/availability" -> respond("""{"available":false,"ranges":[]}""", headers = headers)
                "/api/v1/districts", "/api/v1/categories" -> respond("[]", headers = headers)
                else -> error("Unexpected endpoint")
            }
            }
        })) { install(ContentNegotiation) { json() } }
        val application = koinApplication {
            allowOverride(true)
            modules(providerSetupModule, module {
                single<SessionManager> { ProviderSetupFakeSession() }
                single<ProviderSetupPreferences> { ProviderSetupMemoryPreferences() }
                single<AppPreferences> { ProviderSetupMemoryAppPreferences() }
                single { Service(client, get()) }
            })
        }
        var model: ProviderSetupViewModel? = null
        try {
            model = application.koin.get<ProviderSetupViewModel>()
            advanceUntilIdle()
            assertFalse(model.uiState.value.initializationFailed)
            assertFalse(model.uiState.value.isInitializing)
            assertFalse(model.uiState.value.profile.optionsFailed)
            assertEquals("provider@example.com", model.uiState.value.profile.email)
        } finally {
            model?.viewModelScope?.cancel()
            advanceUntilIdle()
            application.close(); client.close(); Dispatchers.resetMain()
        }
    }
}
