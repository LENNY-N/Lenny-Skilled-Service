package org.lenny.project.notifications

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.domain.model.*
import org.lenny.project.notifications.data.NotificationsRepositoryImpl
import org.lenny.project.notifications.domain.*
import kotlin.test.*

class NotificationsApiTest {
    @Test fun paginatedInboxSendsBearerAndFilterAndPreservesServerContent() = runTest {
        val pages = mutableListOf<Int>()
        val session = NotificationSession()
        val client = client { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/me/notifications", request.url.encodedPath)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            assertEquals("true", request.url.parameters["unreadOnly"])
            assertEquals("20", request.url.parameters["size"])
            val page = request.url.parameters["page"]!!.toInt()
            pages += page
            respond(pageJson(page, page == 0, notificationJson(if (page == 0) "one" else "two")), headers = jsonHeaders)
        }
        try {
            val repository = NotificationsRepositoryImpl(Service(client, session), session, "account")
            val items = assertIs<NotificationsResult.Success<List<InboxNotification>>>(repository.load(true)).value
            assertEquals(listOf(0, 1), pages)
            assertEquals(2, items.size)
            assertEquals("Server title", items.first().title)
            assertEquals("Server message", items.first().message)
            assertEquals("FUTURE_EVENT", items.first().type)
            assertEquals("request", items.first().relatedEntityType)
            assertEquals("related-id", items.first().relatedEntityId)
            assertFalse(items.first().isRead)
        } finally { client.close() }
    }

    @Test fun readPostsReturnAuthoritativeReadStatusAndReadAllAcceptsCountResponse() = runTest {
        val calls = mutableListOf<String>()
        val session = NotificationSession()
        val client = client { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            calls += request.url.encodedPath
            if (request.url.encodedPath.endsWith("read-all")) respond("""{"updated":4}""", headers = jsonHeaders)
            else respond(notificationJson("one", readAt = "\"2026-11-26T12:05:00Z\""), headers = jsonHeaders)
        }
        try {
            val repository = NotificationsRepositoryImpl(Service(client, session), session, "account")
            val read = assertIs<NotificationsResult.Success<InboxNotification>>(repository.markRead("one")).value
            assertTrue(read.isRead)
            assertIs<NotificationsResult.Success<Unit>>(repository.markAllRead())
            assertEquals(listOf("/api/v1/me/notifications/one/read", "/api/v1/me/notifications/read-all"), calls)
        } finally { client.close() }
    }

    @Test fun httpAndMalformedResponsesReturnTypedFailures() = runTest {
        var mode = "forbidden"
        val session = NotificationSession()
        val client = client {
            when (mode) {
                "forbidden" -> respond("{}", HttpStatusCode.Forbidden, jsonHeaders)
                "server" -> respond("{}", HttpStatusCode.InternalServerError, jsonHeaders)
                "timestamp" -> respond(pageJson(0, false, notificationJson("one").replace("2026-11-26T12:00:00Z", "invalid")), headers = jsonHeaders)
                "empty-page" -> respond(pageJson(0, true, ""), headers = jsonHeaders)
                else -> respond("{}", headers = jsonHeaders)
            }
        }
        try {
            val repository = NotificationsRepositoryImpl(Service(client, session), session, "account")
            assertEquals(NotificationsResult.Failure(NotificationsFailure.FORBIDDEN), repository.load())
            mode = "server"
            assertEquals(NotificationsResult.Failure(NotificationsFailure.SERVER), repository.markAllRead())
            for (invalid in listOf("timestamp", "empty-page", "missing-fields")) {
                mode = invalid
                assertEquals(NotificationsResult.Failure(NotificationsFailure.INVALID_RESPONSE), repository.load(), invalid)
            }
        } finally { client.close() }
    }

    @Test fun rejectsReadsWithoutTheOwningAccountAndDiscardsAnInFlightAccountChange() = runTest {
        val requested = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var calls = 0
        val session = NotificationSession()
        val client = client {
            calls++
            requested.complete(Unit)
            finish.await()
            respond(pageJson(0, false, notificationJson("one")), headers = jsonHeaders)
        }
        try {
            val repository = NotificationsRepositoryImpl(Service(client, session), session, "account")
            val inFlight = async { repository.load() }
            requested.await()
            session.currentUser.value = session.currentUser.value!!.copy(id = "another-account")
            finish.complete(Unit)
            assertEquals(NotificationsResult.Failure(NotificationsFailure.UNAUTHENTICATED), inFlight.await())
            assertEquals(NotificationsResult.Failure(NotificationsFailure.UNAUTHENTICATED), repository.markAllRead())
            assertEquals(1, calls)
        } finally { client.close() }
    }

    @Test fun aReadResponseMustConfirmTheRequestedNotification() = runTest {
        val session = NotificationSession()
        val client = client { respond(notificationJson("different", readAt = "\"2026-11-26T12:05:00Z\""), headers = jsonHeaders) }
        try {
            val repository = NotificationsRepositoryImpl(Service(client, session), session, "account")
            assertEquals(NotificationsResult.Failure(NotificationsFailure.INVALID_RESPONSE), repository.markRead("one"))
        } finally { client.close() }
    }

    private fun client(handler: suspend io.ktor.client.engine.mock.MockRequestHandleScope.(io.ktor.client.request.HttpRequestData) -> io.ktor.client.request.HttpResponseData): HttpClient =
        HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }

    private fun notificationJson(id: String, readAt: String = "null") =
        """{"id":"$id","type":"FUTURE_EVENT","title":"Server title","message":"Server message","createdAt":"2026-11-26T12:00:00Z","readAt":$readAt,"relatedEntityId":"related-id","relatedEntityType":"request"}"""

    private fun pageJson(page: Int, hasNext: Boolean, items: String) =
        """{"items":[$items],"hasNext":$hasNext,"page":$page,"size":20,"totalItems":2,"totalPages":2}"""

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
}

private class NotificationSession : SessionManager {
    override val currentUser = MutableStateFlow<User?>(User("account", null, AccountStatus.ACTIVE, setOf(AccountRole.CUSTOMER)))
    private var tokens: AuthSession? = AuthSession("Bearer", "token", "2099-01-01T00:00:00Z", "refresh", "2099-01-02T00:00:00Z")
    override suspend fun restoreSession(): AuthSession? = tokens
    override suspend fun restoreUser(): User? = currentUser.value
    override suspend fun saveSession(user: User, session: AuthSession) { currentUser.value = user; tokens = session }
    override suspend fun getAccessToken(): String = tokens?.accessToken.orEmpty()
    override suspend fun clearSession() { currentUser.value = null; tokens = null }
}
