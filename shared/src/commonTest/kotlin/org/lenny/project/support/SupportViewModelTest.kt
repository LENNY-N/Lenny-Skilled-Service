package org.lenny.project.support

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.lenny.project.support.domain.*
import org.lenny.project.support.presentation.*
import kotlin.test.*
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SupportViewModelTest {
    @Test fun validatesDescriptionAndSubmitsWithoutOptionalBookingOnlyOnce() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeSupportRepository()
        val model = CreateSupportRequestViewModel(null, repository)
        try {
            advanceUntilIdle()
            model.onEvent(CreateSupportRequestUiEvent.OnSubmit)
            assertTrue(model.uiState.value.descriptionRequired)
            assertEquals(0, repository.submissions)
            model.onEvent(CreateSupportRequestUiEvent.OnDescriptionChanged("x".repeat(4001)))
            assertEquals(4000, model.uiState.value.description.length)
            model.onEvent(CreateSupportRequestUiEvent.OnTypeChanged(SupportRequestType.BOOKING_DISPUTE))
            model.onEvent(CreateSupportRequestUiEvent.OnSubmit)
            model.onEvent(CreateSupportRequestUiEvent.OnSubmit)
            advanceUntilIdle()
            assertEquals(1, repository.submissions)
            assertNull(repository.submittedBooking)
            assertEquals(SupportRequestType.BOOKING_DISPUTE, repository.submittedType)
            assertEquals(CreateSupportRequestEffect.Created("case-1"), model.effects.first())
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun supportsBookingRetryAndSubmissionRetryWithoutLosingForm() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeSupportRepository().apply {
            bookings = SupportResult.Failure(SupportFailure.NETWORK)
            result = SupportResult.Failure(SupportFailure.VALIDATION)
        }
        val model = CreateSupportRequestViewModel("booking-1", repository)
        try {
            advanceUntilIdle()
            assertEquals(SupportFailure.NETWORK, model.uiState.value.bookingsFailure)
            assertEquals("booking-1", model.uiState.value.selectedBookingId)
            repository.bookings = SupportResult.Success(emptyList())
            model.onEvent(CreateSupportRequestUiEvent.OnRetryBookings)
            advanceUntilIdle()
            assertNull(model.uiState.value.bookingsFailure)
            assertFalse(model.uiState.value.isLoadingBookings)
            model.onEvent(CreateSupportRequestUiEvent.OnDescriptionChanged("Please help"))
            model.onEvent(CreateSupportRequestUiEvent.OnSubmit)
            advanceUntilIdle()
            assertFalse(model.uiState.value.isSubmitting)
            assertEquals(SupportFailure.VALIDATION, model.uiState.value.submitFailure)
            assertEquals("Please help", model.uiState.value.description)
            model.onEvent(CreateSupportRequestUiEvent.OnBookingSelected(null))
            repository.result = SupportResult.Success(supportCase())
            model.onEvent(CreateSupportRequestUiEvent.OnSubmit)
            advanceUntilIdle()
            assertEquals(2, repository.submissions)
            assertNull(repository.submittedBooking)
            assertEquals(CreateSupportRequestEffect.Created("case-1"), model.effects.first())
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun filtersOnlyBackendStatusesAndKeepsDetailWhenRefreshFails() = runTest {
        val cases = SupportRequestStatus.entries.map { supportCase().copy(id = it.name, status = it) }
        assertEquals(
            listOf(SupportRequestStatus.OPEN, SupportRequestStatus.IN_REVIEW),
            SupportCenterUiState(requests = cases, selectedFilter = SupportListFilter.ACTIVE).filteredRequests.map { it.status }
        )
        assertEquals(
            listOf(SupportRequestStatus.RESOLVED, SupportRequestStatus.CLOSED),
            SupportCenterUiState(requests = cases, selectedFilter = SupportListFilter.RESOLVED).filteredRequests.map { it.status }
        )
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeSupportRepository()
        val model = SupportRequestDetailViewModel("case-1", repository)
        try {
            advanceUntilIdle()
            assertEquals("case-1", model.uiState.value.detail?.id)
            repository.result = SupportResult.Failure(SupportFailure.NETWORK)
            model.onEvent(SupportRequestDetailUiEvent.OnRefresh)
            advanceUntilIdle()
            assertEquals("case-1", model.uiState.value.detail?.id)
            assertEquals(SupportFailure.NETWORK, model.uiState.value.failure)
            assertFalse(model.uiState.value.isRefreshing)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}

private class FakeSupportRepository : SupportRepository {
    var bookings: SupportResult<List<SupportBookingSummary>> = SupportResult.Success(emptyList())
    var result: SupportResult<SupportRequestDetail> = SupportResult.Success(supportCase())
    var submissions = 0
    var submittedBooking: String? = null
    var submittedType: SupportRequestType? = null
    override suspend fun listRequests(): SupportResult<List<SupportRequestSummary>> = SupportResult.Success(emptyList())
    override suspend fun getRequestDetail(requestId: String) = result
    override suspend fun loadUserBookings() = bookings
    override suspend fun createRequest(type: SupportRequestType, description: String, bookingId: String?): SupportResult<SupportRequestDetail> {
        submissions++
        submittedBooking = bookingId
        submittedType = type
        return result
    }
}

private fun supportCase() = SupportRequestDetail(
    id = "case-1", type = SupportRequestType.SUPPORT, description = "Please help", status = SupportRequestStatus.OPEN,
    createdAt = Instant.parse("2026-12-09T08:00:00Z"), updatedAt = Instant.parse("2026-12-09T09:00:00Z")
)
