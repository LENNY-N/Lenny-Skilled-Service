package org.lenny.project.setup.presentation.customerprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.preferences.CustomerSetupDefaults
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.validation.isValidEmail
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.model.CustomerProfileUpdate
import kotlin.coroutines.cancellation.CancellationException

data class CustomerProfileSetupUiState(
    val fullName: String = "",
    val email: String = "",
    val phone: String? = null,

    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val requiredContactVerified: Boolean = false,

    val serviceArea: ServiceArea? = null,
    val preferredLanguage: String? = null,

    val photo: PlatformFile? = null,
    val profilePhotoUrl: String? = null,

    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null,
    val emailEditable: Boolean = false,
    val phoneEditable: Boolean = true
) {


    val district: String
        get() = serviceArea?.name.orEmpty()

    val isInteractionLocked: Boolean
        get() = isLoading || isSubmitting || isCompleted

    val canContinue: Boolean
        get() = !isInteractionLocked &&
                fullName.isNotBlank() &&
                serviceArea != null &&
                !preferredLanguage.isNullOrBlank() &&
                isValidEmail(email)
}

sealed interface CustomerProfileSetupUiEvent {
    data class NameChanged(val value: String) :
        CustomerProfileSetupUiEvent

    data class EmailChanged(val value: String) :
        CustomerProfileSetupUiEvent

    data class PhoneChanged(val value: String) :
        CustomerProfileSetupUiEvent

    data class DistrictChanged(
        val value: ServiceArea
    ) : CustomerProfileSetupUiEvent

    data class LanguageChanged(
        val code: String
    ) : CustomerProfileSetupUiEvent

    data object RetryClicked : CustomerProfileSetupUiEvent

    data class PhotoChanged(val file: PlatformFile?) :
        CustomerProfileSetupUiEvent

    data class ErrorOccurred(val message: String) :
        CustomerProfileSetupUiEvent

    data object ContinueClicked :
        CustomerProfileSetupUiEvent
}

