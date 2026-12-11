package org.lenny.project.messaging

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.customers.data.ProviderCustomersRepositoryImpl
import org.lenny.project.messaging.data.MessagingRepositoryImpl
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
import org.lenny.project.messaging.presentation.ChatLaunchArgs
import org.lenny.project.messaging.presentation.ChatUiEvent
import org.lenny.project.messaging.presentation.ChatViewModel
import org.lenny.project.messaging.presentation.MessageDeliveryStatus
import org.lenny.project.profile.ProfileSession
import org.lenny.project.providers.data.repository.ProvidersRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelRecoveryTest {

    @Test
    fun visiblePollingFetchesMissedMessagesWithoutDuplicatesAndStopsWhenCancelled() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = FakeChatMessagingRepository().apply { serverMessages += message("m1", "First", 10) }
        val model = ChatViewModel(ChatLaunchArgs(conversationId = "conv-1"), repo, ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        try {
            advanceUntilIdle()
            val initialCalls = repo.loadMessagesCalls
            val polling = launch { model.pollMessagesWhileVisible() }
            runCurrent()
            repo.serverMessages += message("m2", "Missed event", 20)
            advanceTimeBy(1_999); runCurrent()
            assertEquals(initialCalls, repo.loadMessagesCalls)
            advanceTimeBy(1); runCurrent()
            assertEquals(listOf("m1", "m2"), model.uiState.value.messages.map { it.id })
            advanceTimeBy(2_000); runCurrent()
            assertEquals(listOf("m1", "m2"), model.uiState.value.messages.map { it.id })
            polling.cancel(); runCurrent()
            val stoppedCalls = repo.loadMessagesCalls
            advanceTimeBy(6_000); runCurrent()
            assertEquals(stoppedCalls, repo.loadMessagesCalls)
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun pollingDoesNotOverlapASocketTriggeredFetch() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = FakeChatMessagingRepository()
        val model = ChatViewModel(ChatLaunchArgs(conversationId = "conv-1"), repo, ProfileSession())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        try {
            advanceUntilIdle()
            repo.loadGate = CompletableDeferred()
            repo.stream.emit(ChatStreamSignal.MessageCreated("conv-1", "m1")); runCurrent()
            val busyCalls = repo.loadMessagesCalls
            val polling = launch { model.pollMessagesWhileVisible() }
            runCurrent(); advanceTimeBy(6_000); runCurrent()
            assertEquals(busyCalls, repo.loadMessagesCalls)
            polling.cancel(); repo.loadGate?.complete(Unit); advanceUntilIdle()
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun incomingMessageAndReconnectSyncWhileScreenRemainsOpen() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = FakeChatMessagingRepository().apply {
            serverMessages += message("m1", "Initial hello", 10)
        }
        val model = ChatViewModel(
            args = ChatLaunchArgs(conversationId = "conv-1"),
            repository = repo,
            sessionManager = ProfileSession()
        )
        try {
            advanceUntilIdle()
            assertEquals(listOf("m1"), model.uiState.value.messages.map { it.id })

            // Message sent between initial REST load and first socket Connected is synced on Connected.
            repo.serverMessages += message("m2", "Missed during connect", 20)
            repo.stream.emit(ChatStreamSignal.Connected)
            advanceUntilIdle()
            assertEquals(listOf("m1", "m2"), model.uiState.value.messages.map { it.id })

            // Live incoming MessageCreated updates messages in place.
            repo.serverMessages += message("m3", "Live message", 30)
            repo.stream.emit(ChatStreamSignal.MessageCreated(conversationId = "conv-1", messageId = "m3"))
            advanceUntilIdle()
            assertEquals(listOf("m1", "m2", "m3"), model.uiState.value.messages.map { it.id })

            // Reconnect after network loss fetches missed messages.
            repo.serverMessages += message("m4", "After reconnect", 40)
            repo.stream.emit(ChatStreamSignal.Connected)
            advanceUntilIdle()
            assertEquals(listOf("m1", "m2", "m3", "m4"), model.uiState.value.messages.map { it.id })
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun foregroundResumeReconnectsStreamAndFetchesMissedMessages() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = FakeChatMessagingRepository().apply {
            serverMessages += message("m1", "First", 10)
        }
        val model = ChatViewModel(
            args = ChatLaunchArgs(conversationId = "conv-1"),
            repository = repo,
            sessionManager = ProfileSession()
        )
        try {
            advanceUntilIdle()
            val subscriptionsBefore = repo.streamSubscriptions

            repo.serverMessages += message("m2", "Arrived while backgrounded", 20)
            model.onForegroundResumed()
            advanceUntilIdle()

            assertTrue(repo.streamSubscriptions > subscriptionsBefore)
            assertEquals(listOf("m1", "m2"), model.uiState.value.messages.map { it.id })
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun burstSignalsCoalesceSequentiallyAndPreservePendingLocalMessages() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = FakeChatMessagingRepository().apply {
            serverMessages += message("m1", "Hello", 10)
            failNextSend = true
        }
        val model = ChatViewModel(
            args = ChatLaunchArgs(conversationId = "conv-1"),
            repository = repo,
            sessionManager = ProfileSession()
        )
        try {
            advanceUntilIdle()

            // Create a local failed message to verify it is preserved across syncs.
            model.onEvent(ChatUiEvent.DraftChanged("Unsent draft"))
            model.onEvent(ChatUiEvent.SendMessage)
            advanceUntilIdle()
            assertEquals(2, model.uiState.value.messages.size)
            assertEquals(MessageDeliveryStatus.FAILED, model.uiState.value.messages.last().deliveryStatus)

            // Gate the next loadMessages call so we can send a burst of signals while it is in flight.
            val gate = CompletableDeferred<Unit>()
            repo.loadGate = gate
            val loadsBefore = repo.loadMessagesCalls
            repo.serverMessages += message("m2", "Burst 1", 20)
            repo.stream.emit(ChatStreamSignal.MessageCreated("conv-1", "m2"))
            advanceUntilIdle()

            // While first sync is suspended on gate, emit 3 more signals + add m3.
            repo.serverMessages += message("m3", "Burst 2", 30)
            repo.stream.emit(ChatStreamSignal.MessageCreated("conv-1", "m3"))
            repo.stream.emit(ChatStreamSignal.MessageCreated("conv-1", "m3"))
            repo.stream.emit(ChatStreamSignal.MessageCreated("conv-1", "m3"))

            // Release gate: only 1 in-flight + 1 coalesced follow-up fetch should run (not 4).
            repo.loadGate = null
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(loadsBefore + 2, repo.loadMessagesCalls)
            assertEquals(listOf("m1", "m2", "m3"), model.uiState.value.messages.dropLast(1).map { it.id })
            assertEquals(MessageDeliveryStatus.FAILED, model.uiState.value.messages.last().deliveryStatus)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun streamParserHandlesFlatNestedAndUnrecognizedEvents() {
        val client = HttpClient(MockEngine { respondOk() })
        try {
            val service = Service(client, ProfileSession())
            val repo = MessagingRepositoryImpl(
                service = service,
                session = ProfileSession(),
                providers = ProvidersRepositoryImpl(service),
                customers = ProviderCustomersRepositoryImpl(service)
            )

            val flat = assertIs<ChatStreamSignal.MessageCreated>(
                repo.parseChatStreamSignal("""{"type":"MESSAGE_CREATED","conversationId":"c1","messageId":"m1"}""")
            )
            assertEquals("c1", flat.conversationId)
            assertEquals("m1", flat.messageId)

            val nested = assertIs<ChatStreamSignal.MessageCreated>(
                repo.parseChatStreamSignal("""{"event":"message.created","data":{"conversation_id":"c2","message_id":"m2"}}""")
            )
            assertEquals("c2", nested.conversationId)
            assertEquals("m2", nested.messageId)

            assertNull(repo.parseChatStreamSignal("""{"type":"PING"}"""))
            assertNull(repo.parseChatStreamSignal("not-json"))
        } finally {
            client.close()
        }
    }

    private fun message(id: String, body: String, seconds: Long) = ChatMessage(
        id = id,
        conversationId = "conv-1",
        senderAccountId = "other",
        body = body,
        sentAt = Instant.fromEpochSeconds(1_700_000_000L + seconds)
    )

    private class FakeChatMessagingRepository : MessagingRepository {
        val stream = MutableSharedFlow<ChatStreamSignal>(extraBufferCapacity = 16)
        val serverMessages = mutableListOf<ChatMessage>()
        var streamSubscriptions = 0
        var loadMessagesCalls = 0
        var loadGate: CompletableDeferred<Unit>? = null
        var failNextSend = false

        override suspend fun loadConversations(): MessagingResult<List<Conversation>> =
            MessagingResult.Success(emptyList())

        override suspend fun openOrGetConversation(params: OpenConversationParams): MessagingResult<Conversation> =
            MessagingResult.Success(conversation())

        override suspend fun getConversation(conversationId: String): MessagingResult<Conversation> =
            MessagingResult.Success(conversation(conversationId))

        override suspend fun loadMessages(conversationId: String, page: Int, size: Int): MessagingResult<MessagePage> {
            loadMessagesCalls++
            loadGate?.await()
            return MessagingResult.Success(
                MessagePage(items = serverMessages.toList(), page = page, hasNext = false)
            )
        }

        override suspend fun sendMessage(
            conversationId: String,
            body: String,
            clientMessageId: String?
        ): MessagingResult<ChatMessage> {
            if (failNextSend) {
                failNextSend = false
                return MessagingResult.Failure(MessagingError.Network)
            }
            val msg = ChatMessage(
                id = "sent-${serverMessages.size + 1}",
                conversationId = conversationId,
                senderAccountId = "account",
                body = body,
                sentAt = Instant.fromEpochSeconds(1_700_000_999L)
            )
            serverMessages += msg
            return MessagingResult.Success(msg)
        }

        override suspend fun markConversationRead(conversationId: String): MessagingResult<Unit> =
            MessagingResult.Success(Unit)

        override suspend fun closeConversation(conversationId: String): MessagingResult<Unit> =
            MessagingResult.Success(Unit)

        override suspend fun blockUser(
            blockedAccountId: String,
            reasonCategory: BlockReasonCategory
        ): MessagingResult<UserBlock> = MessagingResult.Failure(MessagingError.Unknown())

        override suspend fun unblockUser(blockedAccountId: String): MessagingResult<Unit> =
            MessagingResult.Success(Unit)

        override suspend fun getBlockedUsers(): MessagingResult<List<UserBlock>> =
            MessagingResult.Success(emptyList())

        override fun observeChatStream(): Flow<ChatStreamSignal> {
            streamSubscriptions++
            return stream.asSharedFlow()
        }

        private fun conversation(id: String = "conv-1") = Conversation(
            id = id,
            customerId = "other",
            providerId = "account",
            state = ConversationState.ACTIVE,
            createdAt = Instant.fromEpochSeconds(1_700_000_000L),
            lastActivityAt = Instant.fromEpochSeconds(1_700_000_000L)
        )
    }
}
