package org.lenny.project.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.navigation.session.MainSessionStore

class CustomerProfileViewModel(
    private val repository: CustomerProfileRepository,
    accountRepository: ProfileAccountRepository,
    private val session: SessionManager,
    languages: AppLanguageRepository? = null,
    store: MainSessionStore? = null
) : ViewModel() {
    private val accountId = session.currentUser.value?.id
    private val state = MutableStateFlow(CustomerProfileUiState())
    val uiState = state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), state.value)
    private val effectChannel = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    val account = ProfileAccountController(
        accountRepository, ProfileRole.CUSTOMER, viewModelScope, languages, accountId, store?.appPreferencesFlow
    )

    init { load() }

    fun onEvent(event: CustomerProfileUiEvent) {
        when (event) {
            is CustomerProfileUiEvent.DraftChanged -> if (!state.value.isLoading && !state.value.isSaving) {
                val original = state.value.original ?: return
                state.update { it.copy(draft = event.draft.copy(email = original.email.orEmpty(), phone = original.phone.orEmpty()), error = null, fieldErrors = emptyMap()) }
            }
            CustomerProfileUiEvent.Save -> save()
            CustomerProfileUiEvent.Retry -> if (!state.value.isSaving && !state.value.hasUnsavedChanges) load()
            CustomerProfileUiEvent.Discard -> state.value.original?.let { original -> state.update { it.copy(draft = original.draft(), fieldErrors = emptyMap(), error = null) } }
        }
    }

    private var loading = false
    private fun load() {
        if (loading) return
        loading = true
        state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val profile = repository.getProfile()
                val districts = (repository.getDistricts() + listOfNotNull(profile.serviceArea)).distinctBy { it.id }
                check(session.currentUser.value?.id == accountId)
                state.value = CustomerProfileUiState(original = profile, draft = profile.draft(), districts = districts, isLoading = false)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { it.copy(isLoading = false, error = e.profileError()) }
            } finally { loading = false }
        }
    }

    private fun save() {
        val current = state.value
        val original = current.original ?: return
        if (current.isLoading || current.isSaving || !current.hasUnsavedChanges) return
        val errors = buildMap {
            if (current.draft.fullName.trim().length !in 2..160) put("fullName", ProfileError.INVALID_NAME)
            if (current.draft.serviceAreaId == null || current.districts.none { it.id == current.draft.serviceAreaId }) put("location", ProfileError.INVALID_AREA)
            if (original.email.isNullOrBlank() || original.preferredLanguage.isNullOrBlank()) put("email", ProfileError.INVALID_CONTACT)
        }
        state.update { it.copy(fieldErrors = errors) }
        if (errors.isNotEmpty()) return
        state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                check(session.currentUser.value?.id == accountId)
                val name = if (current.draft.fullName == original.fullName) current.draft.fullName else current.draft.fullName.trim()
                val saved = repository.saveProfile(CustomerProfileUpdate(name, requireNotNull(original.email),
                    original.phone, requireNotNull(original.preferredLanguage), requireNotNull(current.draft.serviceAreaId)))
                check(session.currentUser.value?.id == accountId)
                state.update { it.copy(original = saved, draft = saved.draft(), isSaving = false, fieldErrors = emptyMap()) }
                effectChannel.send(ProfileEffect.Saved)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { it.copy(isSaving = false, error = e.profileError(saving = true)) } }
        }
    }
}
