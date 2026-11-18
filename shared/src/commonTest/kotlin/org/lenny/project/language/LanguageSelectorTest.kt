package org.lenny.project.language

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.language.data.AppLanguageRepositoryImpl
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.presentation.*
import org.lenny.project.profile.domain.ProfileRole
import org.lenny.project.profile.presentation.ProfileAccountController
import org.lenny.project.profile.presentation.ProfileAccountUiEvent
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageSelectorTest {
    @Test fun savingProfilePreferencesAlsoChangesTheSharedAppLanguage() = runTest {
        val accounts = LanguageAccounts()
        val repository = AppLanguageRepositoryImpl(LanguageCache(), accounts, LanguageSession())
        repository.activate("one")
        val controller = ProfileAccountController(accounts, ProfileRole.CUSTOMER, backgroundScope, repository, "one")
        runCurrent()
        val original = assertNotNull(controller.currentState.preferences.draft)
        controller.onEvent(ProfileAccountUiEvent.PreferencesChanged(original.copy(preferredLanguage = "AM")))
        controller.onEvent(ProfileAccountUiEvent.SavePreferences)
        runCurrent()
        assertEquals(AppLanguage.AMHARIC, repository.state.value.language)
        assertEquals("AM", controller.currentState.preferences.original?.preferredLanguage)
        assertFalse(controller.currentState.preferences.isDirty)
    }

    @Test fun opensKeepsFailedSelectionForRetryAndClosesAfterSuccess() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val accounts = LanguageAccounts()
        val repository = AppLanguageRepositoryImpl(LanguageCache(), accounts, LanguageSession())
        repository.activate("one")
        val model = LanguageSelectorViewModel(repository)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        try {
            model.onEvent(LanguageSelectorUiEvent.Open)
            runCurrent()
            assertTrue(model.uiState.value.isOpen)
            accounts.failSave = true
            model.onEvent(LanguageSelectorUiEvent.Select(AppLanguage.AMHARIC))
            advanceUntilIdle()
            assertTrue(model.uiState.value.isOpen)
            assertEquals(AppLanguage.ENGLISH, model.uiState.value.language.language)
            accounts.failSave = false
            model.onEvent(LanguageSelectorUiEvent.Retry)
            advanceUntilIdle()
            assertFalse(model.uiState.value.isOpen)
            assertEquals(AppLanguage.AMHARIC, model.uiState.value.language.language)
        } finally {
            collector.cancelAndJoin()
            model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }
}
