package org.lenny.project.home.presentation.providerhome

import org.lenny.project.home.ActiveJob
import org.lenny.project.home.domain.model.ProviderHomeHeader
import org.lenny.project.jobs.domain.model.JobRequest

data class ProviderHomeUiState(
    val header: ProviderHomeHeader = ProviderHomeHeader(),
    val isLoadingProfile: Boolean = true,
    val isRefreshing: Boolean = false,
    val profileLoadFailed: Boolean = false,
    val selectedTab: Int = 0,
    val searchQuery: String = "",
    val navigation: ProviderHomeNavigation? = null
)

sealed interface ProviderHomeUiEvent {
    data object Refresh : ProviderHomeUiEvent
    data object RetryProfile : ProviderHomeUiEvent
    data class TabSelected(val index: Int) : ProviderHomeUiEvent
    data class SearchQueryChanged(val query: String) : ProviderHomeUiEvent
    data object ClearSearchClicked : ProviderHomeUiEvent
    data class JobClicked(val job: ActiveJob) : ProviderHomeUiEvent
    data object ChangeDistrictClicked : ProviderHomeUiEvent
    data object LogoutClicked : ProviderHomeUiEvent
}

sealed interface ProviderHomeNavigation {
    data class OpenJob(val job: ActiveJob) : ProviderHomeNavigation
    data object ChangeDistrict : ProviderHomeNavigation
    data object Logout : ProviderHomeNavigation
}

/** Filters provider job requests by a case-insensitive substring match across displayed fields. */
fun filterProviderJobRequests(requests: List<JobRequest>, query: String): List<JobRequest> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return requests
    return requests.filter { request ->
        request.title.contains(trimmed, ignoreCase = true) ||
            request.description.contains(trimmed, ignoreCase = true) ||
            request.category.contains(trimmed, ignoreCase = true) ||
            request.location.contains(trimmed, ignoreCase = true) ||
            request.customerName.contains(trimmed, ignoreCase = true) ||
            request.services.any { it.contains(trimmed, ignoreCase = true) }
    }
}
