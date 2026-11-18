package org.lenny.project.language.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.language.domain.*

data class LanguageSelectorUiState(
    val language: AppLanguageState = AppLanguageState(),
    val isOpen: Boolean = false,
    val requestedLanguage: AppLanguage? = null
)

sealed interface LanguageSelectorUiEvent {
    data object Open : LanguageSelectorUiEvent
    data object Dismiss : LanguageSelectorUiEvent
    data class Select(val language: AppLanguage) : LanguageSelectorUiEvent
    data object Retry : LanguageSelectorUiEvent
}

class LanguageSelectorViewModel(private val repository: AppLanguageRepository) : ViewModel() {
    private val local = MutableStateFlow(LanguageSelectorUiState())
    val uiState = combine(local, repository.state) { selector, language -> selector.copy(language = language) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), local.value.copy(language = repository.state.value))

    fun onEvent(event: LanguageSelectorUiEvent) {
        when (event) {
            LanguageSelectorUiEvent.Open -> local.update { it.copy(isOpen = true) }
            LanguageSelectorUiEvent.Dismiss -> if (!repository.state.value.isSaving) {
                local.update { it.copy(isOpen = false) }
            }
            is LanguageSelectorUiEvent.Select -> select(event.language)
            LanguageSelectorUiEvent.Retry -> {
                val requested = local.value.requestedLanguage
                if (repository.state.value.error == LanguageError.SAVE && requested != null) select(requested)
                else viewModelScope.launch { repository.refresh() }
            }
        }
    }

    private fun select(language: AppLanguage) {
        if (repository.state.value.isLoading || repository.state.value.isSaving) return
        local.update { it.copy(requestedLanguage = language) }
        viewModelScope.launch {
            if (repository.select(language) && repository.state.value.error == null) {
                local.update { it.copy(isOpen = false, requestedLanguage = null) }
            }
        }
    }
}
