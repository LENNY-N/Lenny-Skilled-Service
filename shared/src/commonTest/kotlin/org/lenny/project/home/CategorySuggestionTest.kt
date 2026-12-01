package org.lenny.project.home

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.core.db.CategoryEntity
import org.lenny.project.home.data.repository.CategorySuggestionRepositoryImpl
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.*
import org.lenny.project.home.presentation.describeissue.*
import org.lenny.project.language.domain.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class CategorySuggestionTest {
    @Test fun localNoSuggestionKeepsManualSelectionAvailable() = runTest {
        val client = client { request ->
            assertEquals("/api/v1/customers/me/category-suggestions/local", request.url.encodedPath)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            """{"status":"no_suggestion","advisory":true,"suggestedCategoryId":null,"name":null}"""
        }
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = CategorySuggestionRepositoryImpl(Service(client, SuggestionSession()), SuggestionLanguage())
        val result = repository.suggest("An unusual service request.")
        assertEquals(CategorySuggestionResult.NoSuggestion, result)
        val model = DescribeIssueViewModel(CategorySuggestionRepository { result })
        val effects = mutableListOf<DescribeIssueEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
        try {
            model.onEvent(DescribeIssueUiEvent.DescriptionChanged("An unusual service request."))
            model.onEvent(DescribeIssueUiEvent.Suggest)
            runCurrent()
            assertEquals(DescribeIssueError.NO_SUGGESTION, model.uiState.value.error)
            assertFalse(model.uiState.value.isLoading)
            assertTrue(effects.isEmpty())
            model.onEvent(DescribeIssueUiEvent.ChooseManually)
            runCurrent()
            assertEquals(listOf<DescribeIssueEffect>(DescribeIssueEffect.OpenDetails("An unusual service request.", null)), effects)
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
            client.close()
        }
    }

    @Test fun unavailableBackendErrorReachesUiAndClearsWhenEditing() = runTest {
        val client = client(HttpStatusCode.ServiceUnavailable) { """{"code":"AI_SUGGESTION_UNAVAILABLE"}""" }
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = CategorySuggestionRepositoryImpl(Service(client, SuggestionSession()), SuggestionLanguage())
        val result = repository.suggest("The sink is leaking.")
        assertEquals(CategorySuggestionResult.Unavailable, result)
        val model = DescribeIssueViewModel(CategorySuggestionRepository { result })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        try {
            model.onEvent(DescribeIssueUiEvent.DescriptionChanged("The sink is leaking."))
            model.onEvent(DescribeIssueUiEvent.Suggest)
            advanceUntilIdle()
            assertEquals(DescribeIssueError.UNAVAILABLE, model.uiState.value.error)
            assertFalse(model.uiState.value.isLoading)
            model.onEvent(DescribeIssueUiEvent.DescriptionChanged("The sink is still leaking."))
            runCurrent()
            assertNull(model.uiState.value.error)
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
            client.close()
        }
    }

    @Test fun diagnosticsIdentifyHttpDecodingAndSubcategoryFailuresWithoutLoggingBodies() = runTest {
        val input = "My private kitchen sink description."
        val childCatalogue = """[{"id":"root","name":{"en":"Root","am":"Root"},"active":true,"subcategories":[{"id":"plumbing","parentId":"root","name":{"en":"Child","am":"Child"},"active":true,"subcategories":[]}]}]"""
        for ((status, suggestion, expected) in listOf(
            Triple(HttpStatusCode.ServiceUnavailable, """{"code":"AI_UNAVAILABLE","message":"$input","accessToken":"secret-value"}""", "code=AI_UNAVAILABLE"),
            Triple(HttpStatusCode.OK, "{}", "phase=decode_suggestion"),
            Triple(HttpStatusCode.OK, suggestionJson, "result=subcategory_not_supported")
        )) {
            val logs = mutableListOf<String>()
            val httpClient = client(status) { request ->
                if (request.url.encodedPath.endsWith("category-suggestions/local")) suggestion else childCatalogue
            }
            try {
                val repository = CategorySuggestionRepositoryImpl(
                    Service(httpClient, SuggestionSession()), SuggestionLanguage(), log = { logs.add(it); Unit }
                )
                assertEquals(CategorySuggestionResult.Failure, repository.suggest(input))
                val output = logs.joinToString("\n")
                assertTrue(output.contains(expected), output)
                assertFalse(output.contains(input))
                assertFalse(output.contains("secret-value"))
                assertFalse(output.contains("Bearer"))
                if (status != HttpStatusCode.OK) assertTrue(output.contains("status=503"))
            } finally {
                httpClient.close()
            }
        }
    }

    @Test fun authenticatedRequestMapsAnActiveCategoryInTheSelectedLanguage() = runTest {
        val paths = mutableListOf<String>()
        val client = client { request ->
            paths += request.url.encodedPath
            if (request.url.encodedPath.endsWith("category-suggestions/local")) {
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
                val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                assertEquals("The kitchen sink is leaking.", body.getValue("description").jsonPrimitive.content)
                suggestionJson
            } else {
                assertEquals("/api/v1/categories", request.url.encodedPath)
                categoriesJson
            }
        }
        try {
            val catalogue = SuggestionCatalogue()
            val repository = CategorySuggestionRepositoryImpl(Service(client, SuggestionSession()), SuggestionLanguage(), catalogue)
            val result = assertIs<CategorySuggestionResult.Success>(repository.suggest("  The kitchen sink is leaking.  "))
            assertEquals("plumbing", result.category.id)
            assertEquals("ቧንቧ", result.category.name)
            assertEquals("plumbing", catalogue.rows.value.single().id)
            assertEquals(listOf("/api/v1/customers/me/category-suggestions/local", "/api/v1/categories"), paths)
        } finally { client.close() }
    }

    @Test fun rejectsInactiveMissingAndMalformedSuggestionsAndHttpFailures() = runTest {
        for ((suggestion, catalogue, status) in listOf(
            Triple(suggestionJson, categoriesJson.replace("true", "false"), HttpStatusCode.OK),
            Triple(suggestionJson, "[]", HttpStatusCode.OK),
            Triple("{}", categoriesJson, HttpStatusCode.OK),
            Triple(suggestionJson, categoriesJson, HttpStatusCode.ServiceUnavailable)
        )) {
            val client = client(status) { request ->
                if (request.url.encodedPath.endsWith("category-suggestions/local")) suggestion else catalogue
            }
            try {
                val repository = CategorySuggestionRepositoryImpl(Service(client, SuggestionSession()), SuggestionLanguage())
                assertEquals(CategorySuggestionResult.Failure, repository.suggest("The kitchen sink is leaking."))
            } finally { client.close() }
        }
    }

    @Test fun invalidInputDoesNotSendRequestsAndCancellationPropagates() = runTest {
        val client = client { error("Unexpected network call") }
        try {
            val repository = CategorySuggestionRepositoryImpl(Service(client, SuggestionSession()), SuggestionLanguage())
            assertEquals(CategorySuggestionResult.Failure, repository.suggest("short"))
            assertEquals(CategorySuggestionResult.Failure, repository.suggest("x".repeat(4001)))
        } finally { client.close() }
        val cancellingClient = client { throw CancellationException("Cancelled") }
        try {
            val repository = CategorySuggestionRepositoryImpl(Service(cancellingClient, SuggestionSession()), SuggestionLanguage())
            assertFailsWith<CancellationException> { repository.suggest("The kitchen sink is leaking.") }
        } finally { cancellingClient.close() }
    }

    @Test fun mviPreventsDuplicatesKeepsFailureAndRetriesWithOneNavigationEffect() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var calls = 0
        val gate = CompletableDeferred<Unit>()
        val category = HomeCategory("plumbing", "Plumbing")
        val model = DescribeIssueViewModel(CategorySuggestionRepository {
            calls++
            gate.await()
            if (calls == 1) CategorySuggestionResult.Failure else CategorySuggestionResult.Success(category)
        })
        val effects = mutableListOf<DescribeIssueEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
        try {
            model.onEvent(DescribeIssueUiEvent.DescriptionChanged("The sink is leaking."))
            model.onEvent(DescribeIssueUiEvent.Suggest)
            model.onEvent(DescribeIssueUiEvent.Suggest)
            runCurrent()
            assertEquals(1, calls)
            assertTrue(model.uiState.value.isLoading)
            gate.complete(Unit)
            runCurrent()
            assertTrue(model.uiState.value.hasError)
            assertFalse(model.uiState.value.isLoading)
            assertTrue(effects.isEmpty())
            model.onEvent(DescribeIssueUiEvent.Suggest)
            runCurrent()
            assertEquals(2, calls)
            assertEquals(listOf<DescribeIssueEffect>(DescribeIssueEffect.OpenDetails("The sink is leaking.", category)), effects)
            assertFalse(model.uiState.value.hasError)
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun editingAndLeavingDiscardLateResultsAndManualSelectionPreservesDescription() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val gates = listOf(CompletableDeferred<Unit>(), CompletableDeferred<Unit>())
        var calls = 0
        val model = DescribeIssueViewModel(CategorySuggestionRepository {
            val gate = gates[calls++]
            withContext(NonCancellable) { gate.await() }
            CategorySuggestionResult.Success(HomeCategory("old", "Old category"))
        })
        val effects = mutableListOf<DescribeIssueEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
        try {
            model.onEvent(DescribeIssueUiEvent.DescriptionChanged("The sink is leaking."))
            model.onEvent(DescribeIssueUiEvent.Suggest)
            runCurrent()
            model.onEvent(DescribeIssueUiEvent.DescriptionChanged("A new description."))
            gates[0].complete(Unit)
            runCurrent()
            assertTrue(effects.isEmpty())
            assertFalse(model.uiState.value.isLoading)
            model.onEvent(DescribeIssueUiEvent.Suggest)
            runCurrent()
            model.onEvent(DescribeIssueUiEvent.Cancel)
            gates[1].complete(Unit)
            runCurrent()
            assertTrue(effects.isEmpty())
            model.onEvent(DescribeIssueUiEvent.ChooseManually)
            runCurrent()
            assertEquals(listOf<DescribeIssueEffect>(DescribeIssueEffect.OpenDetails("A new description.", null)), effects)
        } finally {
            gates.forEach { it.complete(Unit) }
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private fun client(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: suspend (io.ktor.client.request.HttpRequestData) -> String
    ) = HttpClient(MockEngine { request ->
        respond(body(request), status, headersOf(HttpHeaders.ContentType, "application/json"))
    }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }

    private val suggestionJson = """{"status":"suggested","suggestedCategoryId":"plumbing","name":{"en":"Plumbing","am":"ቧንቧ"},"advisory":true}"""
    private val categoriesJson = """[{"id":"plumbing","name":{"en":"Plumbing","am":"ቧንቧ"},"active":true,"subcategories":[]}]"""
}

private class SuggestionCatalogue : CategoryDao {
    val rows = MutableStateFlow<List<CategoryEntity>>(emptyList())
    override fun observeAll() = rows
    override suspend fun getAll() = rows.value
    override suspend fun upsertAll(categories: List<CategoryEntity>) { rows.value = categories }
    override suspend fun deleteAll() { rows.value = emptyList() }
}

private class SuggestionLanguage : AppLanguageRepository {
    override val state = MutableStateFlow(AppLanguageState(language = AppLanguage.AMHARIC))
    override suspend fun activate(accountId: String?) = Unit
    override suspend fun refresh() = Unit
    override suspend fun select(language: AppLanguage) = true
    override suspend fun acceptConfirmedPreference(accountId: String, code: String, expectedState: AppLanguageState?) = Unit
}

private class SuggestionSession : SessionManager {
    override val currentUser = MutableStateFlow<User?>(
        User("customer", null, AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER), fullName = "Customer")
    )
    override suspend fun restoreSession() = AuthSession("Bearer", "token", "future", "refresh", "future")
    override suspend fun restoreUser() = currentUser.value
    override suspend fun saveSession(user: User, session: AuthSession) { currentUser.value = user }
    override suspend fun getAccessToken() = "token"
    override suspend fun clearSession() { currentUser.value = null }
}
