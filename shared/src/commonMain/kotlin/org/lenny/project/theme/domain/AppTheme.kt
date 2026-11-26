package org.lenny.project.theme.domain

import kotlinx.coroutines.flow.StateFlow

enum class AppTheme(val code: String) {
    SYSTEM("system"),
    LIGHT_MAIN("light_main"),
    LIGHT_ALT("light_alt"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppTheme? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class ThemeError {
    LOAD,
    SAVE
}

data class AppThemeState(
    val theme: AppTheme = AppTheme.SYSTEM,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: ThemeError? = null
)

interface AppThemePreferences {
    suspend fun read(): AppTheme?
    suspend fun write(theme: AppTheme)
}

interface AppThemeRepository {
    val state: StateFlow<AppThemeState>
    suspend fun refresh()
    suspend fun select(theme: AppTheme): Boolean
}
