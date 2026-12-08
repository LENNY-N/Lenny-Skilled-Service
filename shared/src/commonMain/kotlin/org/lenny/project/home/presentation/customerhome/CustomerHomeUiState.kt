package org.lenny.project.home.presentation.customerhome

import org.lenny.project.home.CustomerJob
import org.lenny.project.home.domain.model.CustomerHomeHeader
import org.lenny.project.home.domain.model.HomeCategory

data class CustomerHomeUiState(
    val header: CustomerHomeHeader = CustomerHomeHeader(),
    val categories: List<HomeCategory> = emptyList(),
    val bookedJobs: List<CustomerJob> = emptyList(),
    val isLoadingProfile: Boolean = true,
    val isLoadingCategories: Boolean = true,
    val isLoadingBookedJobs: Boolean = false,
    val isRefreshing: Boolean = false,
    val profileLoadFailed: Boolean = false,
    val categoriesLoadFailed: Boolean = false,
    val bookedJobsLoadFailed: Boolean = false,
    val isCategoriesExpanded: Boolean = false,
    val navigation: CustomerHomeNavigation? = null,
    val hasCompletedInitialLoad: Boolean = false
) {
    val isInitialLoading: Boolean
        get() = !hasCompletedInitialLoad && (isLoadingProfile || isLoadingCategories)
}

sealed interface CustomerHomeUiEvent {
    data object LogoutClicked : CustomerHomeUiEvent
    data object Refresh : CustomerHomeUiEvent
    data object RefreshBookedJobs : CustomerHomeUiEvent
    data object RetryProfile : CustomerHomeUiEvent
    data object RetryCategories : CustomerHomeUiEvent
    data object RetryBookedJobs : CustomerHomeUiEvent
    data object PostJobClicked : CustomerHomeUiEvent
    data object FindProviderClicked : CustomerHomeUiEvent
    data object SeeAllJobsClicked : CustomerHomeUiEvent
    data object ToggleCategoriesExpanded : CustomerHomeUiEvent
    data class JobClicked(val job: CustomerJob) : CustomerHomeUiEvent
    data class CategoryClicked(val category: HomeCategory) : CustomerHomeUiEvent
}

sealed interface CustomerHomeNavigation {
    data object Logout : CustomerHomeNavigation
    data object PostJob : CustomerHomeNavigation
    data object FindProvider : CustomerHomeNavigation
    data object OpenAllJobs : CustomerHomeNavigation
    data class OpenJob(val job: CustomerJob) : CustomerHomeNavigation
    data class OpenCategory(val name: String, val categoryId: String) : CustomerHomeNavigation
}
