package org.lenny.project.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.Provider
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.providers.domain.repository.ProvidersRepository

data class CustomerBookingDetailsUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val booking: CustomerBookingDetailsData? = null
)

data class CustomerBookingDetailsData(
    val activeJob: ActiveJob,
    val category: String,
    val issueDescription: String,
    val conditions: String,
    val generalArea: String,
    val durationLabel: String?,
    val provider: Provider?
)

class CustomerBookingDetailsViewModel(
    private val jobsRepository: JobsRepository,
    private val providersRepository: ProvidersRepository
) : ViewModel() {
    private val _state = MutableStateFlow(CustomerBookingDetailsUiState())
    val uiState: StateFlow<CustomerBookingDetailsUiState> = _state.asStateFlow()
    private var currentBookingId: String? = null
    private var loadJob: Job? = null

    fun load(bookingId: String) {
        if (currentBookingId == bookingId && (_state.value.booking != null || loadJob?.isActive == true)) return
        currentBookingId = bookingId
        fetch(bookingId)
    }

    fun refresh() {
        val id = currentBookingId ?: return
        if (loadJob?.isActive == true) return
        fetch(id)
    }

    private fun fetch(bookingId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, loadFailed = false) }
            try {
                val booking = jobsRepository.getCustomerBooking(bookingId)
                if (booking == null) {
                    _state.update { it.copy(isLoading = false, loadFailed = false, booking = null) }
                    return@launch
                }
                val provider = booking.providerId.takeIf(String::isNotBlank)?.let { providerId ->
                    try {
                        providersRepository.getProvider(providerId).getOrNull()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        null
                    }
                }
                _state.update {
                    it.copy(
                        isLoading = false,
                        loadFailed = false,
                        booking = booking.toDetailsData(provider)
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    private fun CustomerBooking.toDetailsData(provider: Provider?): CustomerBookingDetailsData {
        val resolvedProvider = provider ?: Provider(
            id = providerId,
            name = "",
            trade = category,
            rating = 0f,
            reviewCount = 0,
            distanceKm = 0f,
            area = generalArea,
            hourlyRate = agreedPrice.toInt(),
            hasPublicName = false
        )
        val activeJob = ActiveJob(
            id = id,
            title = title.ifBlank { description.lineSequence().firstOrNull()?.trim().orEmpty() },
            category = category,
            provider = resolvedProvider,
            status = jobStatus,
            scheduledDate = scheduledDateText,
            scheduledTime = scheduledTimeRangeText,
            address = exactLocation.ifBlank { generalArea },
            agreedRate = agreedPrice.toInt(),
            estimatedHours = estimatedHours,
            notes = specialInstructions
        )
        return CustomerBookingDetailsData(
            activeJob = activeJob,
            category = category,
            issueDescription = description,
            conditions = conditions,
            generalArea = generalArea,
            durationLabel = expectedTimeline.trim().takeIf { it.isNotBlank() },
            provider = provider
        )
    }
}
