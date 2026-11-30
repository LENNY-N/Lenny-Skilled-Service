package org.lenny.project.messaging.data

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.customers.domain.ProviderCustomersRepository
import org.lenny.project.customers.domain.CustomerProfileTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.firstOrNull
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.domain.model.JobsRole
import kotlinx.coroutines.isActive
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.messaging.domain.ChatMessage
import org.lenny.project.messaging.domain.ChatStreamSignal
import org.lenny.project.messaging.domain.Conversation
import org.lenny.project.messaging.domain.MessagePage
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.messaging.domain.OpenConversationParams

internal class MessagingRepositoryImpl(
    private val service: Service,
    private val session: SessionManager,
    private val providers: ProvidersRepository,
    private val customers: ProviderCustomersRepository,
    private val jobs: JobsRepository? = null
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
        val visible = mutableListOf<Conversation>()
        for (conversation in items.distinctBy { it.id }) {
            // A newly opened chat is a record, but is not yet an inbox conversation.
            // Propagate lookup errors instead of presenting them as an empty inbox.
            val messages = checked { service.getConversationMessages(conversation.id, 0, 1) }
                .body<PageResponseMessageResponse>()
            if (messages.items.isNotEmpty()) visible += resolveCounterpart(conversation)
        }
        visible.sortedByDescending { it.lastActivityAt }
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
        resolveCounterpart(
            checked { service.createOrGetConversation(body) }.body<ConversationResponse>().toDomain()
        )
    }

    override suspend fun getConversation(
        conversationId: String
    ): MessagingResult<Conversation> = request {
        require(conversationId.isNotBlank())
        resolveCounterpart(
            checked { service.getConversation(conversationId) }.body<ConversationResponse>().toDomain()
        )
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

    override fun observeChatStream(): Flow<ChatStreamSignal> = flow {
        var backoffMs = INITIAL_RECONNECT_BACKOFF_MS
        while (currentCoroutineContext().isActive) {
            val token = session.snapshot()?.session?.accessToken?.takeIf { it.isNotBlank() }
            if (token == null) {
                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(MAX_RECONNECT_BACKOFF_MS)
                continue
            }
            try {
                service.connectChatStream(token) {
                    backoffMs = INITIAL_RECONNECT_BACKOFF_MS
                    emit(ChatStreamSignal.Connected)
                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            parseChatStreamSignal(frame.readText())?.let { emit(it) }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Reconnect with exponential backoff; callers catch up via REST on Connected.
            }
            if (!currentCoroutineContext().isActive) break
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(MAX_RECONNECT_BACKOFF_MS)
        }
    }

    private fun parseChatStreamSignal(raw: String): ChatStreamSignal? {
        val obj = runCatching { streamJson.decodeFromString<JsonObject>(raw) }.getOrNull() ?: return null
        val type = (obj["type"] ?: obj["event"] ?: obj["eventType"])
            ?.jsonPrimitive?.contentOrNull
            ?.uppercase()
        if (type != null && type != "MESSAGE_CREATED") return null
        val conversationId = (obj["conversationId"] ?: obj["conversation_id"])
            ?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val messageId = (obj["messageId"] ?: obj["message_id"])
            ?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
        return ChatStreamSignal.MessageCreated(
            conversationId = conversationId,
            messageId = messageId
        )
    }

    private suspend fun resolveCounterpart(conversation: Conversation): Conversation {
        return try {
            if (session.currentUser.value?.id == conversation.customerId) {
                val provider = providers.getProvider(conversation.providerId).getOrThrow()
                conversation.copy(
                    counterpartName = provider.name.takeIf { provider.hasPublicName && it.isNotBlank() },
                    counterpartPhotoUrl = provider.profilePhotoUrl,
                    counterpartPhotoPath = provider.profilePhotoPath
                )
            } else {
                resolveCustomer(conversation)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // A missing/unavailable profile must not hide a valid conversation.
            conversation
        }
    }

    private suspend fun resolveCustomer(conversation: Conversation): Conversation {
        val booking = conversation.bookingId?.takeIf(String::isNotBlank)?.let { id ->
            optionalLookup { jobs?.getProviderBooking(id) }
        }?.takeIf { it.customerId == conversation.customerId }
        val requestId = conversation.requestId?.takeIf(String::isNotBlank)
            ?: booking?.id?.takeIf(String::isNotBlank)
        val request = booking ?: optionalLookup {
            jobs?.observeJobs(JobsRole.PROVIDER, session.currentUser.value?.id.orEmpty())
                ?.firstOrNull()?.firstOrNull {
                    it.customerId == conversation.customerId && (requestId == null || it.id == requestId)
                }
        }
        val fallback = conversation.copy(
            counterpartName = conversation.counterpartName
                ?: request?.customerName?.trim()?.takeIf(String::isNotBlank)
        )
        val resolvedRequestId = requestId ?: request?.id?.takeIf(String::isNotBlank) ?: return fallback
        val target = CustomerProfileTarget(resolvedRequestId, request?.invitationId)
        val customer = optionalLookup { customers.getProfile(target) } ?: return fallback
        if (customer.id != conversation.customerId) return fallback
        val photoPath = if (customer.hasPhoto) {
            val invitationId = target.invitationId
            if (invitationId != null) "/api/v1/providers/me/invitations/$invitationId/customer/profile-photo"
            else "/api/v1/providers/me/jobs/$resolvedRequestId/customer/profile-photo"
        } else null
        return fallback.copy(
            counterpartName = customer.fullName.trim().takeIf(String::isNotBlank) ?: fallback.counterpartName,
            counterpartPhotoUrl = customer.profilePhotoUrl,
            counterpartPhotoPath = photoPath
        )
    }

    private suspend fun <T> optionalLookup(block: suspend () -> T): T? = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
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
private const val INITIAL_RECONNECT_BACKOFF_MS = 2_000L
private const val MAX_RECONNECT_BACKOFF_MS = 30_000L
private val streamJson = Json { ignoreUnknownKeys = true }
