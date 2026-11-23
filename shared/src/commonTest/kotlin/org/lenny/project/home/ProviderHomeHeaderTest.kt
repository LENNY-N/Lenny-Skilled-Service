package org.lenny.project.home

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.test.*
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.home.data.repository.ProviderHomeRepositoryImpl
import org.lenny.project.home.domain.model.ProviderHomeHeader
import org.lenny.project.home.domain.repository.ProviderHomeRepository
import org.lenny.project.home.presentation.providerhome.*
import org.lenny.project.setup.domain.model.ProviderExperienceDraft
import org.lenny.project.setup.domain.model.ProviderSetupDefaults
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderHomeHeaderTest {
    private val clients = mutableListOf<HttpClient>()

    @AfterTest fun closeClients() { clients.forEach { it.close() } }

    private fun repository(
        session: HeaderSession,
        preferences: HeaderPreferences,
        response: () -> Pair<HttpStatusCode, String> = { HttpStatusCode.OK to profileJson() }
    ): ProviderHomeRepositoryImpl {
        val client = HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/providers/me/profile", request.url.encodedPath)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            val (status, body) = response()
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } }
        clients += client
        return ProviderHomeRepositoryImpl(session, preferences, Service(client, session))
    }

    @Test fun usesSessionNameAndTheAccountsPrimaryDistrict() = runTest {
        val session = HeaderSession()
        val preferences = HeaderPreferences()
        val values = mutableListOf<ProviderHomeHeader>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository(session, preferences).observeHeader().collect { values += it }
        }
        runCurrent()
        assertEquals(ProviderHomeHeader("Sara Tefera", "Yeka", "one"), values.last())
        assertEquals(listOf("one"), preferences.reads)

        session.currentUser.value = session.currentUser.value!!.copy(fullName = "Meron Tadesse")
        runCurrent()
        assertEquals(ProviderHomeHeader("Meron Tadesse", "Yeka", "one"), values.last())
        assertEquals(listOf("one"), preferences.reads)
    }

    @Test fun clearsPreviousAccountsLocationWhileTheNextDistrictLoadsAndOnLogout() = runTest {
        val session = HeaderSession()
        val preferences = HeaderPreferences()
        val values = mutableListOf<ProviderHomeHeader>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository(session, preferences).observeHeader().collect { values += it }
        }
        runCurrent()
        preferences.gate = CompletableDeferred()
        session.currentUser.value = session.currentUser.value!!.copy(id = "two", fullName = "Dawit Tadesse")
        runCurrent()
        assertEquals(ProviderHomeHeader("Dawit Tadesse", null, "two"), values.last())
        preferences.gate!!.complete(Unit)
        runCurrent()
        assertEquals(ProviderHomeHeader("Dawit Tadesse", "Lideta", "two"), values.last())
        session.clearSession()
        runCurrent()
        assertEquals(ProviderHomeHeader(), values.last())
    }

    @Test fun failedOrMissingLocalDataNeverShowsSampleIdentity() = runTest {
        val session = HeaderSession()
        val preferences = HeaderPreferences().apply { fail = true }
        val values = mutableListOf<ProviderHomeHeader>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository(session, preferences).observeHeader().collect { values += it }
        }
        runCurrent()
        assertEquals(ProviderHomeHeader("Sara Tefera", null, "one"), values.last())
        session.currentUser.value = session.currentUser.value!!.copy(id = "missing", fullName = "  ")
        runCurrent()
        assertEquals(ProviderHomeHeader(accountId = "missing"), values.last())
    }

    @Test fun headerUpdatesRetainTheSelectedTab() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val header = MutableStateFlow(ProviderHomeHeader("Sara Tefera", "Yeka", "one"))
        val model = ProviderHomeViewModel(object : ProviderHomeRepository {
            override fun observeHeader() = header
            override suspend fun getProfileHeader(accountId: String) = ProviderHomeHeader(accountId = accountId)
        })
        try {
            runCurrent()
            model.onEvent(ProviderHomeUiEvent.TabSelected(2))
            header.value = ProviderHomeHeader("Meron Tadesse", "Lideta", "one")
            runCurrent()
            assertEquals("Meron Tadesse", model.uiState.value.header.fullName)
            assertEquals("Lideta", model.uiState.value.header.district)
            assertEquals(2, model.uiState.value.selectedTab)
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun profileUsesAuthenticatedEndpointAndRejectsFailuresAndWrongAccounts() = runTest {
        val session = HeaderSession()
        var body = profileJson()
        var status = HttpStatusCode.OK
        val repository = repository(session, HeaderPreferences()) { status to body }
        assertEquals(ProviderHomeHeader("Remote Name", "Bole", "one"), repository.getProfileHeader("one"))
        status = HttpStatusCode.ServiceUnavailable
        assertFailsWith<IllegalStateException> { repository.getProfileHeader("one") }
        status = HttpStatusCode.NotFound
        assertFailsWith<IllegalStateException> { repository.getProfileHeader("one") }
        status = HttpStatusCode.OK
        body = profileJson(accountId = "other")
        assertFailsWith<IllegalStateException> { repository.getProfileHeader("one") }
        body = profileJson(name = "  ", district = "  ")
        assertEquals(ProviderHomeHeader(accountId = "one"), repository.getProfileHeader("one"))
        session.clearSession()
        assertFailsWith<IllegalStateException> { repository.getProfileHeader("one") }
    }

    @Test fun savedDetailsRemainVisibleDuringLoadingFailureAndRetryWithoutDuplicateRequests() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val saved = ProviderHomeHeader("Saved Name", "Yeka", "one")
        val header = MutableStateFlow(saved)
        var response = CompletableDeferred<ProviderHomeHeader>()
        var calls = 0
        val model = ProviderHomeViewModel(object : ProviderHomeRepository {
            override fun observeHeader() = header
            override suspend fun getProfileHeader(accountId: String): ProviderHomeHeader {
                calls++
                return response.await()
            }
        })
        try {
            runCurrent()
            assertEquals(saved, model.uiState.value.header)
            assertTrue(model.uiState.value.isLoadingProfile)
            model.onEvent(ProviderHomeUiEvent.RetryProfile)
            model.onEvent(ProviderHomeUiEvent.Refresh)
            runCurrent()
            assertEquals(1, calls)
            response.completeExceptionally(IllegalStateException("Offline"))
            runCurrent()
            assertEquals(saved, model.uiState.value.header)
            assertTrue(model.uiState.value.profileLoadFailed)
            assertFalse(model.uiState.value.isLoadingProfile)

            response = CompletableDeferred()
            model.onEvent(ProviderHomeUiEvent.TabSelected(2))
            model.onEvent(ProviderHomeUiEvent.RetryProfile)
            runCurrent()
            assertEquals(2, calls)
            assertTrue(model.uiState.value.isLoadingProfile)
            assertFalse(model.uiState.value.profileLoadFailed)
            val remote = ProviderHomeHeader("Remote Name", "Bole", "one")
            response.complete(remote)
            runCurrent()
            assertEquals(remote, model.uiState.value.header)
            assertEquals(2, model.uiState.value.selectedTab)
            assertFalse(model.uiState.value.isLoadingProfile)

            // A late defaults read must not replace fresh backend details.
            header.value = saved.copy(district = "Lideta")
            runCurrent()
            assertEquals(remote, model.uiState.value.header)
            response = CompletableDeferred()
            model.onEvent(ProviderHomeUiEvent.Refresh)
            runCurrent()
            assertEquals(remote, model.uiState.value.header)
            response.complete(ProviderHomeHeader("  ", null, "one"))
            runCurrent()
            assertEquals(remote, model.uiState.value.header)
            response = CompletableDeferred()
            model.onEvent(ProviderHomeUiEvent.Refresh)
            runCurrent()
            response.completeExceptionally(IllegalStateException("Offline"))
            runCurrent()
            assertEquals(remote, model.uiState.value.header)
            assertTrue(model.uiState.value.profileLoadFailed)

            response = CompletableDeferred()
            model.onEvent(ProviderHomeUiEvent.Refresh)
            runCurrent()
            header.value = saved.copy(fullName = "Newly Saved Name")
            runCurrent()
            assertEquals("Newly Saved Name", model.uiState.value.header.fullName)
            response.complete(remote)
            runCurrent()
            assertEquals("Newly Saved Name", model.uiState.value.header.fullName)
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun accountSwitchAndLogoutDiscardLateResponsesAndKeepNewLoadingState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val header = MutableStateFlow(ProviderHomeHeader("First", "Yeka", "one"))
        val first = CompletableDeferred<ProviderHomeHeader>()
        val second = CompletableDeferred<ProviderHomeHeader>()
        val model = ProviderHomeViewModel(object : ProviderHomeRepository {
            override fun observeHeader() = header
            override suspend fun getProfileHeader(accountId: String) = withContext(NonCancellable) {
                if (accountId == "one") first.await() else second.await()
            }
        })
        try {
            runCurrent()
            header.value = ProviderHomeHeader("Second", null, "two")
            runCurrent()
            assertEquals(header.value, model.uiState.value.header)
            assertTrue(model.uiState.value.isLoadingProfile)
            first.complete(ProviderHomeHeader("Old Remote", "Bole", "one"))
            runCurrent()
            assertEquals(header.value, model.uiState.value.header)
            assertTrue(model.uiState.value.isLoadingProfile)
            assertFalse(model.uiState.value.profileLoadFailed)

            header.value = ProviderHomeHeader()
            runCurrent()
            assertEquals(ProviderHomeHeader(), model.uiState.value.header)
            assertFalse(model.uiState.value.isLoadingProfile)
            second.completeExceptionally(IllegalStateException("Late failure"))
            runCurrent()
            assertEquals(ProviderHomeHeader(), model.uiState.value.header)
            assertFalse(model.uiState.value.profileLoadFailed)
        } finally {
            first.complete(ProviderHomeHeader())
            second.complete(ProviderHomeHeader())
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }
}

private fun profileJson(accountId: String = "one", name: String = " Remote Name ", district: String = " Bole ") =
    """{"accountId":"$accountId","fullName":"$name","experienceYears":3,"skills":[],"serviceArea":"$district","pricingSummary":"","professionalDescription":""}"""

private class HeaderPreferences : ProviderSetupPreferences {
    val reads = mutableListOf<String>()
    var gate: CompletableDeferred<Unit>? = null
    var fail = false
    override suspend fun getDefaults(accountId: String): ProviderSetupDefaults {
        reads += accountId
        gate?.await()
        check(!fail)
        return ProviderSetupDefaults(serviceAreaName = when (accountId) { "one" -> "Yeka"; "two" -> "Lideta"; else -> null })
    }
    override suspend fun saveDefaults(accountId: String, defaults: ProviderSetupDefaults) = Unit
    override suspend fun getExperienceDraft(accountId: String) = ProviderExperienceDraft()
    override suspend fun saveExperienceDraft(accountId: String, draft: ProviderExperienceDraft) = Unit
}

private class HeaderSession : SessionManager {
    override val currentUser = MutableStateFlow<User?>(
        User("one", null, AccountStatus.ACTIVE, setOf(AccountRole.SERVICE_PROVIDER), fullName = "Sara Tefera")
    )
    override suspend fun restoreSession(): AuthSession? = currentUser.value?.let {
        AuthSession("Bearer", "token", "future", "refresh", "future")
    }
    override suspend fun restoreUser() = currentUser.value
    override suspend fun saveSession(user: User, session: AuthSession) { currentUser.value = user }
    override suspend fun getAccessToken() = "token"
    override suspend fun clearSession() { currentUser.value = null }
}
