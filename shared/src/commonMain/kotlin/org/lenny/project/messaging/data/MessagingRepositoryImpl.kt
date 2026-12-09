package org.lenny.project.messaging.data

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import org.lenny.project.providers.domain.repository.ProviderNotFoundException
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
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.messaging.domain.BlockReasonCategory
import org.lenny.project.messaging.domain.ChatMessage
import org.lenny.project.messaging.domain.ChatStreamSignal
import org.lenny.project.messaging.domain.Conversation
import org.lenny.project.messaging.domain.ConversationState
import org.lenny.project.messaging.domain.MessagePage
import org.lenny.project.messaging.domain.MessagingError
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.messaging.domain.OpenConversationParams
import org.lenny.project.messaging.domain.UserBlock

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
            if (conversation.state == ConversationState.CLOSED) continue
            // A newly opened chat is a record, but is not yet an inbox conversation.
            // Propagate lookup errors instead of presenting them as an empty inbox.
            val messages = checked { service.getConversationMessages(conversation.id, 0, 1) }
                .body<PageResponseMessageResponse>()
            if (messages.items.isNotEmpty()) {
                val resolved = resolveCounterpartForInbox(conversation) ?: continue
                visible += resolved
            }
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
        println(
            "[Messaging] openOrGetConversation request: bookingId=${body.bookingId}, " +
                "counterpartAccountId=${body.counterpartAccountId}, proposalId=${body.proposalId}, requestId=${body.requestId}"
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
        body: String,
        clientMessageId: String?
    ): MessagingResult<ChatMessage> = request {
        require(conversationId.isNotBlank())
        val trimmed = body.trim()
        require(trimmed.isNotEmpty())
        checked {
            service.sendConversationMessage(
                conversationId,
                SendMessageRequest(
                    body = trimmed,
                    clientMessageId = clientMessageId?.takeIf { it.isNotBlank() }
                )
            )
        }
            .body<MessageResponse>()
            .toDomain()
    }

    override suspend fun markConversationRead(
        conversationId: String
    ): MessagingResult<Unit> = request {
        require(conversationId.isNotBlank())
        checked { service.markConversationRead(conversationId) }
    }

    override suspend fun closeConversation(
        conversationId: String
    ): MessagingResult<Unit> = request {
        require(conversationId.isNotBlank())
        checked { service.closeConversation(conversationId) }
    }

    override suspend fun blockUser(
        blockedAccountId: String,
        reasonCategory: BlockReasonCategory
    ): MessagingResult<UserBlock> = request {
        require(blockedAccountId.isNotBlank())
        checked {
            service.createBlock(
                BlockUserRequest(
                    blockedAccountId = blockedAccountId,
                    reasonCategory = reasonCategory.name
                )
            )
        }.body<UserBlockResponse>().toDomain()
    }

    override suspend fun unblockUser(
        blockedAccountId: String
    ): MessagingResult<Unit> = request {
        require(blockedAccountId.isNotBlank())
        checked { service.deleteBlock(blockedAccountId) }
    }

    override suspend fun getBlockedUsers(): MessagingResult<List<UserBlock>> = request {
        checked { service.getBlocks() }
            .body<List<UserBlockResponse>>()
            .map { it.toDomain() }
    }

    override fun observeChatStream(): Flow<ChatStreamSignal> = flow {
        var backoffMs = INITIAL_RECONNECT_BACKOFF_MS
        var loggedHandshakeProbe = false
        while (currentCoroutineContext().isActive) {
            val token = session.snapshot()?.session?.accessToken?.takeIf { it.isNotBlank() }
            if (token == null) {
                println("[Messaging] Chat stream waiting for session token; retrying in ${backoffMs}ms")
                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(MAX_RECONNECT_BACKOFF_MS)
                continue
            }
            try {
                println("[Messaging] Connecting chat stream")
                service.connectChatStream(token) {
                    backoffMs = INITIAL_RECONNECT_BACKOFF_MS
                    loggedHandshakeProbe = false
                    println("[Messaging] Chat stream connected")
                    emit(ChatStreamSignal.Connected)
                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            parseChatStreamSignal(frame.readText())?.let { emit(it) }
                        }
                    }
                    val reason = runCatching { closeReason.await() }.getOrNull()
                    println(
                        "[Messaging] Chat stream disconnected: code=${reason?.code} message=${reason?.message}"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("[Messaging] Chat stream error (${e::class.simpleName}): ${e.message}")
                if (!loggedHandshakeProbe) {
                    loggedHandshakeProbe = true
                    runCatching {
                        val probe = service.probeChatStream()
                        val contentType = probe.headers["Content-Type"]
                        val body = probe.bodyAsText().take(500)
                        println(
                            "[Messaging] Chat stream HTTP probe: status=${probe.status.value} contentType=$contentType body=$body"
                        )
                    }.onFailure { probeError ->
                        println("[Messaging] Chat stream HTTP probe failed (${probeError::class.simpleName}): ${probeError.message}")
                    }
                }
            }
            if (!currentCoroutineContext().isActive) break
            println("[Messaging] Reconnecting chat stream in ${backoffMs}ms")
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(MAX_RECONNECT_BACKOFF_MS)
        }
    }

    internal fun parseChatStreamSignal(raw: String): ChatStreamSignal? {
        val obj = runCatching { streamJson.decodeFromString<JsonObject>(raw) }.getOrNull()
        if (obj == null) {
            println("[Messaging] Ignoring non-JSON chat stream frame")
            return null
        }
        val payload = obj.nestedObject("data") ?: obj.nestedObject("payload") ?: obj
        val messageObj = payload.nestedObject("message") ?: obj.nestedObject("message")

        val type = (obj["type"] ?: obj["event"] ?: obj["eventType"])
            ?.jsonPrimitive?.contentOrNull
            ?.trim()
            ?.replace('.', '_')
            ?.replace('-', '_')
            ?.uppercase()

        val conversationId = firstNonBlank(
            obj.stringField("conversationId", "conversation_id"),
            payload.stringField("conversationId", "conversation_id"),
            messageObj?.stringField("conversationId", "conversation_id")
        )
        val accountId = firstNonBlank(
            obj.stringField(
                "blockedAccountId",
                "blocked_account_id",
                "accountId",
                "account_id",
                "userId",
                "user_id"
            ),
            payload.stringField(
                "blockedAccountId",
                "blocked_account_id",
                "accountId",
                "account_id",
                "userId",
                "user_id"
            )
        )

        return when (type) {
            null, "MESSAGE_CREATED" -> {
                val convId = conversationId ?: run {
                    println("[Messaging] Chat stream event type=${type ?: "DEFAULT"} missing conversationId")
                    return null
                }
                val messageId = firstNonBlank(
                    obj.stringField("messageId", "message_id"),
                    payload.stringField("messageId", "message_id"),
                    messageObj?.stringField("id", "messageId", "message_id")
                )
                ChatStreamSignal.MessageCreated(
                    conversationId = convId,
                    messageId = messageId
                )
            }
            "CONVERSATION_CLOSED" -> {
                val convId = conversationId ?: run {
                    println("[Messaging] Chat stream event type=$type missing conversationId")
                    return null
                }
                ChatStreamSignal.ConversationClosed(conversationId = convId)
            }
            "USER_BLOCKED" -> ChatStreamSignal.UserBlocked(
                conversationId = conversationId,
                accountId = accountId
            )
            "USER_UNBLOCKED" -> ChatStreamSignal.UserUnblocked(
                conversationId = conversationId,
                accountId = accountId
            )
            else -> {
                println("[Messaging] Unrecognized chat stream event type=$type")
                null
            }
        }
    }

    private fun JsonObject.nestedObject(key: String): JsonObject? =
        runCatching { this[key]?.jsonObject }.getOrNull()

    private fun JsonObject.stringField(vararg keys: String): String? {
        for (key in keys) {
            val value = runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()
                ?.takeIf { it.isNotBlank() }
            if (value != null) return value
        }
        return null
    }

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }

    private suspend fun resolveCounterpartForInbox(conversation: Conversation): Conversation? {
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
        } catch (_: ProviderNotFoundException) {
            null
        } catch (_: Exception) {
            // A missing/unavailable profile must not hide a valid conversation.
            conversation
        }
    }

    private suspend fun resolveCounterpart(conversation: Conversation): Conversation =
        resolveCounterpartForInbox(conversation) ?: conversation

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
        if (currentUserId.isNullOrBlank()) {
            println("[Messaging] Unauthenticated: no currentUserId")
            throw MessagingHttpFailure(401)
        }
        val response = call()
        if (session.currentUser.value?.id != currentUserId) {
            println("[Messaging] Unauthenticated: session user changed during request")
            throw MessagingHttpFailure(401)
        }
        if (!response.status.isSuccess()) {
            val errorBody = runCatching { response.bodyAsText() }.getOrNull()
            println(
                "[Messaging] HTTP ${response.status.value} for " +
                    "${response.call.request.method.value} ${response.call.request.url.encodedPath}: $errorBody"
            )
            val parsedCode = errorBody?.let { raw ->
                runCatching { streamJson.decodeFromString<MessagingErrorBody>(raw).resolvedCode }.getOrNull()
            }
            throw MessagingHttpFailure(response.status.value, parsedCode)
        }
        return response
    }

    private suspend fun <T> request(block: suspend () -> T): MessagingResult<T> = try {
        MessagingResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: MessagingHttpFailure) {
        println("[Messaging] Request failed with HTTP ${e.statusCode} code=${e.errorCode}")
        MessagingResult.Failure(
            when {
                e.statusCode == 401 -> MessagingError.Unauthenticated
                e.errorCode in setOf("USER_BLOCKED", "BLOCKED", "COUNTERPART_BLOCKED") -> MessagingError.UserBlocked
                e.statusCode == 403 -> MessagingError.Forbidden
                e.statusCode == 404 -> MessagingError.NotFound
                e.errorCode == "CONTACT_INFO_NOT_ALLOWED" || e.statusCode == 422 ->
                    MessagingError.ContactInfoNotAllowed
                e.errorCode == "MESSAGE_IDEMPOTENCY_CONFLICT" || e.statusCode == 409 ->
                    MessagingError.IdempotencyConflict
                else -> MessagingError.Unknown(e.statusCode)
            }
        )
    } catch (e: IllegalArgumentException) {
        println("[Messaging] Request failed: ${e::class.simpleName} - ${e.message}")
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (e: InvalidMessagingResponse) {
        println("[Messaging] Request failed: InvalidMessagingResponse")
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (e: NoTransformationFoundException) {
        println("[Messaging] Request failed: ${e::class.simpleName} - ${e.message}")
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (e: ContentConvertException) {
        println("[Messaging] Request failed: ${e::class.simpleName} - ${e.message}")
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (e: SerializationException) {
        println("[Messaging] Request failed: ${e::class.simpleName} - ${e.message}")
        MessagingResult.Failure(MessagingError.Unknown())
    } catch (e: Exception) {
        println("[Messaging] Request failed (Network): ${e::class.simpleName} - ${e.message}")
        MessagingResult.Failure(MessagingError.Network)
    }
}

private class MessagingHttpFailure(
    val statusCode: Int,
    val errorCode: String? = null
) : RuntimeException()
private class InvalidMessagingResponse : RuntimeException()

private const val CONVERSATIONS_PAGE_SIZE = 20
private const val INITIAL_RECONNECT_BACKOFF_MS = 2_000L
private const val MAX_RECONNECT_BACKOFF_MS = 30_000L
private val streamJson = Json { ignoreUnknownKeys = true }
