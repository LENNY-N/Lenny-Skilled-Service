package org.lenny.project.home.presentation.providerhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.home.domain.model.ProviderHomeHeader
import org.lenny.project.home.domain.repository.ProviderHomeRepository
import org.lenny.project.navigation.session.MainSessionStore

class ProviderHomeViewModel(
    private val repository: ProviderHomeRepository? = null,
    private val store: MainSessionStore? = null
) : ViewModel() {
    private val _state = MutableStateFlow(ProviderHomeUiState())
    val uiState = _state.asStateFlow()
    private var savedHeader = ProviderHomeHeader()
    private var profileHeader = ProviderHomeHeader()
    private var profileJob: Job? = null

    init {
        val savedHeaders = if (store != null) {
            combine(store.authUserFlow, store.appPreferencesFlow) { user, prefs ->
                ProviderHomeHeader(
                    fullName = user?.fullName?.trim()?.takeIf(String::isNotBlank),
                    district = prefs.providerServiceAreaName?.trim()?.takeIf {
                        user != null && prefs.accountId == user.id && it.isNotBlank()
                    },
                    accountId = user?.id
                )
            }
        } else repository?.observeHeader()

        if (savedHeaders != null) {
            viewModelScope.launch {
                savedHeaders.collect { header ->
                    val accountChanged = header.accountId != savedHeader.accountId
                    val nameChanged = header.fullName != null && header.fullName != savedHeader.fullName
                    savedHeader = header
                    if (accountChanged) {
                        profileJob?.cancel()
                        profileHeader = ProviderHomeHeader()
                        _state.update { it.copy(
                            header = header,
                            isLoadingProfile = repository != null && header.accountId != null,
                            profileLoadFailed = false
                        ) }
                        loadProfile()
                    } else {
                        if (nameChanged) profileHeader = profileHeader.copy(fullName = header.fullName)
                        _state.update { it.copy(
                            header = mergedHeader(),
                            isLoadingProfile = profileJob?.isActive == true
                        ) }
                    }
                }
            }
        } else {
            _state.update { it.copy(isLoadingProfile = false) }
        }
    }

    fun onEvent(event: ProviderHomeUiEvent) {
        if (_state.value.navigation == ProviderHomeNavigation.Logout) return
        when (event) {
            ProviderHomeUiEvent.Refresh -> loadProfile(isPullRefresh = true)
            ProviderHomeUiEvent.RetryProfile -> loadProfile()
            is ProviderHomeUiEvent.TabSelected -> if (event.index in 0..1) {
                _state.update { it.copy(selectedTab = event.index) }
            }
            is ProviderHomeUiEvent.SearchQueryChanged -> {
                _state.update { it.copy(searchQuery = event.query) }
            }
            ProviderHomeUiEvent.ClearSearchClicked -> {
                _state.update { it.copy(searchQuery = "") }
            }
            is ProviderHomeUiEvent.JobClicked -> navigate(ProviderHomeNavigation.OpenJob(event.job))
            ProviderHomeUiEvent.ChangeDistrictClicked -> navigate(ProviderHomeNavigation.ChangeDistrict)
            ProviderHomeUiEvent.LogoutClicked -> navigate(ProviderHomeNavigation.Logout)
        }
    }

    fun takeNavigation(): ProviderHomeNavigation? =
        _state.getAndUpdate { it.copy(navigation = null) }.navigation

    private fun navigate(navigation: ProviderHomeNavigation) {
        _state.update { it.copy(navigation = navigation) }
    }

    private fun mergedHeader() = savedHeader.copy(
        fullName = profileHeader.fullName?.takeIf(String::isNotBlank) ?: savedHeader.fullName,
        district = profileHeader.district?.takeIf(String::isNotBlank) ?: savedHeader.district,
        serviceCategoryNames = profileHeader.serviceCategoryNames.ifEmpty { savedHeader.serviceCategoryNames }
    )

    private fun loadProfile(isPullRefresh: Boolean = false) {
        val repository = repository ?: return
        val accountId = savedHeader.accountId ?: return
        val nameAtRequest = savedHeader.fullName
        if (profileJob?.isActive == true) return
        profileJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoadingProfile = true,
                    isRefreshing = isPullRefresh,
                    profileLoadFailed = false
                )
            }
            try {
                val profile = repository.getProfileHeader(accountId)
                currentCoroutineContext().ensureActive()
                check(profile.accountId == accountId) { "Provider profile account mismatch" }
                val latestName = savedHeader.fullName?.takeIf { it != nameAtRequest }
                profileHeader = profile.copy(
                    fullName = latestName ?: profile.fullName?.takeIf(String::isNotBlank) ?: profileHeader.fullName,
                    district = profile.district?.takeIf(String::isNotBlank) ?: profileHeader.district
                )
                _state.update { it.copy(header = mergedHeader()) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                _state.update { it.copy(profileLoadFailed = true) }
            } finally {
                if (currentCoroutineContext().isActive && savedHeader.accountId == accountId) {
                    _state.update { it.copy(isLoadingProfile = false, isRefreshing = false) }
                } else if (isPullRefresh) {
                    _state.update { it.copy(isRefreshing = false) }
                }
            }
        }
    }
}
