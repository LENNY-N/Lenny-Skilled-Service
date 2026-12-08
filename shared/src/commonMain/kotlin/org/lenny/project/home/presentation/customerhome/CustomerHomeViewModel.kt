package org.lenny.project.home.presentation.customerhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.home.CustomerJob
import org.lenny.project.home.JobStatus
import org.lenny.project.home.Provider
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.jobs.domain.model.CustomerBooking
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.providers.domain.repository.ProviderNotFoundException
import org.lenny.project.providers.domain.repository.ProvidersRepository

class CustomerHomeViewModel(
    private val repository: CustomerHomeRepository,
    store: MainSessionStore? = null,
    private val jobsRepository: JobsRepository? = null,
    private val providersRepository: ProvidersRepository? = null
) : ViewModel() {
    private val _state = MutableStateFlow(CustomerHomeUiState())
    val uiState: StateFlow<CustomerHomeUiState> = _state.asStateFlow()
    private var profileJob: Job? = null
    private var categoriesJob: Job? = null
    private var bookedJobsJob: Job? = null
    private var refreshJob: Job? = null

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
        loadBookedJobs()
    }

    fun onEvent(event: CustomerHomeUiEvent) {
        if (_state.value.navigation == CustomerHomeNavigation.Logout) return
        when (event) {
            CustomerHomeUiEvent.LogoutClicked -> navigate(CustomerHomeNavigation.Logout)
            CustomerHomeUiEvent.Refresh -> refreshAll()
            CustomerHomeUiEvent.RefreshBookedJobs,
            CustomerHomeUiEvent.RetryBookedJobs -> loadBookedJobs()
            CustomerHomeUiEvent.RetryProfile -> loadProfile()
            CustomerHomeUiEvent.RetryCategories -> loadCategories()
            CustomerHomeUiEvent.PostJobClicked -> navigate(CustomerHomeNavigation.PostJob)
            CustomerHomeUiEvent.FindProviderClicked -> navigate(CustomerHomeNavigation.FindProvider)
            CustomerHomeUiEvent.SeeAllJobsClicked -> navigate(CustomerHomeNavigation.OpenAllJobs)
            CustomerHomeUiEvent.ToggleCategoriesExpanded -> {
                _state.update { it.copy(isCategoriesExpanded = !it.isCategoriesExpanded) }
            }
            is CustomerHomeUiEvent.JobClicked -> {
                if (!event.job.id.isNullOrBlank()) {
                    navigate(CustomerHomeNavigation.OpenJob(event.job))
                }
            }
            is CustomerHomeUiEvent.CategoryClicked -> {
                if (event.category in _state.value.categories) {
                    navigate(CustomerHomeNavigation.OpenCategory(event.category.name, event.category.id))
                }
            }
        }
    }

    fun takeNavigation(): CustomerHomeNavigation? =
        _state.getAndUpdate { it.copy(navigation = null) }.navigation

    private fun navigate(destination: CustomerHomeNavigation) {
        _state.update { it.copy(navigation = destination) }
    }

    private fun refreshAll() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            try {
                loadProfile()
                loadCategories()
                loadBookedJobs()
                profileJob?.join()
                categoriesJob?.join()
                bookedJobsJob?.join()
            } finally {
                _state.update { it.copy(isRefreshing = false) }
            }
        }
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

    private fun loadBookedJobs() {
        val jobsRepo = jobsRepository ?: return
        if (bookedJobsJob?.isActive == true) return
        bookedJobsJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingBookedJobs = true, bookedJobsLoadFailed = false) }
            try {
                val activeBookings = jobsRepo.getCustomerBookings()
                    .filter { it.isActiveForCustomerHome }
                val (providers, missingProviderIds) = resolveProviders(activeBookings)
                val cards = activeBookings
                    .filterNot { it.providerId in missingProviderIds }
                    .map { booking -> booking.toCustomerJob(providers[booking.providerId]) }
                _state.update { it.copy(bookedJobs = cards) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(bookedJobsLoadFailed = true) }
            } finally {
                _state.update { it.copy(isLoadingBookedJobs = false) }
            }
        }
    }

    private suspend fun resolveProviders(bookings: List<CustomerBooking>): Pair<Map<String, Provider>, Set<String>> {
        val repo = providersRepository ?: return emptyMap<String, Provider>() to emptySet()
        val ids = bookings.mapNotNull { it.providerId.takeIf(String::isNotBlank) }.distinct()
        if (ids.isEmpty()) return emptyMap<String, Provider>() to emptySet()
        return coroutineScope {
            val results = ids.map { id ->
                id to async {
                    try {
                        repo.getProvider(id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }
            }.map { (id, deferred) -> id to deferred.await() }

            val resolved = mutableMapOf<String, Provider>()
            val missing = mutableSetOf<String>()
            for ((id, result) in results) {
                val provider = result.getOrNull()
                if (provider != null) {
                    resolved[id] = provider
                } else if (result.exceptionOrNull() is ProviderNotFoundException) {
                    missing += id
                }
            }
            resolved to missing
        }
    }

    private fun CustomerBooking.toCustomerJob(provider: Provider?): CustomerJob = CustomerJob(
        id = id,
        title = title.ifBlank { description.lineSequence().firstOrNull()?.trim().orEmpty() },
        provider = provider?.name?.takeIf { provider.hasPublicName && it.isNotBlank() }.orEmpty(),
        trade = provider?.trade?.takeIf { it.isNotBlank() } ?: category,
        status = statusOptionLabel,
        schedule = scheduleSummary,
        inProgress = jobStatus == JobStatus.IN_PROGRESS
    )
}
