package org.lenny.project.home.presentation.customerhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.navigation.session.MainSessionStore

class CustomerHomeViewModel(
    private val repository: CustomerHomeRepository,
    store: MainSessionStore? = null
) : ViewModel() {
    private val _state = MutableStateFlow(CustomerHomeUiState())
    val uiState: StateFlow<CustomerHomeUiState> = _state.asStateFlow()
    private var profileJob: Job? = null
    private var categoriesJob: Job? = null

    init {
        if (store != null) {
            viewModelScope.launch {
                combine(store.authUserFlow, store.appPreferencesFlow) { user, prefs ->
                    user to prefs
                }.collect { (user, prefs) ->
                    if (user == null) return@collect
                    _state.update { current ->
                        current.copy(
                            header = current.header.copy(
                                fullName = user.fullName?.trim()?.takeIf(String::isNotBlank) ?: current.header.fullName,
                                language = prefs.preferredLanguage.code,
                                location = prefs.customerServiceArea?.name?.takeIf(String::isNotBlank) ?: current.header.location
                            ),
                            isLoadingProfile = false,
                            profileLoadFailed = false
                        )
                    }
                }
            }
            viewModelScope.launch {
                repository.observeCategories().collect { categories ->
                    _state.update { current ->
                        current.copy(
                            categories = categories,
                            isLoadingCategories = false,
                            categoriesLoadFailed = false,
                            hasCompletedInitialLoad = true
                        )
                    }
                }
            }
        }
        loadProfile()
        loadCategories()
    }

    fun onEvent(event: CustomerHomeUiEvent) {
        if (_state.value.navigation == CustomerHomeNavigation.Logout) return
        when (event) {
            CustomerHomeUiEvent.LogoutClicked -> navigate(CustomerHomeNavigation.Logout)
            CustomerHomeUiEvent.Refresh -> { loadProfile(); loadCategories() }
            CustomerHomeUiEvent.RetryProfile -> loadProfile()
            CustomerHomeUiEvent.RetryCategories -> loadCategories()
            CustomerHomeUiEvent.PostJobClicked -> navigate(CustomerHomeNavigation.PostJob)
            CustomerHomeUiEvent.FindProviderClicked -> navigate(CustomerHomeNavigation.FindProvider)
            is CustomerHomeUiEvent.JobClicked -> navigate(CustomerHomeNavigation.OpenJob(event.job))
            is CustomerHomeUiEvent.CategoryClicked -> {
                if (event.category in _state.value.categories) {
                    navigate(CustomerHomeNavigation.OpenCategory(event.category.englishName))
                }
            }
        }
    }

    fun takeNavigation(): CustomerHomeNavigation? =
        _state.getAndUpdate { it.copy(navigation = null) }.navigation

    private fun navigate(destination: CustomerHomeNavigation) {
        _state.update { it.copy(navigation = destination) }
    }

    private fun loadProfile() {
        if (profileJob?.isActive == true) return
        profileJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingProfile = true, profileLoadFailed = false) }
            try {
                val saved = repository.getSavedHeader()
                _state.update { state ->
                    state.copy(header = saved.copy(
                        fullName = state.header.fullName?.takeIf(String::isNotBlank) ?: saved.fullName,
                        location = state.header.location?.takeIf(String::isNotBlank) ?: saved.location
                    ))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(profileLoadFailed = true) }
            }
            try {
                val profile = repository.getProfileHeader()
                println(">>> [CustomerHomeViewModel loadProfile]: profile.fullName=${profile.fullName}, profile.location=${profile.location}")
                _state.update {
                    it.copy(header = it.header.copy(
                        fullName = profile.fullName?.takeIf(String::isNotBlank) ?: it.header.fullName,
                        location = profile.location?.takeIf(String::isNotBlank) ?: it.header.location
                    ))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println(">>> [CustomerHomeViewModel loadProfile getProfileHeader failed]: ${e.message}")
                _state.update { it.copy(profileLoadFailed = true) }
            } finally {
                _state.update { it.copy(
                    isLoadingProfile = false,
                    hasCompletedInitialLoad = it.hasCompletedInitialLoad || !it.isLoadingCategories
                ) }
            }
        }
    }

    private fun loadCategories() {
        if (categoriesJob?.isActive == true) return
        categoriesJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingCategories = true, categoriesLoadFailed = false) }
            try {
                val categories = repository.getCategories()
                _state.update { it.copy(categories = categories) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(categoriesLoadFailed = true) }
            } finally {
                _state.update { it.copy(
                    isLoadingCategories = false,
                    hasCompletedInitialLoad = it.hasCompletedInitialLoad || !it.isLoadingProfile
                ) }
            }
        }
    }
}
