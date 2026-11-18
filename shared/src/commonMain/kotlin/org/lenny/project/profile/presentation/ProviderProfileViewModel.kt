package org.lenny.project.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.profile.domain.*
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.navigation.session.MainSessionStore

class ProviderProfileViewModel(
    private val repository: ProviderProfileRepository,
    accountRepository: ProfileAccountRepository,
    private val session: SessionManager,
    languages: AppLanguageRepository? = null,
    store: MainSessionStore? = null
) : ViewModel() {
    private val accountId = session.currentUser.value?.id
    private val state = MutableStateFlow(ProviderProfileUiState())
    val uiState = combine(state, session.currentUser) { profile, user ->
        val photoUrl = if (user != null && user.id == accountId) {
            profile.original?.profilePhotoUrl?.trim()?.takeIf(String::isNotBlank)
                ?: user.profilePhotoUrl?.trim()?.takeIf(String::isNotBlank)
        } else null
        profile.copy(profilePhotoUrl = photoUrl)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), state.value)
    private val effectChannel = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    val account = ProfileAccountController(
        accountRepository, ProfileRole.PROVIDER, viewModelScope, languages, accountId, store?.appPreferencesFlow
    )

    init { load() }

    fun onEvent(event: ProviderProfileUiEvent) {
        when (event) {
            is ProviderProfileUiEvent.DraftChanged -> if (!state.value.isLoading && !state.value.isSaving) {
                val original = state.value.original ?: return
                state.update { it.copy(draft = event.draft.copy(email = original.email, phone = original.phone.orEmpty(),
                    serviceCategory = "", projectsServedPerYear = ""), error = null, fieldErrors = emptyMap()) }
            }
            ProviderProfileUiEvent.Save -> save()
            ProviderProfileUiEvent.Retry -> if (!state.value.isSaving && !state.value.hasUnsavedChanges) load()
            ProviderProfileUiEvent.Discard -> state.value.original?.let { original -> state.update { it.copy(draft = original.draft(), fieldErrors = emptyMap(), error = null) } }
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
                check(session.currentUser.value?.id == accountId)
                state.value = ProviderProfileUiState(original = profile, draft = profile.draft(), isLoading = false)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { it.copy(isLoading = false, error = e.profileError()) }
            } finally { loading = false }
        }
    }

    private fun save() {
        val current = state.value
        val original = current.original ?: return
        if (current.isLoading || current.isSaving || !current.hasUnsavedChanges) return
        val skills = if (current.draft.skills == original.draft().skills) original.skills else current.draft.skills.split(',').map(String::trim).filter(String::isNotEmpty).distinct()
        val years = current.draft.yearsExperience.toIntOrNull()
        val errors = buildMap {
            if (current.draft.fullName.trim().length !in 2..160) put("fullName", ProfileError.INVALID_NAME)
            if (current.draft.location.trim().length !in 2..160) put("location", ProfileError.INVALID_AREA)
            if (current.draft.bio.trim().length !in 20..4000) put("bio", ProfileError.INVALID_BIO)
            if (years == null || years !in 0..80) put("yearsExperience", ProfileError.INVALID_YEARS)
            if (skills.size > 30) put("skills", ProfileError.INVALID_SKILLS)
        }
        state.update { it.copy(fieldErrors = errors) }
        if (errors.isNotEmpty()) return
        state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                check(session.currentUser.value?.id == accountId)
                val saved = repository.saveProfile(original.copy(
                    fullName = if (current.draft.fullName == original.fullName) original.fullName else current.draft.fullName.trim(),
                    serviceArea = if (current.draft.location == original.serviceArea) original.serviceArea else current.draft.location.trim(),
                    experienceYears = requireNotNull(years), skills = skills,
                    professionalDescription = if (current.draft.bio == original.professionalDescription) original.professionalDescription else current.draft.bio.trim()))
                check(session.currentUser.value?.id == accountId)
                state.update { it.copy(original = saved, draft = saved.draft(), isSaving = false, fieldErrors = emptyMap()) }
                effectChannel.send(ProfileEffect.Saved)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { state.update { it.copy(isSaving = false, error = e.profileError(saving = true)) } }
        }
    }
}
