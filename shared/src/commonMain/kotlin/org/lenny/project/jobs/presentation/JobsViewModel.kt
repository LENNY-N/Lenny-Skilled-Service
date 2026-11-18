package org.lenny.project.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.repository.JobsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class JobsViewModel(
    repository: JobsRepository,
    role: JobsRole,
    accountId: String
) : ViewModel() {
    private val selectedTab = MutableStateFlow(JobsTab.INVITED)
    private val retries = MutableStateFlow(0)
    private val effectChannel = Channel<JobsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private val requests = retries.flatMapLatest {
        flow {
            emit(JobsUiState())
            emitAll(repository.observeJobs(role, accountId).map { jobs ->
                JobsUiState(jobs = jobs, isLoading = false)
            })
        }.catch { error ->
            if (error is CancellationException) throw error
            emit(JobsUiState(isLoading = false, loadFailed = true))
        }
    }

    val uiState: StateFlow<JobsUiState> = combine(requests, selectedTab) { state, tab ->
        state.copy(selectedTab = tab)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JobsUiState())

    fun onEvent(event: JobsUiEvent) {
        when (event) {
            is JobsUiEvent.TabSelected -> selectedTab.value = event.tab
            is JobsUiEvent.JobClicked -> if (uiState.value.visibleJobs.any { it.id == event.jobId }) {
                effectChannel.trySend(JobsEffect.OpenJob(event.jobId))
            }
            JobsUiEvent.Retry -> retries.update { it + 1 }
        }
    }
}
