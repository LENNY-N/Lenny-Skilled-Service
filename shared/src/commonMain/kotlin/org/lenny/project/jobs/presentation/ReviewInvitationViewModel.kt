package org.lenny.project.jobs.presentation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.jobs.domain.repository.JobsRepository

class ReviewInvitationViewModel(private val jobsRepository: JobsRepository, private val savedState: SavedStateHandle = SavedStateHandle()) : ViewModel() {
    private val state = MutableStateFlow(ReviewInvitationUiState())
    val uiState = state.asStateFlow()
    private val sent = Channel<InvitationSentEffect>(Channel.BUFFERED)
    val effects = sent.receiveAsFlow()
    private var initialized = false
    private var completed = false

    fun onEvent(event: ReviewInvitationUiEvent) {
        when (event) {
            is ReviewInvitationUiEvent.Initialize -> if (!initialized) {
                initialized = true
                state.update { it.copy(message = event.message) }
            }
            is ReviewInvitationUiEvent.MessageChanged -> state.update { it.copy(message = event.message) }
            ReviewInvitationUiEvent.DismissEligibilityDialog -> state.update {
                if (it.error == InvitationError.CUSTOMER_NOT_ELIGIBLE) it.copy(error = null) else it
            }
            is ReviewInvitationUiEvent.SubmitInvitation -> submit(event)
        }
    }

    private fun submit(event: ReviewInvitationUiEvent.SubmitInvitation) {
        if (state.value.isSubmitting || completed) return
        val input = event.draft.toServiceRequestInput { reason ->
            println("LennyInvitation: phase=client_validation reason=$reason")
        }
        if (event.providerId.isBlank()) {
            println("LennyInvitation: phase=client_validation reason=providerId is missing")
        }
        if (input == null || event.providerId.isBlank()) {
            state.update { it.copy(error = InvitationError.INVALID_REQUEST) }
            return
        }
        val message = state.value.message
        state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val instructions = listOfNotNull(input.specialInstructions, message.trim().ifBlank { null })
                .distinct().joinToString("\n").ifBlank { null }
            val result = try {
                val requestId = savedState.get<String>("createdInvitationId") ?: jobsRepository.createDirectInvitation(
                    providerId = event.providerId,
                    categoryId = input.categoryId,
                    description = input.description,
                    exactLocation = input.exactLocation,
                    generalArea = input.generalArea,
                    preferredDate = input.preferredDate,
                    preferredStartTime = input.preferredStartTime,
                    preferredEndTime = input.preferredEndTime,
                    budgetMin = input.budgetMin,
                    budgetMax = input.budgetMax,
                    urgency = input.urgency,
                    specialInstructions = instructions,
                    title = input.title,
                    locationUrl = input.locationUrl
                ).getOrThrow().also { savedState["createdInvitationId"] = it }
                val uploaded = savedState.get<IntArray>("uploadedPhotoIds")?.toMutableSet() ?: mutableSetOf()
                for (photo in event.draft.photos) {
                    if (photo.id in uploaded || photo.bytes == null) continue
                    jobsRepository.uploadImage(requestId, photo.id, photo.bytes)
                    uploaded += photo.id
                    savedState["uploadedPhotoIds"] = uploaded.toIntArray()
                }
                Result.success(requestId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
            result.onSuccess { requestId ->
                completed = true
                state.update { it.copy(isSubmitting = false) }
                sent.send(InvitationSentEffect(requestId, message))
            }.onFailure { failure ->
                val error = if (
                    failure is MarketplaceApiException &&
                    failure.status == 403 &&
                    failure.code == "CUSTOMER_NOT_MARKETPLACE_ELIGIBLE"
                ) {
                    InvitationError.CUSTOMER_NOT_ELIGIBLE
                } else if (savedState.get<String>("createdInvitationId") != null) InvitationError.PHOTO_UPLOAD_FAILED
                else InvitationError.SEND_FAILED
                state.update { it.copy(isSubmitting = false, error = error) }
            }
        }
    }
}
