package org.lenny.project.setup.presentation.verification

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProviderVerificationUiState(
    val selectedDocumentType: String = "Government ID"
)

sealed interface ProviderVerificationUiEvent {
    data class DocumentTypeChanged(val value: String) : ProviderVerificationUiEvent
}

class ProviderVerificationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ProviderVerificationUiState())
    val uiState = _uiState.asStateFlow()

    fun onEvent(event: ProviderVerificationUiEvent) {
        _uiState.update { state ->
            when (event) {
                is ProviderVerificationUiEvent.DocumentTypeChanged -> state.copy(selectedDocumentType = event.value)
            }
        }
    }
}