class CustomerProfileSetupViewModel(
    private val setupRepository: CustomerSetupRepository,
    private val sessionManager: SessionManager,
    private val preferences: CustomerSetupPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CustomerProfileSetupUiState()
    )

    val uiState = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val user = requireNotNull(
                    sessionManager.currentUser.value
                )

                val profile = setupRepository.getProfile()
                val onboarding = setupRepository.getOnboarding()

                check(profile.accountId == user.id)

                val defaults = try {
                    preferences.getDefaults(user.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    CustomerSetupDefaults()
                }

                _uiState.update {
                    it.copy(
                        fullName = profile.fullName
                            ?: user.fullName.orEmpty(),

                        email = profile.email?.takeIf { it.isNotBlank() }
                            ?: user.email.orEmpty(),

                        emailEditable = profile.email.isNullOrBlank() &&
                                user.email.isNullOrBlank(),

                        phone = profile.phone
                            ?: user.phone,

                        emailVerified = profile.emailVerified,
                        phoneVerified = profile.phoneVerified,

                        requiredContactVerified =
                            onboarding.requiredContactVerified,

                        serviceArea = profile.serviceArea
                            ?: defaults.serviceArea,

                        preferredLanguage = profile.preferredLanguage
                            ?: defaults.preferredLanguage,

                        profilePhotoUrl = profile.profilePhotoUrl
                            ?: user.profilePhotoUrl,

                        isCompleted = onboarding.setupComplete,
                        errorMessage = null,
                        phoneEditable = !user.email.isNullOrBlank() ||
                                user.phone.isNullOrBlank(),
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Unable to load your profile."
                    )
                }
            } finally {
                _uiState.update {
                    it.copy(isLoading = false)
                }
            }
        }
    }

    fun onEvent(event: CustomerProfileSetupUiEvent) {

        when (event) {

            CustomerProfileSetupUiEvent.ContinueClicked -> {
                submitProfile()
            }

            CustomerProfileSetupUiEvent.RetryClicked -> {
                if (!_uiState.value.isInteractionLocked) {
                    loadProfile()
                }
            }

            else -> updateForm(event)
        }
    }

    private fun updateForm(
        event: CustomerProfileSetupUiEvent
    ) {
        _uiState.update { state ->

            if (state.isInteractionLocked) {
                return@update state
            }

            val updated = when (event) {

                is CustomerProfileSetupUiEvent.NameChanged ->
                    state.copy(fullName = event.value)

                is CustomerProfileSetupUiEvent.EmailChanged ->
                    if (state.emailEditable) {
                        state.copy(email = event.value)
                    } else {
                        state
                    }

                is CustomerProfileSetupUiEvent.PhoneChanged ->
                    if (state.phoneEditable) {
                        state.copy(
                            phone = event.value,
                            phoneVerified = if (state.phone == event.value) {
                                state.phoneVerified
                            } else {
                                false
                            }
                        )
                    } else {
                        state
                    }

                is CustomerProfileSetupUiEvent.DistrictChanged ->
                    state.copy(serviceArea = event.value)

                is CustomerProfileSetupUiEvent.LanguageChanged ->
                    state.copy(preferredLanguage = event.code)

                is CustomerProfileSetupUiEvent.PhotoChanged ->
                    state.copy(photo = event.file)

                is CustomerProfileSetupUiEvent.ErrorOccurred ->
                    return@update state.copy(
                        errorMessage = event.message
                    )

                else -> state
            }

            updated.copy(errorMessage = null)
        }
    }

    private fun submitProfile() {

        val form = _uiState.getAndUpdate { state ->
            when {
                state.isInteractionLocked -> state

                !state.canContinue -> state.copy(
                    errorMessage =
                        "Please complete the required fields."
                )

                state.photo != null -> state.copy(
                    errorMessage =
                        "Photo upload is unavailable. " +
                                "Remove the selected photo to continue."
                )

                else -> state.copy(
                    isSubmitting = true,
                    errorMessage = null,

                )
            }
        }

        if (!form.canContinue || form.photo != null) return

        viewModelScope.launch {

            try {
                val user = requireNotNull(
                    sessionManager.currentUser.value
                )

                setupRepository.saveProfile(
                    CustomerProfileUpdate(
                        fullName = form.fullName.trim(),

                        email = form.email.trim(),

                        phone = form.phone?.trim()
                            ?.takeIf { it.isNotBlank() },

                        preferredLanguage =
                            requireNotNull(form.preferredLanguage),

                        serviceAreaId =
                            requireNotNull(form.serviceArea).id
                    )
                )

                val profile = setupRepository.saveProfile(
                    CustomerProfileUpdate(
                        fullName = form.fullName.trim(),
                        email = form.email.trim(),
                        phone = form.phone?.trim()
                            ?.takeIf { it.isNotBlank() },
                        preferredLanguage =
                            requireNotNull(form.preferredLanguage),
                        serviceAreaId =
                            requireNotNull(form.serviceArea).id
                    )
                )

                val onboarding = setupRepository.getOnboarding()

                check(profile.accountId == user.id)

                try {
                    preferences.saveDefaults(
                        accountId = user.id,
                        defaults = CustomerSetupDefaults(
                            preferredLanguage =
                                profile.preferredLanguage,

                            serviceArea = profile.serviceArea
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // A preferences failure must not
                    // invalidate a successful profile update.
                }

                _uiState.update {
                    it.copy(
                        fullName = profile.fullName.orEmpty(),
                        email = profile.email.orEmpty(),
                        phone = profile.phone,

                        emailVerified = profile.emailVerified,
                        phoneVerified = profile.phoneVerified,

                        serviceArea = profile.serviceArea,
                        preferredLanguage = profile.preferredLanguage,
                        profilePhotoUrl = profile.profilePhotoUrl,
                        emailEditable = profile.email.isNullOrBlank(),
                        requiredContactVerified =
                            onboarding.requiredContactVerified,

                        isCompleted = onboarding.setupComplete,

                        errorMessage = when {
                            onboarding.setupComplete -> null

                            !onboarding.requiredContactVerified ->
                                "Please verify your contact information."

                            else ->
                                "Additional setup is required."
                        }
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Unable to save your profile."
                    )
                }
            } finally {
                _uiState.update {
                    it.copy(isSubmitting = false)
                }
            }
        }
    }
}