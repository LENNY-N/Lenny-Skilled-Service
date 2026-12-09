package org.lenny.project.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.profile.domain.*
import org.lenny.project.setup.domain.model.CustomerProfile
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.navigation.session.MainSessionStore

class CustomerProfileViewModel(
    private val repository: CustomerProfileRepository,
    accountRepository: ProfileAccountRepository,
    private val session: SessionManager,
    languages: AppLanguageRepository? = null,
    private val store: MainSessionStore? = null
) : ViewModel() {
    private val accountId = session.currentUser.value?.id
    private val state = MutableStateFlow(buildInitialState())
    val uiState = state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), state.value)
    private val effectChannel = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    val account = ProfileAccountController(
        accountRepository,
        ProfileRole.CUSTOMER,
        viewModelScope,
        languages,
        accountId,
        store?.appPreferencesFlow
    )

    init {
        viewModelScope.launch {
            try {
                val districts = repository.getDistricts()
                state.update { current ->
                    val combined =
                        (districts + listOfNotNull(current.original?.serviceArea)).distinctBy { it.id }
                    current.copy(districts = combined)
                }
            } catch (_: Exception) {
            }
        }
        load()
    }

    private fun buildInitialState(): CustomerProfileUiState {
        val user = session.currentUser.value ?: return CustomerProfileUiState()
        val prefs = store?.appPreferencesFlow?.value
        val profile = CustomerProfile(
            accountId = user.id,
            fullName = user.fullName,
            email = user.email,
            phone = user.phone,
            emailVerified = user.contactVerification.emailVerified,
            phoneVerified = user.contactVerification.phoneVerified,
            serviceArea = prefs?.customerServiceArea,
            preferredLanguage = prefs?.preferredLanguage?.code ?: "en",
            profilePhotoUrl = user.profilePhotoUrl,
            profilePhotoBytes = user.profilePhotoBytes
        )
        return CustomerProfileUiState(
            original = profile,
            draft = profile.draft(),
            isLoading = false
        )
    }

    fun onEvent(event: CustomerProfileUiEvent) {
        when (event) {
            is CustomerProfileUiEvent.DraftChanged -> if (!state.value.isLoading && !state.value.isSaving) {
                println(">>> [PROFILE] Draft changed: name='${event.draft.fullName}', location='${event.draft.location}', serviceAreaId='${event.draft.serviceAreaId}'")
                val original = state.value.original ?: return
                state.update {
                    it.copy(
                        draft = event.draft.copy(
                            email = original.email.orEmpty(),
                            phone = original.phone.orEmpty()
                        ), error = null, fieldErrors = emptyMap()
                    )
                }
            }

            CustomerProfileUiEvent.Save -> {
                println(">>> [PROFILE] Save event received. hasUnsavedChanges=${state.value.hasUnsavedChanges}, isSaving=${state.value.isSaving}")
                save()
            }

            CustomerProfileUiEvent.Retry -> if (!state.value.isSaving && !state.value.hasUnsavedChanges) load()
            CustomerProfileUiEvent.Refresh -> refresh()
            CustomerProfileUiEvent.Discard -> state.value.original?.let { original ->
                state.update {
                    it.copy(
                        draft = original.draft(),
                        fieldErrors = emptyMap(),
                        error = null
                    )
                }
            }
        }
    }

    private var loading = false
    private fun refresh() {
        if (loading || state.value.isSaving || account.currentState.isBusy) return
        account.onEvent(ProfileAccountUiEvent.Retry)
        load(isPullRefresh = true)
    }

    private fun load(isPullRefresh: Boolean = false) {
        if (loading) return
        loading = true
        state.update {
            it.copy(
                isLoading = it.original == null,
                isRefreshing = isPullRefresh,
                isLoadingDetails = true,
                error = if (it.original == null) null else it.error
            )
        }
        viewModelScope.launch {
            try {
                val profile = repository.getProfile()
                val districts =
                    (repository.getDistricts() + listOfNotNull(profile.serviceArea)).distinctBy { it.id }
                check(session.currentUser.value?.id == accountId)
                state.update { current ->
                    val newDraft = if (current.hasUnsavedChanges) current.draft else profile.draft()
                    current.copy(
                        original = profile,
                        draft = newDraft,
                        districts = districts,
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingDetails = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update {
                    if (it.original == null) it.copy(isLoading = false, isRefreshing = false, isLoadingDetails = false, error = e.profileError())
                    else it.copy(isRefreshing = false, isLoadingDetails = false)
                }
            } finally {
                loading = false
                if (isPullRefresh) state.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private fun save() {
        val current = state.value
        val original = current.original ?: return
        if (current.isLoading || current.isSaving || !current.hasUnsavedChanges) return
        val errors = buildMap {
            if (current.draft.fullName.trim().length !in 2..160) put(
                "fullName",
                ProfileError.INVALID_NAME
            )
            if (current.draft.serviceAreaId == null || current.districts.none { it.id == current.draft.serviceAreaId }) put(
                "location",
                ProfileError.INVALID_AREA
            )
            if (original.email.isNullOrBlank() || original.preferredLanguage.isNullOrBlank()) put(
                "email",
                ProfileError.INVALID_CONTACT
            )
        }
        state.update { it.copy(fieldErrors = errors) }
        if (errors.isNotEmpty()) return
        state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                check(session.currentUser.value?.id == accountId)
                val name =
                    if (current.draft.fullName == original.fullName) current.draft.fullName else current.draft.fullName.trim()
                val saved = repository.saveProfile(
                    CustomerProfileUpdate(
                        name,
                        requireNotNull(original.email),
                        original.phone,
                        requireNotNull(original.preferredLanguage),
                        requireNotNull(current.draft.serviceAreaId),
                        dateOfBirth = original.dateOfBirth,
                        gender = original.gender
                    )
                )
                check(session.currentUser.value?.id == accountId)
                val finalProfile = if (saved.profilePhotoBytes == null) {
                    saved.copy(profilePhotoBytes = original.profilePhotoBytes)
                } else saved
                state.update {
                    it.copy(
                        original = finalProfile,
                        draft = finalProfile.draft(),
                        isSaving = false,
                        fieldErrors = emptyMap()
                    )
                }
                effectChannel.send(ProfileEffect.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(isSaving = false, error = e.profileError(saving = true)) }
            }
        }
    }
}
