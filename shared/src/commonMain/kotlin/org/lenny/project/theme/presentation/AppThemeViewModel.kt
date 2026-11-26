package org.lenny.project.theme.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lenny.project.theme.domain.AppThemeRepository

class AppThemeViewModel(
    private val repository: AppThemeRepository
) : ViewModel() {

    val uiState = repository.state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = repository.state.value
    )

    init {
        viewModelScope.launch {
            repository.refresh()
        }
    }
}
