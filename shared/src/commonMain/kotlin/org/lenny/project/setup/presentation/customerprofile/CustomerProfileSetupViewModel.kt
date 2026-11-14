package org.lenny.project.setup.presentation.customerprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.domain.validation.isValidEmail
import kotlin.collections.copy
import kotlin.coroutines.cancellation.CancellationException

data class CustomerProfileSetupUiState(
    val fullName: String = "",
    val phone: String? = null,
    val district: String = "Bole / Megenagna",
    val language: String = "English",
    val photo: PlatformFile? = null,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null,

    val email: String = "",
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,


    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
) {
    val canContinue: Boolean
        get() = !isLoading && !isSubmitting && fullName.isNotBlank() &&
                district.isNotBlank() &&
                language.isNotBlank()
}

sealed interface CustomerProfileSetupUiEvent {
    data class NameChanged(val value: String) :
        CustomerProfileSetupUiEvent

    data class EmailChanged(val value: String) :
        CustomerProfileSetupUiEvent
    data class PhoneChanged(val value: String) :
        CustomerProfileSetupUiEvent
    data class DistrictChanged(val value: String) :
        CustomerProfileSetupUiEvent

    data class LanguageChanged(val value: String) :
        CustomerProfileSetupUiEvent

    data class PhotoChanged(val file: PlatformFile?) :
        CustomerProfileSetupUiEvent

    data class ErrorOccurred(val message: String) :
        CustomerProfileSetupUiEvent

    data object ContinueClicked :
        CustomerProfileSetupUiEvent
}

class CustomerProfileSetupViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        CustomerProfileSetupUiState()
    )

    val uiState = _uiState.asStateFlow()

    fun onEvent(event: CustomerProfileSetupUiEvent) {
        _uiState.update { state ->
            when (event) {
                is CustomerProfileSetupUiEvent.NameChanged ->
                    state.copy(
                        fullName = event.value,
                        isCompleted = false,
                        errorMessage = null
                    )
                is CustomerProfileSetupUiEvent.EmailChanged ->
                    state.copy(
                        email = event.value,
                        isCompleted = false,
                        errorMessage = null
                    )
                is CustomerProfileSetupUiEvent.PhoneChanged ->
                    state.copy(
                        phone = event.value,
                        isCompleted = false,
                        errorMessage = null
                    )

                is CustomerProfileSetupUiEvent.DistrictChanged ->
                    state.copy(
                        district = event.value,
                        isCompleted = false,
                        errorMessage = null
                    )

                is CustomerProfileSetupUiEvent.LanguageChanged ->
                    state.copy(
                        language = event.value,
                        isCompleted = false,
                        errorMessage = null
                    )

                is CustomerProfileSetupUiEvent.PhotoChanged ->
                    state.copy(
                        photo = event.file,
                        isCompleted = false,
                        errorMessage = null
                    )

                is CustomerProfileSetupUiEvent.ErrorOccurred ->
                    state.copy(errorMessage = event.message)

                CustomerProfileSetupUiEvent.ContinueClicked ->
                    if (state.canContinue) {
                        state.copy(
                            fullName = state.fullName.trim(),
                            isCompleted = true,
                            errorMessage = null
                        )
                    } else {
                        state.copy(
                            errorMessage = "Please complete the required fields."
                        )
                    }
            }
        }
    }
    fun submitProfile() {
        val current = _uiState.value

        if (!current.canContinue) {
            _uiState.update {
                it.copy(
                    errorMessage = "Please complete the required fields."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isSubmitting = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                onboardingRepository.saveProfile(
                    UpdateCustomerProfileRequest(
                        preferredLanguage = current.language,
                        serviceArea = current.district
                    )
                )

                val onboarding =
                    onboardingRepository.getOnboarding()

                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        isCompleted = onboarding.setupComplete
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage =
                            e.message ?: "Unable to save profile."
                    )
                }
            }
        }}

    fun onNavigationHandled() {
        _uiState.update {
            it.copy(isCompleted = false)
        }
    }
}
