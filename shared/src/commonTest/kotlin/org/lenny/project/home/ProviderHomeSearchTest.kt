package org.lenny.project.home

import org.lenny.project.home.presentation.providerhome.ProviderHomeUiEvent
import org.lenny.project.home.presentation.providerhome.ProviderHomeViewModel
import org.lenny.project.home.presentation.providerhome.filterProviderJobRequests
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProviderHomeSearchTest {

    private val sampleJobs = listOf(
        JobRequest(
            id = "job_1",
            kind = JobsTab.POSTED,
            customerId = "cust_1",
            customerName = "Sara Tefera",
            title = "Kitchen Sink Leak Repair",
            category = "Plumbing",
            services = listOf("Leak Repair", "Pipe Fitting"),
            description = "Water dripping under the kitchen cabinet.",
            location = "Bole, Addis Ababa"
        ),
        JobRequest(
            id = "job_2",
            kind = JobsTab.POSTED,
            customerId = "cust_2",
            customerName = "Dawit Tadesse",
            title = "Circuit Breaker Inspection",
            category = "Electrical",
            services = listOf("Panel Check"),
            description = "Main breaker trips when oven runs.",
            location = "Kazanchis, Addis Ababa"
        )
    )

    @Test
    fun blankOrWhitespaceQueryReturnsAllJobs() {
        assertEquals(sampleJobs, filterProviderJobRequests(sampleJobs, ""))
        assertEquals(sampleJobs, filterProviderJobRequests(sampleJobs, "   "))
    }

    @Test
    fun filtersCaseInsensitivelyAcrossDisplayedJobFields() {
        assertEquals(listOf(sampleJobs[0]), filterProviderJobRequests(sampleJobs, "  SINK  "))
        assertEquals(listOf(sampleJobs[1]), filterProviderJobRequests(sampleJobs, "electrical"))
        assertEquals(listOf(sampleJobs[0]), filterProviderJobRequests(sampleJobs, "pipe fitting"))
        assertEquals(listOf(sampleJobs[1]), filterProviderJobRequests(sampleJobs, "oven"))
        assertEquals(listOf(sampleJobs[0]), filterProviderJobRequests(sampleJobs, "bole"))
        assertEquals(listOf(sampleJobs[1]), filterProviderJobRequests(sampleJobs, "dawit"))
    }

    @Test
    fun nonMatchingQueryReturnsEmptyList() {
        assertTrue(filterProviderJobRequests(sampleJobs, "carpentry").isEmpty())
    }

    @Test
    fun viewModelUpdatesAndClearsSearchQueryWhilePreservingAcrossTabs() {
        val viewModel = ProviderHomeViewModel()
        assertEquals("", viewModel.uiState.value.searchQuery)

        viewModel.onEvent(ProviderHomeUiEvent.SearchQueryChanged("plumbing"))
        assertEquals("plumbing", viewModel.uiState.value.searchQuery)

        viewModel.onEvent(ProviderHomeUiEvent.TabSelected(1))
        assertEquals(1, viewModel.uiState.value.selectedTab)
        assertEquals("plumbing", viewModel.uiState.value.searchQuery)

        viewModel.onEvent(ProviderHomeUiEvent.ClearSearchClicked)
        assertEquals("", viewModel.uiState.value.searchQuery)
    }
}
