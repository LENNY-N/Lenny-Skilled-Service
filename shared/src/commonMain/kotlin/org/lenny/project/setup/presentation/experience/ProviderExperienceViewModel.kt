package org.lenny.project.setup.presentation.experience

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProviderExperienceUiState(
    val qualifications: List<Qualification> = emptyList(),
    val work: List<PreviousWork> = emptyList(),
    val qualificationTitle: String = "",
    val qualificationIssuer: String = "",
    val workTitle: String = "",
    val workDescription: String = "",
    val showQualificationForm: Boolean = false,
    val showWorkForm: Boolean = false
)

sealed interface ProviderExperienceUiEvent {
    data class ShowQualificationForm(val visible: Boolean) : ProviderExperienceUiEvent
    data class ShowWorkForm(val visible: Boolean) : ProviderExperienceUiEvent
    data class QualificationTitleChanged(val value: String) : ProviderExperienceUiEvent
    data class QualificationIssuerChanged(val value: String) : ProviderExperienceUiEvent
    data class WorkTitleChanged(val value: String) : ProviderExperienceUiEvent
    data class WorkDescriptionChanged(val value: String) : ProviderExperienceUiEvent
    data class RemoveQualification(val index: Int) : ProviderExperienceUiEvent
    data class RemoveWork(val index: Int) : ProviderExperienceUiEvent
    data object AddQualification : ProviderExperienceUiEvent
    data object AddWork : ProviderExperienceUiEvent
}

class ProviderExperienceViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ProviderExperienceUiState())
    val uiState = _uiState.asStateFlow()

    fun onEvent(event: ProviderExperienceUiEvent) {
        _uiState.update { state ->
            when (event) {
                is ProviderExperienceUiEvent.ShowQualificationForm ->
                    state.copy(showQualificationForm = event.visible)
                is ProviderExperienceUiEvent.ShowWorkForm ->
                    state.copy(showWorkForm = event.visible)
                is ProviderExperienceUiEvent.QualificationTitleChanged ->
                    state.copy(qualificationTitle = event.value)
                is ProviderExperienceUiEvent.QualificationIssuerChanged ->
                    state.copy(qualificationIssuer = event.value)
                is ProviderExperienceUiEvent.WorkTitleChanged ->
                    state.copy(workTitle = event.value)
                is ProviderExperienceUiEvent.WorkDescriptionChanged ->
                    state.copy(workDescription = event.value)
                is ProviderExperienceUiEvent.RemoveQualification ->
                    state.copy(qualifications = state.qualifications.filterIndexed { index, _ -> index != event.index })
                is ProviderExperienceUiEvent.RemoveWork ->
                    state.copy(work = state.work.filterIndexed { index, _ -> index != event.index })
                ProviderExperienceUiEvent.AddQualification ->
                    if (state.qualificationTitle.isBlank()) state else state.copy(
                        qualifications = state.qualifications +
                            Qualification(state.qualificationTitle, state.qualificationIssuer),
                        qualificationTitle = "",
                        qualificationIssuer = "",
                        showQualificationForm = false
                    )
                ProviderExperienceUiEvent.AddWork ->
                    if (state.workTitle.isBlank()) state else state.copy(
                        work = state.work + PreviousWork(state.workTitle, state.workDescription),
                        workTitle = "",
                        workDescription = "",
                        showWorkForm = false
                    )
            }
        }
    }
}
