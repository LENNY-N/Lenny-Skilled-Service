package org.lenny.project.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.authProviders
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.plugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.util.AttributeKey
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.core.session.SessionSnapshot
import org.lenny.project.auth.data.dto.LoginResponse
import org.lenny.project.auth.data.dto.RefreshRequest
import org.lenny.project.auth.domain.model.AuthSession

private val RequiresSession = AttributeKey<Unit>("Lenny.RequiresSession")
private val SessionAuthInstalled = AttributeKey<Unit>("Lenny.SessionAuthInstalled")

/** Marks a backend service request; public requests never receive credentials. */
internal fun HttpRequestBuilder.requireSession() {
    attributes.put(RequiresSession, Unit)
}

internal fun HttpClient.withSessionBearerAuth(
    sessionManager: SessionManager,
    refreshEndpoint: String = Routes.REFRESH
): HttpClient {
    if (attributes.contains(SessionAuthInstalled)) return this
    val tracker = SessionTokenTracker()
    val configured = config {
        install(Auth) {
            reAuthorizeOnResponse { response ->
                response.status == HttpStatusCode.Unauthorized &&
                    response.call.request.attributes.contains(RequiresSession)
            }
            bearer {
                nonCancellableRefresh = true
                sendWithoutRequest { request ->
                    request.attributes.contains(RequiresSession)
                }
                loadTokens {
                    val snapshot = sessionManager.snapshot() ?: return@loadTokens null
                    tracker.record(snapshot)
                    println(">>> POSTMAN ACCESS TOKEN: Bearer ${snapshot.session.accessToken}")
                    println(">>> REFRESH TOKEN: ${snapshot.session.refreshToken}")
                    BearerTokens(
                        accessToken = snapshot.session.accessToken,
                        refreshToken = snapshot.session.refreshToken
                    )
                }

                refreshTokens {
                    if (!response.call.request.attributes.contains(RequiresSession)) {
                        return@refreshTokens null
                    }
                    val current = sessionManager.snapshot() ?: return@refreshTokens null
                    val staleAccessToken = oldTokens?.accessToken
                    // If another thread or previous refresh already updated the tokens:
                    if (staleAccessToken != null && current.session.accessToken != staleAccessToken) {
                        tracker.record(current)
                        return@refreshTokens BearerTokens(
                            accessToken = current.session.accessToken,
                            refreshToken = current.session.refreshToken
                        )
                    }

                    // markAsRefreshTokenRequest() is a member extension function of RefreshTokensParams (this scope).
                    // It instructs Ktor's BearerAuthProvider not to intercept this call recursively.
                    val refreshResponse = client.post(refreshEndpoint) {
                        markAsRefreshTokenRequest()
                        contentType(ContentType.Application.Json)
                        setBody(RefreshRequest(current.session.refreshToken))
                    }

                    if (refreshResponse.status == HttpStatusCode.Unauthorized ||
                        refreshResponse.status == HttpStatusCode.Forbidden
                    ) {
                        sessionManager.clearIfCurrent(current)
                        return@refreshTokens null
                    }
                    if (refreshResponse.status != HttpStatusCode.OK) {
                        throw IOException("Session refresh temporarily unavailable: ${refreshResponse.status}")
                    }

                    val result = refreshResponse.body<LoginResponse>()
                    val user = result.user.toDomain()
                    check(user.id == current.user.id) { "Refreshed account mismatch" }
                    check(result.accessToken.isNotBlank() && result.refreshToken.isNotBlank()) {
                        "Invalid refreshed session tokens"
                    }
                    println(">>> NEW REFRESHED ACCESS TOKEN: ${result.accessToken}")
                    val session = AuthSession(
                        result.tokenType,
                        result.accessToken,
                        result.accessTokenExpiresAt,
                        result.refreshToken,
                        result.refreshTokenExpiresAt
                    )
                    if (!sessionManager.replaceIfCurrent(current, user, session)) {
                        return@refreshTokens null
                    }
                    val updated = sessionManager.snapshot()
                    if (updated != null) tracker.record(updated)
                    BearerTokens(
                        accessToken = session.accessToken,
                        refreshToken = session.refreshToken
                    )
                }
            }
        }
    }
    configured.attributes.put(SessionAuthInstalled, Unit)
    configured.plugin(HttpSend).intercept { request ->
        if (request.attributes.contains(RequiresSession)) {
            val current = sessionManager.snapshot() ?: error("No authenticated session")
            if (tracker.needsReset(current)) {
                configured.authProviders
                    .filterIsInstance<BearerAuthProvider>()
                    .forEach { it.clearToken() }
            }
        }
        execute(request)
    }
    return configured
}

private class SessionTokenTracker {
    private val mutex = Mutex()
    private var lastRevision: Long? = null
    private var lastUserId: String? = null
    private var lastAccessToken: String? = null

    suspend fun record(snapshot: SessionSnapshot) {
        mutex.withLock {
            lastRevision = snapshot.revision
            lastUserId = snapshot.user.id
            lastAccessToken = snapshot.session.accessToken
        }
    }

    suspend fun needsReset(snapshot: SessionSnapshot): Boolean = mutex.withLock {
        lastAccessToken != null && (
            lastRevision != snapshot.revision ||
                lastUserId != snapshot.user.id ||
                lastAccessToken != snapshot.session.accessToken
            )
    }
}
