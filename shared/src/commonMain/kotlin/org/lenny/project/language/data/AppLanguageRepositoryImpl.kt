package org.lenny.project.language.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.language.domain.*
import org.lenny.project.profile.domain.ProfileAccountRepository

class AppLanguageRepositoryImpl(
    private val preferences: AppLanguagePreferences,
    private val accounts: ProfileAccountRepository,
    private val session: SessionManager,
    private val onLocalPreferenceMutation: (() -> Unit)? = null
) : AppLanguageRepository {
    private val mutableState = MutableStateFlow(AppLanguageState())
    override val state = mutableState.asStateFlow()
    private val operations = Mutex()
    private var activation = 0L

    private fun isCurrent(accountId: String, expectedActivation: Long) =
        activation == expectedActivation && state.value.accountId == accountId && session.currentUser.value?.id == accountId

    override suspend fun activate(accountId: String?) = activate(accountId, syncRemote = true)

    override suspend fun activate(accountId: String?, syncRemote: Boolean) {
        val active = ++activation
        mutableState.value = AppLanguageState(accountId = accountId, isLoading = syncRemote && accountId != null)
        if (accountId == null) {
            try {
                val guest = preferences.readGuestLanguage()
                if (activation == active && state.value.accountId == null && guest != null) {
                    mutableState.update { it.copy(language = guest) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Default to English if guest preference cache is unreadable.
            }
            return
        }
        try {
            val cached = preferences.read(accountId)
            if (isCurrent(accountId, active) && cached != null) {
                mutableState.update { it.copy(language = cached) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The remote account preference can still restore the language.
        }
        if (syncRemote && isCurrent(accountId, active)) refresh()
    }

    override suspend fun refresh() {
        val accountId = state.value.accountId ?: return
        val active = activation
        operations.withLock {
            if (!isCurrent(accountId, active)) return
            mutableState.update { it.copy(isLoading = true, error = null) }
            try {
                val saved = accounts.getPreferences()
                val language = requireNotNull(AppLanguage.fromCode(saved.preferredLanguage))
                confirm(accountId, language, active)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isCurrent(accountId, active)) mutableState.update { it.copy(error = LanguageError.LOAD) }
            } finally {
                if (isCurrent(accountId, active)) mutableState.update { it.copy(isLoading = false) }
            }
        }
    }

    override suspend fun select(language: AppLanguage): Boolean {
        val current = state.value
        val active = activation
        if (current.isLoading || current.isSaving) return false
        val accountId = current.accountId
        if (accountId == null) {
            if (current.language == language && current.error == null) return true
            return operations.withLock {
                if (activation != active || state.value.accountId != null) return@withLock false
                mutableState.update { it.copy(isSaving = true, error = null) }
                try {
                    preferences.writeGuestLanguage(language)
                    if (activation == active && state.value.accountId == null) {
                        mutableState.update { it.copy(language = language, error = null) }
                    }
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    if (activation == active && state.value.accountId == null) {
                        mutableState.update { it.copy(error = LanguageError.CACHE) }
                    }
                    false
                } finally {
                    if (activation == active && state.value.accountId == null) {
                        mutableState.update { it.copy(isSaving = false) }
                    }
                }
            }
        }
        return operations.withLock {
            if (!isCurrent(accountId, active)) return@withLock false
            if (state.value.language == language && state.value.error == null) return@withLock true
            mutableState.update { it.copy(isSaving = true, error = null) }
            onLocalPreferenceMutation?.invoke()
            try {
                // Read cached notification flags first; only fetch remotely if not yet cached.
                val original = preferences.readProfilePreferences(accountId) ?: accounts.getPreferences()
                if (!isCurrent(accountId, active)) return@withLock false
                val saved = accounts.savePreferences(original.copy(preferredLanguage = language.accountCode))
                check(AppLanguage.fromCode(saved.preferredLanguage) == language)
                if (!isCurrent(accountId, active)) return@withLock false
                confirm(accountId, language, active, saved)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isCurrent(accountId, active)) mutableState.update { it.copy(error = LanguageError.SAVE) }
                false
            } finally {
                if (isCurrent(accountId, active)) mutableState.update { it.copy(isSaving = false) }
            }
        }
    }

    override suspend fun acceptConfirmedPreference(accountId: String, code: String, expectedState: AppLanguageState?) {
        val language = AppLanguage.fromCode(code) ?: return
        val active = activation
        operations.withLock {
            if (expectedState != null && state.value != expectedState) return@withLock
            if (isCurrent(accountId, active)) confirm(accountId, language, active)
        }
    }

    private suspend fun confirm(
        accountId: String,
        language: AppLanguage,
        active: Long,
        confirmedPreferences: org.lenny.project.profile.domain.ProfilePreferences? = null
    ) {
        if (!isCurrent(accountId, active)) return
        var cacheFailed = false
        try {
            if (confirmedPreferences != null) {
                preferences.writeProfilePreferences(accountId, confirmedPreferences)
            } else {
                preferences.write(accountId, language)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            cacheFailed = true
        }
        if (isCurrent(accountId, active)) {
            mutableState.update { it.copy(language = language, error = if (cacheFailed) LanguageError.CACHE else null) }
        }
    }
}
