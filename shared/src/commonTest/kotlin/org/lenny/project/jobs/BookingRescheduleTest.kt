package org.lenny.project.jobs

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.lenny.project.home.Provider
import org.lenny.project.jobs.components.RescheduleErrorReason
import org.lenny.project.jobs.components.buildAddisScheduledStartIso
import org.lenny.project.jobs.data.dto.CustomerBookingResponse
import org.lenny.project.jobs.data.dto.toDomain
import org.lenny.project.jobs.domain.model.BookingReschedule
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.jobs.domain.model.RescheduleActor
import org.lenny.project.jobs.domain.model.RescheduleDecision
import org.lenny.project.jobs.domain.model.RescheduleStatus
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.CustomerBookingDetailsUiEvent
import org.lenny.project.jobs.presentation.CustomerBookingDetailsViewModel
import org.lenny.project.providers.domain.repository.ProvidersRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BookingRescheduleTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesBookingRescheduleDtoFields() {
        val payload = """
            {
              "id": "booking-1",
              "requestId": "req-1",
              "proposalId": "prop-1",
              "providerId": "prov-1",
              "status": "CONFIRMED",
              "agreedPrice": 1500.0,
              "scheduledStart": "2026-12-10T06:00:00Z",
              "scheduledEnd": "2026-12-10T07:00:00Z",
              "canProposeReschedule": false,
              "reschedule": {
                "id": "resched-1",
                "status": "PENDING",
                "proposedBy": "PROVIDER",
                "allowedDecisions": ["ACCEPT", "DECLINE"],
                "scheduledStart": "2026-12-12T11:00:00Z",
                "scheduledEnd": "2026-12-12T12:00:00Z",
                "reason": "Running late on prior job",
                "createdAt": "2026-12-08T10:00:00Z",
                "expiresAt": "2026-12-09T10:00:00Z"
              }
            }
        """.trimIndent()

        val dto = json.decodeFromString<CustomerBookingResponse>(payload)
        assertFalse(dto.canProposeReschedule)
        val reschedule = assertNotNull(dto.reschedule?.toDomain())
        assertEquals("resched-1", reschedule.id)
        assertEquals(RescheduleStatus.PENDING, reschedule.status)
        assertEquals(RescheduleActor.PROVIDER, reschedule.proposedBy)
        assertEquals(listOf(RescheduleDecision.ACCEPT, RescheduleDecision.DECLINE), reschedule.allowedDecisions)
        assertEquals("2026-12-12", reschedule.scheduledDateText)
        assertEquals("14:00 – 15:00", reschedule.scheduledTimeRangeText)
        assertEquals("Running late on prior job", reschedule.reason)
    }

    @Test
    fun buildAddisScheduledStartIsoConvertsLocalTimeToUtc() {
        assertEquals("2026-12-10T11:00:00Z", buildAddisScheduledStartIso("2026-12-10", "14:00"))
        assertEquals("2026-12-10T05:00:00Z", buildAddisScheduledStartIso("2026-12-10", "8:00 AM – 11:00 AM"))
        assertEquals("2026-12-10T11:00:00Z", buildAddisScheduledStartIso("2026-12-10", "2:00 PM – 5:00 PM"))
        assertEquals("2026-12-10T06:00:00Z", buildAddisScheduledStartIso("2026-12-10", "Flexible"))
        assertNull(buildAddisScheduledStartIso("2026-12-10", "25:00"))
        assertNull(buildAddisScheduledStartIso("bad-date", "14:00"))
    }

    @Test
    fun customerBookingDetailsProposesAndRespondsToReschedule() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var booking = CustomerBooking(
            id = "booking-1",
            requestId = "req-1",
            proposalId = "prop-1",
            providerId = "prov-1",
            status = "CONFIRMED",
            agreedPrice = 1500.0,
            scheduledStart = "2026-12-10T06:00:00Z",
            scheduledEnd = "2026-12-10T08:00:00Z",
            title = "Sink Repair",
            canProposeReschedule = true
        )
        var shouldFailPropose = true
        var lastProposedIso: String? = null
        var lastDecision: RescheduleDecision? = null

        val jobsRepo = object : JobsRepository {
            override fun observeJobs(role: JobsRole, accountId: String) = emptyFlow<List<JobRequest>>()
            override suspend fun getCustomerBooking(bookingId: String): CustomerBooking = booking
            override suspend fun proposeCustomerBookingReschedule(
                bookingId: String,
                scheduledStart: String,
                reason: String?
            ): Result<CustomerBooking> {
                if (shouldFailPropose) {
                    return Result.failure(MarketplaceApiException(409, "conflict", "Slot unavailable"))
                }
                lastProposedIso = scheduledStart
                booking = booking.copy(
                    canProposeReschedule = false,
                    reschedule = BookingReschedule(
                        id = "resched-1",
                        status = RescheduleStatus.PENDING,
                        proposedBy = RescheduleActor.CUSTOMER,
                        allowedDecisions = listOf(RescheduleDecision.WITHDRAW),
                        scheduledStart = scheduledStart,
                        scheduledEnd = "2026-12-11T13:00:00Z",
                        reason = reason
                    )
                )
                return Result.success(booking)
            }

            override suspend fun respondToCustomerBookingReschedule(
                bookingId: String,
                rescheduleId: String,
                decision: RescheduleDecision
            ): Result<CustomerBooking> {
                lastDecision = decision
                booking = booking.copy(
                    canProposeReschedule = true,
                    reschedule = booking.reschedule?.copy(
                        status = RescheduleStatus.WITHDRAWN,
                        allowedDecisions = emptyList()
                    )
                )
                return Result.success(booking)
            }
        }
        val providersRepo = object : ProvidersRepository {
            override suspend fun searchProviders(
                categoryId: String?, serviceArea: String?, available: Boolean?,
                minRating: Double?, minExperience: Int?, budgetMax: Double?, sort: String?,
                page: Int, size: Int
            ) = Result.success(emptyList<Provider>())

            override suspend fun getProvider(providerId: String): Result<Provider> = Result.success(
                Provider(
                    id = "prov-1",
                    name = "Dawit",
                    trade = "Plumber",
                    rating = 4.8f,
                    reviewCount = 5,
                    distanceKm = 1.0f,
                    area = "Bole",
                    hourlyRate = 500
                )
            )
        }
        val model = CustomerBookingDetailsViewModel(jobsRepo, providersRepo)
        try {
            model.load("booking-1")
            advanceUntilIdle()

            model.onEvent(CustomerBookingDetailsUiEvent.OpenReschedule)
            assertTrue(model.uiState.value.reschedule.isSheetOpen)

            model.onEvent(CustomerBookingDetailsUiEvent.UpdateRescheduleDate("2026-12-11"))
            model.onEvent(CustomerBookingDetailsUiEvent.UpdateRescheduleTime("bad"))
            model.onEvent(CustomerBookingDetailsUiEvent.SubmitReschedule)
            assertEquals(RescheduleErrorReason.INVALID_DATE_TIME, model.uiState.value.reschedule.errorReason)

            model.onEvent(CustomerBookingDetailsUiEvent.UpdateRescheduleTime("14:00"))
            model.onEvent(CustomerBookingDetailsUiEvent.UpdateRescheduleReason("Need afternoon slot"))
            model.onEvent(CustomerBookingDetailsUiEvent.SubmitReschedule)
            advanceUntilIdle()
            assertEquals(RescheduleErrorReason.SERVER, model.uiState.value.reschedule.errorReason)
            assertEquals("Slot unavailable", model.uiState.value.reschedule.serverErrorDetail)

            shouldFailPropose = false
            model.onEvent(CustomerBookingDetailsUiEvent.SubmitReschedule)
            advanceUntilIdle()
            assertFalse(model.uiState.value.reschedule.isSheetOpen)
            assertEquals("2026-12-11T11:00:00Z", lastProposedIso)
            assertEquals(RescheduleStatus.PENDING, model.uiState.value.booking?.reschedule?.status)

            model.onEvent(CustomerBookingDetailsUiEvent.RespondToReschedule("resched-1", RescheduleDecision.WITHDRAW))
            advanceUntilIdle()
            assertEquals(RescheduleDecision.WITHDRAW, lastDecision)
            assertEquals(RescheduleStatus.WITHDRAWN, model.uiState.value.booking?.reschedule?.status)
            assertTrue(model.uiState.value.booking?.canProposeReschedule == true)
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }
}
