package org.lenny.project.theme.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.theme.domain.AppTheme
import org.lenny.project.theme.domain.AppThemeRepository
import org.lenny.project.theme.domain.AppThemeState
import org.lenny.project.theme.domain.ThemeError

data class ThemeSelectorUiState(
    val themeState: AppThemeState = AppThemeState(),
    val isOpen: Boolean = false,
    val requestedTheme: AppTheme? = null
)

sealed interface ThemeSelectorUiEvent {
    data object Open : ThemeSelectorUiEvent
    data object Dismiss : ThemeSelectorUiEvent
    data class Select(val theme: AppTheme) : ThemeSelectorUiEvent
    data object Retry : ThemeSelectorUiEvent
}

class ThemeSelectorViewModel(
    private val repository: AppThemeRepository
) : ViewModel() {

    private val local = MutableStateFlow(ThemeSelectorUiState())

    val uiState = combine(local, repository.state) { selector, themeState ->
        selector.copy(themeState = themeState)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = local.value.copy(themeState = repository.state.value)
    )

    fun onEvent(event: ThemeSelectorUiEvent) {
        when (event) {
            ThemeSelectorUiEvent.Open -> local.update { it.copy(isOpen = true) }
            ThemeSelectorUiEvent.Dismiss -> if (!repository.state.value.isSaving) {
                local.update { it.copy(isOpen = false) }
            }
            is ThemeSelectorUiEvent.Select -> select(event.theme)
            ThemeSelectorUiEvent.Retry -> {
                val requested = local.value.requestedTheme
                if (repository.state.value.error == ThemeError.SAVE && requested != null) {
                    select(requested)
                } else {
                    viewModelScope.launch { repository.refresh() }
                }
            }
        }
    }

    private fun select(theme: AppTheme) {
        if (repository.state.value.isLoading || repository.state.value.isSaving) return
        local.update { it.copy(requestedTheme = theme) }
        viewModelScope.launch {
            if (repository.select(theme) && repository.state.value.error == null) {
                local.update { it.copy(isOpen = false, requestedTheme = null) }
            }
        }
    }
}
