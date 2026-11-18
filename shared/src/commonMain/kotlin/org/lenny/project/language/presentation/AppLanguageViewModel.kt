package org.lenny.project.language.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.navigation.session.MainSessionStore

class AppLanguageViewModel(
    repository: AppLanguageRepository,
    session: SessionManager,
    store: MainSessionStore? = null
) : ViewModel() {
    val uiState = repository.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.state.value)

    init {
        if (store == null) {
            viewModelScope.launch {
                session.currentUser.map { it?.id }.distinctUntilChanged().collectLatest { id ->
                    repository.activate(id)
                }
            }
        }
    }
}
