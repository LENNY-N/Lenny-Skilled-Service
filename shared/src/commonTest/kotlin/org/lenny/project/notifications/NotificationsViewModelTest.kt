package org.lenny.project.notifications

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.lenny.project.notifications.domain.*
import org.lenny.project.notifications.presentation.*
import kotlin.test.*
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {
    @Test fun filtersUseTheApiAndConfirmedReadsKeepTheBadgeInSync() = runTest {
        withModel(FakeNotificationsRepository()) { model, repository ->
            assertEquals(2, model.uiState.value.unreadCount)
            model.onEvent(NotificationsUiEvent.SelectFilter(NotificationFilter.UNREAD))
            runCurrent()
            assertEquals(listOf(false, true), repository.filters)
            assertEquals(2, model.uiState.value.visibleNotifications.size)
            model.onEvent(NotificationsUiEvent.OpenNotification("one"))
            runCurrent()
            assertEquals(1, model.uiState.value.unreadCount)
            assertEquals("two", model.uiState.value.visibleNotifications.single().id)
            model.onEvent(NotificationsUiEvent.MarkAllRead)
            runCurrent()
            assertEquals(0, model.uiState.value.unreadCount)
            assertTrue(model.uiState.value.visibleNotifications.isEmpty())
            model.onEvent(NotificationsUiEvent.SelectFilter(NotificationFilter.ALL))
            runCurrent()
            assertEquals(3, model.uiState.value.visibleNotifications.size)
            assertTrue(model.uiState.value.notifications.all { it.isRead })
        }
    }

    @Test fun loadCanRetryAndFailedWritesPreserveUnreadItems() = runTest {
        val repository = FakeNotificationsRepository().apply { loadFailure = NotificationsFailure.NETWORK }
        withModel(repository) { model, _ ->
            assertTrue(model.uiState.value.loadFailed)
            assertFalse(model.uiState.value.isLoading)
            repository.loadFailure = null
            model.onEvent(NotificationsUiEvent.Retry)
            runCurrent()
            assertFalse(model.uiState.value.loadFailed)
            repository.writeFailure = NotificationsFailure.SERVER
            model.onEvent(NotificationsUiEvent.OpenNotification("one"))
            runCurrent()
            assertEquals(2, model.uiState.value.unreadCount)
            assertTrue(model.uiState.value.updateFailed)
            model.onEvent(NotificationsUiEvent.MarkAllRead)
            runCurrent()
            assertEquals(2, model.uiState.value.unreadCount)
            assertFalse(model.uiState.value.isUpdating)
            repository.writeFailure = null
            model.onEvent(NotificationsUiEvent.MarkAllRead)
            runCurrent()
            assertEquals(0, model.uiState.value.unreadCount)
            repository.loadFailure = NotificationsFailure.NETWORK
            model.onEvent(NotificationsUiEvent.Refresh)
            runCurrent()
            assertTrue(model.uiState.value.loadFailed)
            assertEquals(0, model.uiState.value.unreadCount)
        }
    }

    @Test fun slowOldFilterCannotOverwriteNewFilter() = runTest {
        val oldLoad = CompletableDeferred<Unit>()
        val repository = FakeNotificationsRepository()
        repository.beforeLoad = { unreadOnly ->
            if (!unreadOnly) withContext(NonCancellable) { oldLoad.await() }
        }
        withModel(repository) { model, _ ->
            assertTrue(model.uiState.value.isLoading)
            model.onEvent(NotificationsUiEvent.SelectFilter(NotificationFilter.UNREAD))
            runCurrent()
            assertFalse(model.uiState.value.isLoading)
            assertEquals(2, model.uiState.value.notifications.size)
            oldLoad.complete(Unit)
            runCurrent()
            assertEquals(NotificationFilter.UNREAD, model.uiState.value.filter)
            assertEquals(2, model.uiState.value.notifications.size)
        }
    }

    @Test fun duplicateWritesAndFilterChangesAreBlockedDuringAWrite() = runTest {
        val finishWrite = CompletableDeferred<Unit>()
        val repository = FakeNotificationsRepository().apply { beforeWrite = { finishWrite.await() } }
        withModel(repository) { model, _ ->
            model.onEvent(NotificationsUiEvent.MarkAllRead)
            model.onEvent(NotificationsUiEvent.MarkAllRead)
            model.onEvent(NotificationsUiEvent.SelectFilter(NotificationFilter.UNREAD))
            runCurrent()
            assertTrue(model.uiState.value.isUpdating)
            assertEquals(1, repository.writeCalls)
            assertEquals(NotificationFilter.ALL, model.uiState.value.filter)
            finishWrite.complete(Unit)
            runCurrent()
            assertEquals(0, model.uiState.value.unreadCount)
        }
    }

    @Test fun dateSectionsUseCalendarDaysAcrossAddisMidnight() {
        val now = Instant.parse("2026-11-26T21:05:00Z")
        assertEquals(NotificationDay.TODAY, notificationDay(Instant.parse("2026-11-26T21:01:00Z"), now))
        assertEquals(NotificationDay.YESTERDAY, notificationDay(Instant.parse("2026-11-26T20:59:00Z"), now))
        assertEquals(NotificationDay.EARLIER, notificationDay(Instant.parse("2026-11-24T12:00:00Z"), now))
    }

    @Test fun notificationCategoriesMapAllSupportedTypesAndEntityFallbacks() {
        assertEquals(NotificationCategory.INVITATION, resolveNotificationCategory("DIRECT_INVITATION"))
        assertEquals(NotificationCategory.PROPOSAL, resolveNotificationCategory("PROPOSAL_SUBMITTED"))
        assertEquals(NotificationCategory.BOOKING_CONFIRMED, resolveNotificationCategory("BOOKING_CONFIRMED"))
        assertEquals(NotificationCategory.BOOKING_CANCELLED, resolveNotificationCategory("BOOKING_CANCELLED"))
        assertEquals(NotificationCategory.BOOKING_RESCHEDULED, resolveNotificationCategory("BOOKING_RESCHEDULED"))
        assertEquals(NotificationCategory.SERVICE_COMPLETED, resolveNotificationCategory("SERVICE_COMPLETED"))
        assertEquals(NotificationCategory.VERIFICATION_STATUS, resolveNotificationCategory("VERIFICATION_APPROVED"))
        assertEquals(NotificationCategory.MESSAGE, resolveNotificationCategory("NEW_MESSAGE"))
        assertEquals(NotificationCategory.SUPPORT_CASE, resolveNotificationCategory("SUPPORT_CASE_UPDATED"))
        assertEquals(NotificationCategory.POSTING_FEE_STATUS, resolveNotificationCategory("POSTING_FEE_PAID"))
        assertEquals(NotificationCategory.MESSAGE, resolveNotificationCategory("FUTURE_EVENT", "CONVERSATION"))
        assertEquals(NotificationCategory.GENERAL, resolveNotificationCategory("FUTURE_EVENT"))
    }

    @Test fun openingUnreadOrReadNotificationEmitsNavigationEffectOnlyOnSuccess() = runTest {
        val repository = FakeNotificationsRepository()
        withModel(repository) { model, _ ->
            val effects = mutableListOf<NotificationsEffect>()
            val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                model.effects.collect { effects += it }
            }

            // Failed markRead does not emit navigation
            repository.writeFailure = NotificationsFailure.SERVER
            model.onEvent(NotificationsUiEvent.OpenNotification("one"))
            runCurrent()
            assertTrue(effects.isEmpty())

            // Successful markRead emits navigation with updated read notification
            repository.writeFailure = null
            model.onEvent(NotificationsUiEvent.OpenNotification("one"))
            runCurrent()
            assertEquals(1, effects.size)
            val unreadNav = assertIs<NotificationsEffect.Navigate>(effects.single())
            assertEquals("one", unreadNav.notification.id)
            assertTrue(unreadNav.notification.isRead)

            // Already-read notification navigates immediately without extra markRead write
            val writesBefore = repository.writeCalls
            model.onEvent(NotificationsUiEvent.OpenNotification("three"))
            runCurrent()
            assertEquals(writesBefore, repository.writeCalls)
            assertEquals(2, effects.size)
            val readNav = assertIs<NotificationsEffect.Navigate>(effects.last())
            assertEquals("three", readNav.notification.id)

            collector.cancel()
        }
    }

    private suspend fun TestScope.withModel(
        repository: FakeNotificationsRepository,
        assertions: suspend TestScope.(NotificationsViewModel, FakeNotificationsRepository) -> Unit
    ) {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val model = NotificationsViewModel(repository)
        try {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
            runCurrent()
            assertions(model, repository)
        } finally {
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }
}

