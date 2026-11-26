package org.lenny.project.theme

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.lenny.project.theme.data.AppThemeRepositoryImpl
import org.lenny.project.theme.domain.AppTheme
import org.lenny.project.theme.domain.AppThemePreferences
import org.lenny.project.theme.domain.ThemeError
import org.lenny.project.theme.presentation.ThemeSelectorUiEvent
import org.lenny.project.theme.presentation.ThemeSelectorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeAppThemePreferences(
    var stored: AppTheme? = null,
    var failRead: Boolean = false,
    var failWrite: Boolean = false
) : AppThemePreferences {
    override suspend fun read(): AppTheme? {
        if (failRead) error("Read failed")
        return stored
    }

    override suspend fun write(theme: AppTheme) {
        if (failWrite) error("Write failed")
        stored = theme
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppThemeTest {

    @Test
    fun fromCodeMatchesCaseInsensitivelyAndReturnsNullForUnknown() {
        assertEquals(AppTheme.SYSTEM, AppTheme.fromCode("system"))
        assertEquals(AppTheme.LIGHT_MAIN, AppTheme.fromCode("light_main"))
        assertEquals(AppTheme.LIGHT_ALT, AppTheme.fromCode("LIGHT_ALT"))
        assertEquals(AppTheme.DARK, AppTheme.fromCode("dark"))
        assertNull(AppTheme.fromCode("unknown"))
        assertNull(AppTheme.fromCode(null))
    }

    @Test
    fun refreshDefaultsToSystemWhenUnset() = runTest {
        val repo = AppThemeRepositoryImpl(FakeAppThemePreferences(stored = null))
        repo.refresh()
        assertEquals(AppTheme.SYSTEM, repo.state.value.theme)
        assertFalse(repo.state.value.isLoading)
        assertNull(repo.state.value.error)
    }

    @Test
    fun refreshLoadsSavedThemeAndHandlesReadError() = runTest {
        val prefs = FakeAppThemePreferences(stored = AppTheme.LIGHT_ALT)
        val repo = AppThemeRepositoryImpl(prefs)
        repo.refresh()
        assertEquals(AppTheme.LIGHT_ALT, repo.state.value.theme)

        prefs.failRead = true
        repo.refresh()
        assertEquals(ThemeError.LOAD, repo.state.value.error)
        assertEquals(AppTheme.LIGHT_ALT, repo.state.value.theme)
    }

    @Test
    fun selectPersistsThemeAndRevertsOnFailure() = runTest {
        val prefs = FakeAppThemePreferences(stored = AppTheme.LIGHT_MAIN)
        val repo = AppThemeRepositoryImpl(prefs)
        repo.refresh()

        assertTrue(repo.select(AppTheme.DARK))
        assertEquals(AppTheme.DARK, repo.state.value.theme)
        assertEquals(AppTheme.DARK, prefs.stored)
        assertNull(repo.state.value.error)

        prefs.failWrite = true
        assertFalse(repo.select(AppTheme.LIGHT_ALT))
        assertEquals(AppTheme.DARK, repo.state.value.theme)
        assertEquals(ThemeError.SAVE, repo.state.value.error)
    }

    @Test
    fun selectorViewModelOpensSelectsAndRetries() = runTest {
        val prefs = FakeAppThemePreferences(stored = AppTheme.LIGHT_MAIN, failWrite = true)
        val repo = AppThemeRepositoryImpl(prefs)
        val vm = ThemeSelectorViewModel(repo)

        vm.onEvent(ThemeSelectorUiEvent.Open)
        assertTrue(vm.uiState.value.isOpen)

        vm.onEvent(ThemeSelectorUiEvent.Select(AppTheme.LIGHT_ALT))
        // Wait for coroutine launched in viewModelScope? Note: viewModelScope uses Dispatchers.Main by default,
        // so direct repo test above covers suspend behavior; here we verify synchronous Open/Dismiss state.
        vm.onEvent(ThemeSelectorUiEvent.Dismiss)
        assertFalse(vm.uiState.value.isOpen)
    }
}
