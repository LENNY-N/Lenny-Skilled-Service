package org.lenny.project.jobs

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.jobs.data.repository.SessionJobsRepository
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class JobsViewModelTest {
    @Test fun tabSelectionFiltersRequestsAndSurvivesLiveUpdates() = runTest {
        val repository = SessionJobsRepository()
        val invitation = repository.add(request(JobsTab.INVITED, provider = "provider"))
        withModel(repository) { model ->
            assertFalse(model.uiState.value.isLoading)
            assertEquals(listOf(invitation), model.uiState.value.visibleJobs.map { it.id })
            model.onEvent(JobsUiEvent.TabSelected(JobsTab.POSTED))
            runCurrent()
            assertTrue(model.uiState.value.visibleJobs.isEmpty())
            val posted = repository.add(request(JobsTab.POSTED))
            runCurrent()
            assertEquals(JobsTab.POSTED, model.uiState.value.selectedTab)
            assertEquals(listOf(posted), model.uiState.value.visibleJobs.map { it.id })
            assertEquals(2, model.uiState.value.jobs.size)
        }
    }

    @Test fun retriesAfterFailureAndKeepsTheSelectedTab() = runTest {
        val repository = FailingJobsRepository()
        withModel(repository) { model ->
            assertTrue(model.uiState.value.loadFailed)
            assertFalse(model.uiState.value.isLoading)
            model.onEvent(JobsUiEvent.TabSelected(JobsTab.POSTED))
            repository.fail = false
            model.onEvent(JobsUiEvent.Retry)
            runCurrent()
            assertFalse(model.uiState.value.loadFailed)
            assertEquals(JobsTab.POSTED, model.uiState.value.selectedTab)
            assertEquals("posted", model.uiState.value.visibleJobs.single().id)
            assertEquals(2, repository.attempts)
        }
    }

    @Test fun navigationOnlyOpensRequestsVisibleToTheCurrentRoleAndTab() = runTest {
        val repository = SessionJobsRepository()
        val invitation = repository.add(request(JobsTab.INVITED, provider = "provider"))
        val posted = repository.add(request(JobsTab.POSTED))
        withModel(repository) { model ->
            val effects = mutableListOf<JobsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.effects.collect { effects += it } }
            model.onEvent(JobsUiEvent.JobClicked("unknown"))
            model.onEvent(JobsUiEvent.JobClicked(posted))
            model.onEvent(JobsUiEvent.JobClicked(invitation))
            runCurrent()
            assertEquals(listOf<JobsEffect>(JobsEffect.OpenJob(invitation)), effects)
            model.onEvent(JobsUiEvent.TabSelected(JobsTab.POSTED))
            runCurrent()
            assertEquals(1, effects.size)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun TestScope.withModel(repository: JobsRepository, block: suspend (JobsViewModel) -> Unit) {
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    val model = JobsViewModel(repository, JobsRole.CUSTOMER, "customer")
    val collection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
    try {
        runCurrent()
        block(model)
    } finally {
        collection.cancel()
        model.viewModelScope.cancel()
        runCurrent()
        Dispatchers.resetMain()
    }
}

private class FailingJobsRepository : JobsRepository {
    var fail = true
    var attempts = 0
    override fun observeJobs(role: JobsRole, accountId: String): Flow<List<JobRequest>> = flow {
        attempts++
        check(!fail)
        emit(listOf(request(JobsTab.POSTED).copy(id = "posted")))
    }
    override fun add(request: JobRequest): String = error("Not used")
}
