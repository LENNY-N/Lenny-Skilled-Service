package org.lenny.project.jobs.presentation

import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsTab

data class JobsUiState(
    val selectedTab: JobsTab = JobsTab.INVITED,
    val jobs: List<JobRequest> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false
) {
    val visibleJobs: List<JobRequest> get() = jobs.filter { it.kind == selectedTab }
}

sealed interface JobsUiEvent {
    data class TabSelected(val tab: JobsTab) : JobsUiEvent
    data class JobClicked(val jobId: String) : JobsUiEvent
    data object Retry : JobsUiEvent
}

sealed interface JobsEffect {
    data class OpenJob(val jobId: String) : JobsEffect
}
