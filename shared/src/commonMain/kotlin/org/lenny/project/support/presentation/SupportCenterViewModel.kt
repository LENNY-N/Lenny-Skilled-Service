package org.lenny.project.support.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.support.domain.SupportFailure
import org.lenny.project.support.domain.SupportRepository
import org.lenny.project.support.domain.SupportRequestStatus
import org.lenny.project.support.domain.SupportRequestSummary
import org.lenny.project.support.domain.SupportResult

enum class SupportListFilter {
    ALL,
    ACTIVE,
    NEEDS_INFO,
    RESOLVED
}

data class SupportCenterUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val selectedFilter: SupportListFilter = SupportListFilter.ALL,
    val requests: List<SupportRequestSummary> = emptyList(),
    val failure: SupportFailure? = null
) {
    val filteredRequests: List<SupportRequestSummary>
        get() = when (selectedFilter) {
            SupportListFilter.ALL -> requests
            SupportListFilter.ACTIVE -> requests.filter {
                it.status == SupportRequestStatus.OPEN ||
                    it.status == SupportRequestStatus.IN_REVIEW ||
                    it.status == SupportRequestStatus.NEEDS_INFO
            }
            SupportListFilter.NEEDS_INFO -> requests.filter { it.status == SupportRequestStatus.NEEDS_INFO }
            SupportListFilter.RESOLVED -> requests.filter {
                it.status == SupportRequestStatus.RESOLVED || it.status == SupportRequestStatus.CLOSED
            }
        }
}

sealed interface SupportCenterUiEvent {
    data object OnRefresh : SupportCenterUiEvent
    data class OnFilterSelected(val filter: SupportListFilter) : SupportCenterUiEvent
}

class SupportCenterViewModel(
    private val repository: SupportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupportCenterUiState())
    val uiState: StateFlow<SupportCenterUiState> = _uiState.asStateFlow()

    init {
        load(isRefresh = false)
    }

    fun onEvent(event: SupportCenterUiEvent) {
        when (event) {
            SupportCenterUiEvent.OnRefresh -> load(isRefresh = true)
            is SupportCenterUiEvent.OnFilterSelected -> {
                _uiState.update { it.copy(selectedFilter = event.filter) }
            }
        }
    }

    fun refresh() {
        load(isRefresh = true)
    }

    private fun load(isRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, failure = null)
                else it.copy(isLoading = true, failure = null)
            }
            when (val result = repository.listRequests()) {
                is SupportResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        requests = result.value,
                        failure = null
                    )
                }
                is SupportResult.Failure -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        failure = result.reason
                    )
                }
            }
        }
    }
}
