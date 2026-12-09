package org.lenny.project.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.domain.MessagingResult
import org.lenny.project.messaging.domain.UserBlock
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.navigation.session.resolveActiveRole
import org.lenny.project.profile.domain.ProfileAccountRepository
import org.lenny.project.profile.domain.ProfilePreferences
import org.lenny.project.profile.domain.ProfileRequestException
import org.lenny.project.providers.domain.repository.ProvidersRepository

data class SettingsUiState(
    val preferences: ProfileSection<ProfilePreferences> = ProfileSection(),
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: ProfileError? = null,
    val showMarketplaceModeSwitch: Boolean = false,
    val isCustomerMode: Boolean = false,
    val isSwitchingMarketplaceMode: Boolean = false,
    val marketplaceModeError: Boolean = false,
    val blockedUsers: List<UserBlock> = emptyList(),
    val isLoadingBlockedUsers: Boolean = false,
    val blockedUsersError: Boolean = false,
    val unblockingAccountId: String? = null,
    val unblockError: Boolean = false
) {
    val isBusy: Boolean get() = preferences.isSaving || isDeletingAccount || isSwitchingMarketplaceMode
}

sealed interface SettingsUiEvent {
    data object RetryPreferences : SettingsUiEvent
    data class PreferencesChanged(val value: ProfilePreferences) : SettingsUiEvent
    data object SavePreferences : SettingsUiEvent
    data object DiscardPreferences : SettingsUiEvent
    data object DeleteAccount : SettingsUiEvent
    data object ClearDeleteAccountError : SettingsUiEvent
    data class ToggleMarketplaceMode(val browseAsCustomer: Boolean) : SettingsUiEvent
    data object ClearMarketplaceModeError : SettingsUiEvent
    data object LoadBlockedUsers : SettingsUiEvent
    data class UnblockUser(val accountId: String) : SettingsUiEvent
}

sealed interface SettingsEffect {
    data object PreferencesSaved : SettingsEffect
    data object AccountDeleted : SettingsEffect
}

