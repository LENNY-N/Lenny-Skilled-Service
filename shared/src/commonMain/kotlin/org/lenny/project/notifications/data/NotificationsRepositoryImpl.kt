package org.lenny.project.notifications.data

import io.ktor.client.call.body
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.notifications.domain.*

internal class NotificationsRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val accountId: String
) : NotificationsRepository {
    override suspend fun load(unreadOnly: Boolean): NotificationsResult<List<InboxNotification>> = request {
        val items = mutableListOf<InboxNotification>()
        var page = 0
        do {
            val response = checked { service.getNotifications(unreadOnly, page, PAGE_SIZE) }
                .body<NotificationPageResponse>()
            if (response.page != page || (response.hasNext && response.items.isEmpty())) {
                throw InvalidNotificationResponse()
            }
            items += response.items.map { it.toDomain() }
            page++
        } while (response.hasNext)
        items.distinctBy { it.id }.sortedByDescending { it.createdAt }
    }

    override suspend fun markRead(id: String): NotificationsResult<InboxNotification> = request {
        require(id.isNotBlank())
        val result = checked { service.markNotificationRead(id) }.body<NotificationResponse>().toDomain()
        if (result.id != id || !result.isRead) throw InvalidNotificationResponse()
        result
    }

    override suspend fun markAllRead(): NotificationsResult<Unit> = request<Unit> {
        // The endpoint returns a count map; no per-notification payload is needed.
        checked { service.markAllNotificationsRead() }
    }

    private suspend fun checked(call: suspend () -> HttpResponse): HttpResponse {
        checkAccount()
        val response = call()
        checkAccount()
        if (!response.status.isSuccess()) throw NotificationHttpFailure(response.status.value)
        return response
    }

    private fun checkAccount() {
        if (accountId.isBlank() || session.currentUser.value?.id != accountId) {
            throw NotificationHttpFailure(401)
        }
    }

    private suspend fun <T> request(block: suspend () -> T): NotificationsResult<T> = try {
        val value = block()
        checkAccount()
        NotificationsResult.Success(value)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: NotificationHttpFailure) {
        NotificationsResult.Failure(when (failure.status) {
            401 -> NotificationsFailure.UNAUTHENTICATED
            403 -> NotificationsFailure.FORBIDDEN
            else -> NotificationsFailure.SERVER
        })
    } catch (_: SerializationException) {
        NotificationsResult.Failure(NotificationsFailure.INVALID_RESPONSE)
    } catch (_: ContentConvertException) {
        NotificationsResult.Failure(NotificationsFailure.INVALID_RESPONSE)
    } catch (_: NoTransformationFoundException) {
        NotificationsResult.Failure(NotificationsFailure.INVALID_RESPONSE)
    } catch (_: IllegalArgumentException) {
        NotificationsResult.Failure(NotificationsFailure.INVALID_RESPONSE)
    } catch (_: InvalidNotificationResponse) {
        NotificationsResult.Failure(NotificationsFailure.INVALID_RESPONSE)
    } catch (_: Exception) {
        NotificationsResult.Failure(NotificationsFailure.NETWORK)
    }

    private class NotificationHttpFailure(val status: Int) : Exception()
    private class InvalidNotificationResponse : Exception()

    private companion object { const val PAGE_SIZE = 20 }
}
