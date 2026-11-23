package org.lenny.project.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.core.db.CategoryDao
import org.lenny.project.jobs.domain.repository.JobsRepository

class ReviewInvitationViewModel(
    private val jobsRepository: JobsRepository,
    private val categoryDao: CategoryDao? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewInvitationUiState())
    val uiState: StateFlow<ReviewInvitationUiState> = _uiState.asStateFlow()

    fun onEvent(event: ReviewInvitationUiEvent) {
        when (event) {
            is ReviewInvitationUiEvent.SubmitInvitation -> submitInvitation(event)
            ReviewInvitationUiEvent.ClearError -> _uiState.update { it.copy(errorMessage = null) }
        }
    }

    private fun submitInvitation(event: ReviewInvitationUiEvent.SubmitInvitation) {
        if (_uiState.value.isSubmitting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            // Map category name to UUID if stored as display name
            val categoryId = if (event.draft.category.matches(Regex("^[0-9a-fA-F-]{36}$"))) {
                event.draft.category
            } else {
                val allCategories = categoryDao?.getAll().orEmpty()
                allCategories.firstOrNull {
                    it.nameEn.equals(event.draft.category, ignoreCase = true) ||
                        it.nameAm.equals(event.draft.category, ignoreCase = true)
                }?.id ?: allCategories.firstOrNull()?.id ?: "00000000-0000-0000-0000-000000000000"
            }

            val dateStr = event.draft.preferredDate.takeIf { it.matches(Regex("""^\d{4}-\d{2}-\d{2}$""")) }
                ?: "2026-11-23"

            val budgetMinDouble = event.draft.budgetMin.toDoubleOrNull() ?: 500.0
            val budgetMaxDouble = event.draft.budgetMax.toDoubleOrNull() ?: 1500.0

            val result = jobsRepository.createDirectInvitation(
                providerId = event.provider.id,
                categoryId = categoryId,
                description = event.draft.description.ifBlank { "Service invitation for ${event.provider.name}" },
                exactLocation = event.draft.area.ifBlank { "Bole, Addis Ababa" },
                generalArea = event.draft.area.ifBlank { "Addis Ababa" },
                preferredDate = dateStr,
                preferredStartTime = "10:00:00",
                preferredEndTime = "14:00:00",
                budgetMin = budgetMinDouble,
                budgetMax = budgetMaxDouble,
                urgency = event.draft.urgency.uppercase().takeIf { it in listOf("FLEXIBLE", "NORMAL", "URGENT") } ?: "NORMAL",
                specialInstructions = event.message.ifBlank { event.draft.instructions.ifBlank { null } }
            )

            result.onSuccess { requestId ->
                _uiState.update {
                    it.copy(isSubmitting = false, successRequestId = requestId)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = err.message ?: "Failed to send invitation. Please try again.")
                }
            }
        }
    }
}
