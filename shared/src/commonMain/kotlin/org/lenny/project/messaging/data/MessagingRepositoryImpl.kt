package org.lenny.project.messaging.data

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.messaging.domain.ChatMessage
import org.lenny.project.messaging.domain.Conversation
import org.lenny.project.messaging.domain.MessagePage
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.messaging.domain.OpenConversationParams

internal class MessagingRepositoryImpl(
    private val service: Service,
    private val session: SessionManager
) : MessagingRepository {

    override suspend fun loadConversations(): MessagingResult<List<Conversation>> = request {
        val items = mutableListOf<Conversation>()
        var page = 0
        do {
            val response = checked { service.getConversations(page, CONVERSATIONS_PAGE_SIZE) }
                .body<PageResponseConversationResponse>()
            if (response.page != page || (response.hasNext && response.items.isEmpty())) {
                throw InvalidMessagingResponse()
            }
            items += response.items.map { it.toDomain() }
            page++
        } while (response.hasNext)
        items.distinctBy { it.id }.sortedByDescending { it.lastActivityAt }
    }

    override suspend fun openOrGetConversation(
        params: OpenConversationParams
    ): MessagingResult<Conversation> = request {
        val body = CreateConversationRequest(
            bookingId = params.bookingId?.takeIf { it.isNotBlank() },
            counterpartAccountId = params.counterpartAccountId?.takeIf { it.isNotBlank() },
            proposalId = params.proposalId?.takeIf { it.isNotBlank() },
            requestId = params.requestId?.takeIf { it.isNotBlank() }
        )
        checked { service.createOrGetConversation(body) }
            .body<ConversationResponse>()
            .toDomain()
    }

    override suspend fun getConversation(
        conversationId: String
    ): MessagingResult<Conversation> = request {
        require(conversationId.isNotBlank())
        checked { service.getConversation(conversationId) }
            .body<ConversationResponse>()
            .toDomain()
    }

    override suspend fun loadMessages(
        conversationId: String,
        page: Int,
        size: Int
    ): MessagingResult<MessagePage> = request {
        require(conversationId.isNotBlank())
        val response = checked { service.getConversationMessages(conversationId, page, size) }
            .body<PageResponseMessageResponse>()
        MessagePage(
            items = response.items.map { it.toDomain() },
            page = response.page,
            hasNext = response.hasNext
        )
    }

    override suspend fun sendMessage(
        conversationId: String,
        body: String
    ): MessagingResult<ChatMessage> = request {
        require(conversationId.isNotBlank())
        val trimmed = body.trim()
        require(trimmed.isNotEmpty())
        checked { service.sendConversationMessage(conversationId, SendMessageRequest(trimmed)) }
            .body<MessageResponse>()
            .toDomain()
    }

    override suspend fun markConversationRead(
        conversationId: String
    ): MessagingResult<Unit> = request {
        require(conversationId.isNotBlank())
        checked { service.markConversationRead(conversationId) }
    }

    private suspend fun checked(call: suspend () -> HttpResponse): HttpResponse {
        val currentUserId = session.currentUser.value?.id
        if (currentUserId.isNullOrBlank()) throw MessagingHttpFailure(401)
        val response = call()
        if (session.currentUser.value?.id != currentUserId) throw MessagingHttpFailure(401)
        if (!response.status.isSuccess()) throw MessagingHttpFailure(response.status.value)
        return response
    }

    private suspend fun <T> request(block: suspend () -> T): MessagingResult<T> = try {
        MessagingResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: MessagingHttpFailure) {
        MessagingResult.Failure(
            when (e.statusCode) {
                401 -> MessagingError.Unauthenticated
                403 -> MessagingError.Forbidden
                404 -> MessagingError.NotFound
                else -> MessagingError.Unknown(e.statusCode)
            }
        )
    } catch (_: IllegalArgumentException) {
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (_: InvalidMessagingResponse) {
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (_: NoTransformationFoundException) {
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (_: ContentConvertException) {
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (_: SerializationException) {
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (_: Exception) {
        MessagingResult.Failure(MessagingError.Network)
    }
}

private class MessagingHttpFailure(val statusCode: Int) : RuntimeException()
private class InvalidMessagingResponse : RuntimeException()

private const val CONVERSATIONS_PAGE_SIZE = 20
