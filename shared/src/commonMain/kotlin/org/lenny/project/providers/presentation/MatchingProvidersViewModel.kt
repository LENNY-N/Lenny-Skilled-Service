package org.lenny.project.providers.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.home.FilterState
import org.lenny.project.home.Provider
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.providers.matchesFilters
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive

class MatchingProvidersViewModel(
    private val repository: ProvidersRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MatchingProvidersUiState(isLoading = true))
    val uiState: StateFlow<MatchingProvidersUiState> = _uiState.asStateFlow()

    private var search: Job? = null
    private var lastCategoryId: String? = null
    private var lastServiceArea: String? = null
    private var lastBudgetMax: Double? = null

    fun onEvent(event: MatchingProvidersUiEvent) {
        when (event) {
            is MatchingProvidersUiEvent.Load -> {
                // If we already loaded providers for these search criteria, retain in-memory without resetting
                if (_uiState.value.providers.isNotEmpty() &&
                    lastCategoryId == event.categoryId &&
                    lastServiceArea == event.serviceArea &&
                    lastBudgetMax == event.budgetMax
                ) {
                    return
                }
                lastCategoryId = event.categoryId
                lastServiceArea = event.serviceArea
                lastBudgetMax = event.budgetMax
                fetchProviders(event.categoryId, event.serviceArea, event.budgetMax)
            }
            is MatchingProvidersUiEvent.FilterChanged -> {
                _uiState.update { current ->
                    val filtered = applyFilterAndSort(current.providers, event.filter, current.sortBy)
                    current.copy(filterState = event.filter, filteredProviders = filtered)
                }
            }
            is MatchingProvidersUiEvent.SortChanged -> {
                _uiState.update { current ->
                    val filtered = applyFilterAndSort(current.providers, current.filterState, event.sortBy)
                    current.copy(sortBy = event.sortBy, filteredProviders = filtered)
                }
            }
            MatchingProvidersUiEvent.Retry -> {
                fetchProviders(lastCategoryId, lastServiceArea, lastBudgetMax)
            }
        }
    }

    private fun fetchProviders(categoryId: String?, serviceArea: String?, budgetMax: Double?) {
        search?.cancel()
        search = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadFailed = false) }
            val result = repository.searchProviders(
                categoryId = categoryId,
                serviceArea = serviceArea,
                budgetMax = budgetMax,
                sort = RECOMMENDED_SORT
            )
            ensureActive()
            result.onSuccess { providers ->
                _uiState.update { current ->
                    val filtered = applyFilterAndSort(providers, current.filterState, current.sortBy)
                    current.copy(
                        isLoading = false,
                        providers = providers,
                        filteredProviders = filtered,
                        loadFailed = false
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(isLoading = false, providers = emptyList(), filteredProviders = emptyList(), loadFailed = true)
                }
            }
        }
    }

    private fun applyFilterAndSort(
        providers: List<Provider>,
        filterState: FilterState,
        sortBy: String
    ): List<Provider> {
        val filtered = providers.filter { it.matchesFilters(filterState) }
        return when (sortBy) {
            "Recommended" -> filtered
            "Rating: High to Low" -> filtered.sortedByDescending { it.rating }
            "Rating: Low to High" -> filtered.sortedBy { it.rating }
            "Nearest First" -> filtered.sortedBy { it.distanceKm }
            "Price: Low to High" -> filtered.sortedBy { it.hourlyRate.takeIf { rate -> rate >= 0 } ?: Int.MAX_VALUE }
            else -> filtered
        }
    }

    private companion object {
        const val RECOMMENDED_SORT = "recommended"
    }
}
