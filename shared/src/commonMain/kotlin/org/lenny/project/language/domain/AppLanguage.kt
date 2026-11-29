package org.lenny.project.language.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import org.lenny.project.profile.domain.ProfilePreferences

enum class AppLanguage(val code: String, val accountCode: String) {
    ENGLISH("en", "EN"),
    AMHARIC("am", "AM");

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull {
            it.code.equals(code?.trim(), ignoreCase = true)
        }
    }
}

enum class LanguageError { LOAD, SAVE, CACHE }

data class AppLanguageState(
    val accountId: String? = null,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: LanguageError? = null
)

interface AppLanguagePreferences {
    suspend fun read(accountId: String): AppLanguage?
    suspend fun write(accountId: String, language: AppLanguage)
    suspend fun readGuestLanguage(): AppLanguage? = null
    suspend fun writeGuestLanguage(language: AppLanguage) {}
    suspend fun readProfilePreferences(accountId: String): ProfilePreferences? = null
    suspend fun writeProfilePreferences(accountId: String, preferences: ProfilePreferences) {
        AppLanguage.fromCode(preferences.preferredLanguage)?.let { write(accountId, it) }
    }
    fun observeProfilePreferences(accountId: String): Flow<ProfilePreferences?> = flow {
        emit(readProfilePreferences(accountId))
    }
    fun observeLanguage(accountId: String): Flow<AppLanguage?> = flow {
        emit(read(accountId))
    }
}

interface AppLanguageRepository {
    val state: StateFlow<AppLanguageState>
    suspend fun activate(accountId: String?)
    suspend fun activate(accountId: String?, syncRemote: Boolean) {
        activate(accountId)
    }
    suspend fun refresh()
    suspend fun select(language: AppLanguage): Boolean
    suspend fun acceptConfirmedPreference(accountId: String, code: String, expectedState: AppLanguageState? = null)
}