/** Manages account settings, preferences, and account deletion independently from profile edits. */
class SettingsViewModel(
    private val repository: ProfileAccountRepository,
    session: SessionManager,
    private val languages: AppLanguageRepository? = null,
    store: MainSessionStore? = null,
    private val messagingRepository: MessagingRepository? = null,
    private val providersRepository: ProvidersRepository? = null
) : ViewModel() {
    private val accountId = session.currentUser.value?.id
    private val cachedAppPreferences = store?.appPreferencesFlow
    private val state = MutableStateFlow(
        SettingsUiState(
            showMarketplaceModeSwitch = session.currentUser.value?.canSwitchModes == true,
            isCustomerMode = session.currentUser.value?.resolveActiveRole(
                cachedAppPreferences?.value?.takeIf { it.accountId == accountId }?.selectedRole
            ) == AccountRole.CUSTOMER
        )
    )
    val uiState = state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), state.value)
    private val effectChannel = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        val initialCached = cachedAppPreferences?.value?.takeIf { it.accountId == accountId }?.profilePreferences
        if (initialCached != null) {
            state.update {
                it.copy(preferences = ProfileSection(original = initialCached, draft = initialCached, isLoading = false))
            }
        }
        loadPreferences()
        viewModelScope.launch {
            session.currentUser.collect { user ->
                state.update {
                    it.copy(
                        showMarketplaceModeSwitch = user?.canSwitchModes == true,
                        isCustomerMode = if (it.isSwitchingMarketplaceMode) it.isCustomerMode else
                            user?.resolveActiveRole(cachedAppPreferences?.value?.selectedRole) == AccountRole.CUSTOMER
                    )
                }
            }
        }
        if (cachedAppPreferences != null) {
            viewModelScope.launch {
                cachedAppPreferences.collect { prefs ->
                    if (prefs.accountId != accountId) return@collect
                    state.update { current ->
                        val updatedMode = if (current.isSwitchingMarketplaceMode) {
                            current.isCustomerMode
                        } else {
                            prefs.selectedRole == AccountRole.CUSTOMER
                        }
                        val cached = prefs.profilePreferences
                        val updatedPrefs = if (cached == null || current.preferences.isDirty || current.preferences.isSaving) {
                            current.preferences
                        } else {
                            ProfileSection(original = cached, draft = cached, isLoading = false)
                        }
                        current.copy(preferences = updatedPrefs, isCustomerMode = updatedMode)
                    }
                }
            }
        }
        if (languages != null) {
            viewModelScope.launch {
                languages.state.collect { language ->
                    if (language.accountId != accountId || language.isLoading || language.isSaving) return@collect
                    state.update { current ->
                        val section = current.preferences
                        if (section.isDirty || section.isLoading || section.isSaving || section.original == null) current
                        else {
                            val updated = section.original.copy(preferredLanguage = language.language.accountCode)
                            current.copy(preferences = section.copy(original = updated, draft = updated))
                        }
                    }
                }
            }
        }
    }

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            SettingsUiEvent.RetryPreferences -> loadPreferences()
            is SettingsUiEvent.PreferencesChanged -> {
                val current = state.value.preferences
                if (current.original == null || current.isLoading || current.isSaving) return
                state.update { it.copy(preferences = current.copy(draft = event.value, error = null)) }
            }
            SettingsUiEvent.SavePreferences -> savePreferences()
            SettingsUiEvent.DiscardPreferences -> state.update {
                it.copy(preferences = it.preferences.copy(draft = it.preferences.original, error = null))
            }
            SettingsUiEvent.DeleteAccount -> deleteAccount()
            SettingsUiEvent.ClearDeleteAccountError -> state.update { it.copy(deleteAccountError = null) }
            is SettingsUiEvent.ToggleMarketplaceMode -> toggleMarketplaceMode(event.browseAsCustomer)
            SettingsUiEvent.ClearMarketplaceModeError -> state.update { it.copy(marketplaceModeError = false) }
            SettingsUiEvent.LoadBlockedUsers -> loadBlockedUsers()
            is SettingsUiEvent.UnblockUser -> unblockUser(event.accountId)
        }
    }

    private fun toggleMarketplaceMode(browseAsCustomer: Boolean) {
        val current = state.value
        if (!current.showMarketplaceModeSwitch || current.isSwitchingMarketplaceMode || current.isDeletingAccount) return
        val targetMode = if (browseAsCustomer) AccountRole.CUSTOMER else AccountRole.SERVICE_PROVIDER
        state.update { it.copy(isSwitchingMarketplaceMode = true, marketplaceModeError = false) }
        viewModelScope.launch {
            try {
                repository.switchMarketplaceMode(targetMode)
                state.update {
                    it.copy(
                        isCustomerMode = browseAsCustomer,
                        isSwitchingMarketplaceMode = false,
                        marketplaceModeError = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                state.update {
                    it.copy(
                        isSwitchingMarketplaceMode = false,
                        marketplaceModeError = true
                    )
                }
            }
        }
    }

    private fun loadPreferences() {
        val current = state.value.preferences
        if (current.original != null || current.isSaving || current.isLoading) return
        state.update { it.copy(preferences = it.preferences.copy(isLoading = true, error = null)) }
        viewModelScope.launch {
            try {
                val before = languages?.state?.value
                val saved = repository.getPreferences().also { loaded ->
                    if (before != null) {
                        accountId?.let { id -> languages.acceptConfirmedPreference(id, loaded.preferredLanguage, before) }
                    }
                }
                state.update { it.copy(preferences = ProfileSection(original = saved, draft = saved, isLoading = false)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update {
                    it.copy(preferences = it.preferences.copy(isLoading = false, error = e.profileError(missingProfile = false)))
                }
            }
        }
    }

    private fun savePreferences() {
        val current = state.value.preferences
        val draft = current.draft ?: return
        if (!current.isDirty || current.isSaving || current.isLoading) return
        state.update { it.copy(preferences = current.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            try {
                val saved = repository.savePreferences(draft).also { result ->
                    accountId?.let { id -> languages?.acceptConfirmedPreference(id, result.preferredLanguage) }
                }
                state.update { it.copy(preferences = ProfileSection(original = saved, draft = saved, isLoading = false)) }
                effectChannel.send(SettingsEffect.PreferencesSaved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update {
                    it.copy(
                        preferences = it.preferences.copy(
                            isSaving = false,
                            error = e.profileError(saving = true, missingProfile = false)
                        )
                    )
                }
            }
        }
    }

    private fun deleteAccount() {
        if (state.value.isDeletingAccount) return
        state.update { it.copy(isDeletingAccount = true, deleteAccountError = null) }
        viewModelScope.launch {
            try {
                repository.deleteAccount()
                state.update { it.copy(isDeletingAccount = false) }
                effectChannel.send(SettingsEffect.AccountDeleted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = if (e is ProfileRequestException && e.status in setOf(404, 405, 501, 503)) {
                    ProfileError.UNAVAILABLE
                } else {
                    ProfileError.DELETE_FAILED
                }
                state.update { it.copy(isDeletingAccount = false, deleteAccountError = error) }
            }
        }
    }

    private fun loadBlockedUsers() {
        val messaging = messagingRepository ?: return
        if (state.value.isLoadingBlockedUsers) return
        state.update { it.copy(isLoadingBlockedUsers = true, blockedUsersError = false, unblockError = false) }
        viewModelScope.launch {
            when (val result = messaging.getBlockedUsers()) {
                is MessagingResult.Success -> {
                    val blocks = resolveBlockedUserNames(messaging, result.data)
                    state.update {
                        it.copy(
                            blockedUsers = blocks,
                            isLoadingBlockedUsers = false,
                            blockedUsersError = false
                        )
                    }
                }
                is MessagingResult.Failure -> state.update {
                    it.copy(isLoadingBlockedUsers = false, blockedUsersError = true)
                }
            }
        }
    }

    private suspend fun resolveBlockedUserNames(
        messaging: MessagingRepository,
        blocks: List<UserBlock>
    ): List<UserBlock> {
        if (blocks.none { it.blockedAccountName.isNullOrBlank() }) return blocks
        val conversations = (messaging.loadConversations() as? MessagingResult.Success)
            ?.data
            .orEmpty()
        val namesFromConversations = mutableMapOf<String, String>()
        conversations.forEach { conv ->
            val name = conv.counterpartName?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            val counterpartId = if (conv.customerId == accountId) conv.providerId else conv.customerId
            if (counterpartId.isNotBlank() && counterpartId !in namesFromConversations) {
                namesFromConversations[counterpartId] = name
            }
        }
        return blocks.map { block ->
            if (!block.blockedAccountName.isNullOrBlank()) return@map block
            val resolved = namesFromConversations[block.blockedAccountId]
                ?: providersRepository?.getProvider(block.blockedAccountId)?.getOrNull()
                    ?.let { p -> p.name.takeIf { p.hasPublicName && it.isNotBlank() }?.trim() }
            block.copy(blockedAccountName = resolved)
        }
    }

    private fun unblockUser(accountId: String) {
        val messaging = messagingRepository ?: return
        if (state.value.unblockingAccountId != null) return
        state.update { it.copy(unblockingAccountId = accountId, unblockError = false) }
        viewModelScope.launch {
            when (messaging.unblockUser(accountId)) {
                is MessagingResult.Success -> state.update { current ->
                    current.copy(
                        blockedUsers = current.blockedUsers.filterNot { it.blockedAccountId == accountId },
                        unblockingAccountId = null,
                        unblockError = false
                    )
                }
                is MessagingResult.Failure -> state.update {
                    it.copy(unblockingAccountId = null, unblockError = true)
                }
            }
        }
    }
}
