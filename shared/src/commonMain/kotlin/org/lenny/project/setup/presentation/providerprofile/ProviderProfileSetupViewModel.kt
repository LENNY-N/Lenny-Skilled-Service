package org.lenny.project.setup.presentation.providerprofile

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProviderProfileSetupUiState(
    val fullName: String = "",
    val district: String = "Bole / Megenagna",
    val language: String = "English",
    val category: String = "Plumbing",
    val skills: List<String> = listOf("Pipe Installation", "Leak Detection"),
    val experience: String = "3–5 yrs",
    val coverage: Set<String> = setOf("Bole", "Kirkos", "Yeka"),
    val price: String = "450",
    val bio: String = ""
)

sealed interface ProviderProfileSetupUiEvent {
    data class NameChanged(val value: String) : ProviderProfileSetupUiEvent
    data class DistrictChanged(val value: String) : ProviderProfileSetupUiEvent
    data class LanguageChanged(val value: String) : ProviderProfileSetupUiEvent
    data class SkillsChanged(val value: List<String>) : ProviderProfileSetupUiEvent
    data class ExperienceChanged(val value: String) : ProviderProfileSetupUiEvent
    data class CoverageChanged(val value: Set<String>) : ProviderProfileSetupUiEvent
    data class PriceChanged(val value: String) : ProviderProfileSetupUiEvent
    data class BioChanged(val value: String) : ProviderProfileSetupUiEvent
}

class ProviderProfileSetupViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ProviderProfileSetupUiState())
    val uiState = _uiState.asStateFlow()

    fun onEvent(event: ProviderProfileSetupUiEvent) {
        _uiState.update { state ->
            when (event) {
                is ProviderProfileSetupUiEvent.NameChanged -> state.copy(fullName = event.value)
                is ProviderProfileSetupUiEvent.DistrictChanged -> state.copy(district = event.value)
                is ProviderProfileSetupUiEvent.LanguageChanged -> state.copy(language = event.value)
                is ProviderProfileSetupUiEvent.SkillsChanged -> state.copy(skills = event.value.toList())
                is ProviderProfileSetupUiEvent.ExperienceChanged -> state.copy(experience = event.value)
                is ProviderProfileSetupUiEvent.CoverageChanged -> state.copy(coverage = event.value.toSet())
                is ProviderProfileSetupUiEvent.PriceChanged -> state.copy(price = event.value)
                is ProviderProfileSetupUiEvent.BioChanged -> state.copy(bio = event.value)
            }
        }
    }
}