private class FakeNotificationsRepository : NotificationsRepository {
    val filters = mutableListOf<Boolean>()
    var writeCalls = 0
    var loadFailure: NotificationsFailure? = null
    var writeFailure: NotificationsFailure? = null
    var beforeLoad: suspend (Boolean) -> Unit = {}
    var beforeWrite: suspend () -> Unit = {}
    private val timestamp = Instant.parse("2026-11-26T12:00:00Z")
    private var items = listOf(
        InboxNotification("one", "DIRECT_INVITATION", "Invitation", "A real message", timestamp),
        InboxNotification("two", "FUTURE_EVENT", "Update", "Another message", timestamp),
        InboxNotification("three", "BOOKING_CONFIRMED", "Confirmed", "Booking confirmed", timestamp, timestamp)
    )

    override suspend fun load(unreadOnly: Boolean): NotificationsResult<List<InboxNotification>> {
        filters += unreadOnly
        beforeLoad(unreadOnly)
        loadFailure?.let { return NotificationsResult.Failure(it) }
        return NotificationsResult.Success(items.filter { !unreadOnly || !it.isRead })
    }

    override suspend fun markRead(id: String): NotificationsResult<InboxNotification> {
        writeCalls++
        beforeWrite()
        writeFailure?.let { return NotificationsResult.Failure(it) }
        val updated = items.first { it.id == id }.copy(readAt = timestamp)
        items = items.map { if (it.id == id) updated else it }
        return NotificationsResult.Success(updated)
    }

    override suspend fun markAllRead(): NotificationsResult<Unit> {
        writeCalls++
        beforeWrite()
        writeFailure?.let { return NotificationsResult.Failure(it) }
        items = items.map { it.copy(readAt = timestamp) }
        return NotificationsResult.Success(Unit)
    }
}
