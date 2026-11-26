package org.lenny.project.theme.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.lenny.project.theme.domain.AppTheme
import org.lenny.project.theme.domain.AppThemePreferences
import org.lenny.project.theme.domain.AppThemeRepository
import org.lenny.project.theme.domain.AppThemeState
import org.lenny.project.theme.domain.ThemeError

class AppThemeRepositoryImpl(
    private val preferences: AppThemePreferences
) : AppThemeRepository {

    private val _state = MutableStateFlow(AppThemeState())
    override val state: StateFlow<AppThemeState> = _state.asStateFlow()

    override suspend fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        try {
            val saved = preferences.read() ?: AppTheme.SYSTEM
            _state.update { it.copy(theme = saved, isLoading = false, error = null) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            _state.update { it.copy(isLoading = false, error = ThemeError.LOAD) }
        }
    }

    override suspend fun select(theme: AppTheme): Boolean {
        val previous = _state.value.theme
        _state.update { it.copy(theme = theme, isSaving = true, error = null) }
        return try {
            preferences.write(theme)
            _state.update { it.copy(theme = theme, isSaving = false, error = null) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            _state.update { it.copy(theme = previous, isSaving = false, error = ThemeError.SAVE) }
            false
        }
    }
}
