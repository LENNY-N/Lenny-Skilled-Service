package org.lenny.project.providers.presentation

import org.lenny.project.home.FilterState
import org.lenny.project.home.Provider

data class MatchingProvidersUiState(
    val isLoading: Boolean = false,
    val providers: List<Provider> = emptyList(),
    val filteredProviders: List<Provider> = emptyList(),
    val filterState: FilterState = FilterState(),
    val sortBy: String = "Recommended",
    val loadFailed: Boolean = false
)

sealed interface MatchingProvidersUiEvent {
    data class Load(
        val categoryId: String?,
        val serviceArea: String?,
        val budgetMax: Double? = null
    ) : MatchingProvidersUiEvent
    data class FilterChanged(val filter: FilterState) : MatchingProvidersUiEvent
    data class SortChanged(val sortBy: String) : MatchingProvidersUiEvent
    data object Retry : MatchingProvidersUiEvent
}
