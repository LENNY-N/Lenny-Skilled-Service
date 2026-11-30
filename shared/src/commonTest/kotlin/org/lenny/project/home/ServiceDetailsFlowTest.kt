package org.lenny.project.home

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.lenny.project.home.domain.model.CustomerHomeHeader
import org.lenny.project.home.domain.model.HomeCategory
import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.home.presentation.servicedetails.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceDetailsFlowTest {
    @Test fun preservesEditsAcrossStepsAndEmitsCompleteDraftOnlyAtLastStep() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val categories = listOf(HomeCategory("plumbing", "Plumbing"))
        val repository = object : CustomerHomeRepository {
            override suspend fun getSavedHeader() = CustomerHomeHeader()
            override suspend fun getProfileHeader() = CustomerHomeHeader()
            override suspend fun getCategories() = categories
            override fun observeCategories() = flowOf(categories)
        }
        val model = ServiceDetailsViewModel(repository)
        val effects = mutableListOf<ServiceDetailsNavigation>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            model.effects.collect { effects += it }
        }
        fun send(event: ServiceDetailsUiEvent) = model.onEvent(event)
        try {
            advanceUntilIdle()
            send(ServiceDetailsUiEvent.InitDraft(JobDraft(title = "Tap repair", categoryId = "plumbing"), false))
            send(ServiceDetailsUiEvent.ContinueClicked)
            assertEquals(ServiceDetailsStep.DESCRIPTION, model.uiState.value.step)
            send(ServiceDetailsUiEvent.DescriptionChanged("a".repeat(99)))
            send(ServiceDetailsUiEvent.ContinueClicked)
            assertEquals(ServiceDetailsStep.DESCRIPTION, model.uiState.value.step)
            send(ServiceDetailsUiEvent.DescriptionChanged("Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used."))
            val photo = JobPhoto(id = 1, label = "Tap photo")
            send(ServiceDetailsUiEvent.PhotoAdded(photo))
            send(ServiceDetailsUiEvent.ContinueClicked)
            send(ServiceDetailsUiEvent.AreaChanged("Yeka, Addis Ababa"))
            send(ServiceDetailsUiEvent.TimeWindowChanged("2:00 PM - 4:00 PM"))
            send(ServiceDetailsUiEvent.ContinueClicked)
            send(ServiceDetailsUiEvent.ContinueClicked)
            assertEquals(ServiceDetailsStep.ADDRESS, model.uiState.value.step)
            send(ServiceDetailsUiEvent.ExactLocationChanged("House 42, near the school"))
            send(ServiceDetailsUiEvent.FindProvidersClicked)
            assertTrue(effects.isEmpty())
            send(ServiceDetailsUiEvent.ContinueClicked)
            send(ServiceDetailsUiEvent.InstructionsChanged("Bring spare fittings"))
            repeat(3) { send(ServiceDetailsUiEvent.BackClicked) }
            assertEquals(ServiceDetailsStep.DESCRIPTION, model.uiState.value.step)
            // Re-entering the route must not overwrite edits with its initial draft.
            send(ServiceDetailsUiEvent.InitDraft(JobDraft(), false))
            assertEquals(listOf(photo), model.uiState.value.photos)
            assertEquals("Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", model.uiState.value.description)
            repeat(3) { send(ServiceDetailsUiEvent.ContinueClicked) }
            send(ServiceDetailsUiEvent.FindProvidersClicked)
            advanceUntilIdle()
            val draft = (effects.single() as ServiceDetailsNavigation.MatchingProviders).draft
            assertEquals("Yeka, Addis Ababa", draft.area)
            assertEquals("House 42, near the school", draft.exactLocation)
            assertEquals("Bring spare fittings", draft.instructions)
            assertEquals("2:00 PM - 4:00 PM", draft.timeWindow)
            assertEquals(listOf(photo), draft.photos)
            send(ServiceDetailsUiEvent.BackClicked)
            send(ServiceDetailsUiEvent.MapsLinkChanged("https://invalid.example.com"))
            assertFalse(model.uiState.value.canContinue)
        } finally {
            collector.cancel()
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}
