package org.lenny.project.setup.presentation.customerprofile

import lenny.shared.generated.resources.setup_unable_to_save_your_profile
import lenny.shared.generated.resources.setup_unable_to_load_your_profile
import lenny.shared.generated.resources.setup_please_complete_the_required_fields
import lenny.shared.generated.resources.setup_photo_upload_is_unavailable_remove_the_selected_photo_to_continue
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.customer_setup_finish_failed
import lenny.shared.generated.resources.customer_verification_finish_failed
import lenny.shared.generated.resources.customer_verification_invalid
import lenny.shared.generated.resources.customer_verification_validation
import lenny.shared.generated.resources.customer_verification_unavailable
import lenny.shared.generated.resources.customer_verification_failed
import lenny.shared.generated.resources.customer_verification_timeout
import org.jetbrains.compose.resources.StringResource
import lenny.shared.generated.resources.customer_verification_read_failed
import org.lenny.project.setup.domain.model.CustomerVerificationSubmission
import org.lenny.project.setup.domain.model.CustomerVerificationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import io.ktor.client.plugins.HttpRequestTimeoutException
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.CustomerSetupDefaults
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.validation.isValidEmail
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.model.CustomerProfileCreate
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
    val districtOptions: List<ServiceArea> = emptyList(),
    val isLoadingDistricts: Boolean = false,
    val districtLoadFailed: Boolean = false,
    val preferredLanguage: String? = null,

    val photo: PlatformFile? = null,
    val profilePhotoUrl: String? = null,

    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val isProfileSaved: Boolean = false,
    val errorMessage: String? = null,
    val errorResource: StringResource? = null,
    val emailEditable: Boolean = false,
    val phoneEditable: Boolean = true,
    val nameProvidedByAuth: Boolean = false,
    val emailProvidedByAuth: Boolean = false,
    val phoneProvidedByAuth: Boolean = false,

    val selectedDocumentType: String = "",
    val selectedDocument: PlatformFile? = null,
    val isSubmittingVerification: Boolean = false,
    val verificationError: StringResource? = null,
    val selectedDocumentSizeBytes: Long? = null,
    val verificationSubmitted: Boolean = false,
) {


    val district: String
        get() = serviceArea?.name.orEmpty()

    val isInteractionLocked: Boolean
        get() = isLoading || isSubmitting || isProfileSaved

    val canContinue: Boolean
        get() = !isInteractionLocked &&
                fullName.isNotBlank() &&
                !isLoadingDistricts && !districtLoadFailed &&
                serviceArea != null && districtOptions.any { it.id == serviceArea.id } &&
                !preferredLanguage.isNullOrBlank() &&
                isValidEmail(email) &&
                (emailProvidedByAuth ||
                        phoneProvidedByAuth ||
                        !phone.isNullOrBlank())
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

    data object RetryDistrictsClicked : CustomerProfileSetupUiEvent
    data object RetryClicked : CustomerProfileSetupUiEvent

    data class PhotoChanged(val file: PlatformFile?) :
        CustomerProfileSetupUiEvent

    data class ErrorOccurred(val message: String) :
        CustomerProfileSetupUiEvent

    data object ContinueClicked :
        CustomerProfileSetupUiEvent
    data class DocumentTypeChanged(val value: String) :
        CustomerProfileSetupUiEvent

    data class DocumentChanged(val file: PlatformFile?) :
        CustomerProfileSetupUiEvent
}

class CustomerProfileSetupViewModel(
    private val setupRepository: CustomerSetupRepository,
    private val sessionManager: SessionManager,
    private val preferences: CustomerSetupPreferences,
    private val appPreferences: AppPreferences? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CustomerProfileSetupUiState()
    )

    val uiState = _uiState.asStateFlow()

    // Retain server confirmation if clearing local preferences needs a retry.
    private var verificationConfirmed = false
    private var createdProfile: org.lenny.project.setup.domain.model.CustomerProfile? = null

    init {
        loadProfile()
    }

    private fun loadProfile() {
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                errorResource = null
            )
        }

        viewModelScope.launch {
            try {
                val user = requireNotNull(
                    sessionManager.currentUser.value
                ) {
                    "No authenticated user"
                }

                val defaults = try {
                    preferences.getDefaults(user.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    CustomerSetupDefaults()
                }

                val hasEmail = !user.email.isNullOrBlank()
                val hasPhone = !user.phone.isNullOrBlank()

                _uiState.update {
                    it.copy(
                        fullName = user.fullName?.trim().orEmpty(),
                        email = user.email.orEmpty(),
                        phone = user.phone,

                        emailVerified = user.contactVerification.emailVerified,
                        phoneVerified = user.contactVerification.phoneVerified,

                        nameProvidedByAuth = !user.fullName.isNullOrBlank(),
                        emailProvidedByAuth = hasEmail,
                        phoneProvidedByAuth = hasPhone,

                        emailEditable = !hasEmail,
                        phoneEditable = !hasPhone,

                        serviceArea = defaults.serviceArea,
                        preferredLanguage = defaults.preferredLanguage,

                        profilePhotoUrl = user.profilePhotoUrl,

                        isProfileSaved = false,
                        errorMessage = null,
                        errorResource = null
                    )
                }

                val savedProfile = try {
                    setupRepository.getProfile().takeIf { it.accountId == user.id }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }

                if (savedProfile != null) {
                    _uiState.update {
                        it.copy(
                            fullName = savedProfile.fullName?.trim()?.takeIf(String::isNotBlank) ?: it.fullName,
                            email = if (hasEmail) user.email.orEmpty() else savedProfile.email.orEmpty(),
                            phone = if (hasPhone) user.phone else savedProfile.phone,
                            emailVerified = savedProfile.emailVerified,
                            phoneVerified = savedProfile.phoneVerified,
                            serviceArea = savedProfile.serviceArea ?: defaults.serviceArea,
                            preferredLanguage = savedProfile.preferredLanguage?.trim()?.lowercase()
                                ?.takeIf { code -> code in setOf("en", "am") }
                                ?: defaults.preferredLanguage,
                            profilePhotoUrl = savedProfile.profilePhotoUrl ?: user.profilePhotoUrl
                        )
                    }
                }
                loadDistricts()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()

                _uiState.update {
                    it.copy(
                        errorMessage = null,
                        errorResource = Res.string.setup_unable_to_load_your_profile
                    )
                }
            } finally {
                _uiState.update {
                    it.copy(isLoading = false)
                }
            }
        }
    }
    private fun loadDistricts() {
        if (_uiState.value.isLoadingDistricts) return
        _uiState.update { it.copy(isLoadingDistricts = true, districtLoadFailed = false) }
        viewModelScope.launch {
            try {
                val options = setupRepository.getDistricts()
                _uiState.update { state ->
                    state.copy(
                        districtOptions = options,
                        serviceArea = options.firstOrNull { it.id == state.serviceArea?.id }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(districtLoadFailed = true) }
            } finally {
                _uiState.update { it.copy(isLoadingDistricts = false) }
            }
        }
    }

    fun onEvent(event: CustomerProfileSetupUiEvent) {

        when (event) {
            CustomerProfileSetupUiEvent.RetryDistrictsClicked -> loadDistricts()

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
            when (event) {
                is CustomerProfileSetupUiEvent.DocumentTypeChanged ->
                    return@update if (state.isSubmittingVerification || verificationConfirmed || state.verificationSubmitted) {
                        state
                    } else {
                        state.copy(
                            selectedDocumentType = event.value,
                            verificationError = null
                        )
                    }

                is CustomerProfileSetupUiEvent.DocumentChanged ->
                    return@update if (state.isSubmittingVerification || verificationConfirmed || state.verificationSubmitted) {
                        state
                    } else {
                        state.copy(
                            selectedDocument = event.file,
                            selectedDocumentSizeBytes = null,
                            verificationError = null
                        )
                    }

                else -> Unit
            }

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
                    if (state.districtOptions.any { it.id == event.value.id }) {
                        state.copy(serviceArea = event.value)
                    } else state

                is CustomerProfileSetupUiEvent.LanguageChanged ->
                    state.copy(preferredLanguage = event.code)

                is CustomerProfileSetupUiEvent.PhotoChanged ->
                    state.copy(photo = event.file)

                is CustomerProfileSetupUiEvent.ErrorOccurred ->
                    return@update state.copy(
                        errorMessage = event.message,
                        errorResource = null
                    )
                  else -> state
            }

            updated.copy(errorMessage = null, errorResource = null)
        }
    }

    private fun submitProfile() {


        val form = _uiState.getAndUpdate { state ->
            when {
                state.isInteractionLocked -> state

                !state.canContinue -> state.copy(
                    errorMessage = null,
                    errorResource = Res.string.setup_please_complete_the_required_fields
                )

                else -> state.copy(
                    isSubmitting = true,
                    errorMessage = null,
                    errorResource = null,

                )
            }
        }

        if (form.isInteractionLocked || !form.canContinue) return

        viewModelScope.launch {

            try {
                val user = requireNotNull(
                    sessionManager.currentUser.value
                )


                val profile = createdProfile ?: setupRepository.createProfile(
                    CustomerProfileCreate(
                        fullName = form.fullName.trim(),
                        email = form.email.trim(),
                        phone = form.phone?.trim()
                            ?.takeIf { it.isNotBlank() }
                            ?.let { number ->
                                val digits = number
                                    .removePrefix("+251")
                                    .removePrefix("251")
                                    .removePrefix("0")

                                "+251$digits"
                            },
                        preferredLanguage =
                            requireNotNull(form.preferredLanguage),
                        serviceAreaId =
                            requireNotNull(form.serviceArea).id
                    )
                )

                val photo = form.photo
                if (photo != null) {
                    try {
                        val photoBytes = photo.readBytes()
                        val photoExt = photo.name.substringAfterLast('.', "").lowercase().ifBlank { "jpg" }
                        val photoMime = when (photoExt) {
                            "png" -> "image/png"
                            else -> "image/jpeg"
                        }
                        setupRepository.uploadProfilePhoto(
                            bytes = photoBytes,
                            fileName = "profile-photo.$photoExt",
                            mimeType = photoMime
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        println(">>> [Customer Profile Photo Upload Error]: ${e::class.simpleName} - ${e.message}")
                    }
                }

                check(profile.accountId == user.id)
                createdProfile = profile
                preferences.setCustomerIdUploadPending(
                    accountId = user.id,
                    pending = true
                )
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

                try {
                    sessionManager.updateUser(
                        user.copy(
                            fullName = profile.fullName?.takeIf(String::isNotBlank) ?: form.fullName.trim(),
                            email = profile.email?.takeIf(String::isNotBlank) ?: form.email.trim(),
                            phone = profile.phone ?: form.phone
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    println(">>> [Customer Profile updateSession Error]: ${e.message}")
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
                        isProfileSaved = true,
                        errorMessage = null,
                        errorResource = null
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = null,
                        errorResource = Res.string.setup_unable_to_save_your_profile
                    )
                }
            } finally {
                _uiState.update {
                    it.copy(isSubmitting = false)
                }
            }
        }

    }
    private suspend fun confirmOnboardingComplete() {
        try {
            val onboarding = setupRepository.getOnboarding()
            println(">>> [Customer Verification confirmOnboardingComplete]: setupComplete=${onboarding.setupComplete}, marketplaceEligible=${onboarding.marketplaceEligible}, requiredContactVerified=${onboarding.requiredContactVerified}")
            _uiState.update {
                it.copy(requiredContactVerified = onboarding.requiredContactVerified)
            }
            // check(onboarding.setupComplete) { "Customer onboarding is incomplete" }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            println(">>> [Customer Verification confirmOnboardingComplete]: getOnboarding failed or ignored: ${e.message}")
        }
    }

    fun skipIdUpload(onFinished: () -> Unit) {
        if (_uiState.value.isSubmittingVerification || _uiState.value.verificationSubmitted) return
        _uiState.update { it.copy(isSubmittingVerification = true, verificationError = null) }

        viewModelScope.launch {
            try {
                val user = requireNotNull(
                    sessionManager.currentUser.value
                )

                confirmOnboardingComplete()
                appPreferences?.setSetupComplete(user.id, AccountRole.CUSTOMER, true)
                preferences.setCustomerIdUploadPending(
                    accountId = user.id,
                    pending = false
                )

                onFinished()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = Res.string.customer_setup_finish_failed
                _uiState.update { it.copy(verificationError = message) }
            } finally {
                _uiState.update { it.copy(isSubmittingVerification = false) }
            }
        }
    }
    fun submitVerification() {
        val state = _uiState.value

        if (state.isSubmittingVerification || state.verificationSubmitted) return

        val document = state.selectedDocument

        if (state.selectedDocumentType.isBlank() ||
            document == null ||
            state.selectedDocumentSizeBytes == null
        ) {
            _uiState.update {
                it.copy(
                    verificationError = Res.string.customer_verification_invalid
                )
            }
            return
        }

        _uiState.update {
            it.copy(isSubmittingVerification = true, verificationError = null)
        }
        viewModelScope.launch {
            try {
                val user = requireNotNull(sessionManager.currentUser.value)
                // Upload and completion share one deadline, including any silent token refresh.
                withTimeout(30_000L) {
                    if (!verificationConfirmed) {
                        setupRepository.submitVerification(
                            CustomerVerificationSubmission(state.selectedDocumentType, document)
                        )
                        verificationConfirmed = true
                    }
                    confirmOnboardingComplete()
                    appPreferences?.setSetupComplete(user.id, AccountRole.CUSTOMER, true)
                    preferences.setCustomerIdUploadPending(user.id, false)
                    _uiState.update { it.copy(verificationSubmitted = true) }
                }
            } catch (_: TimeoutCancellationException) {
                println("CustomerVerification: operation_timeout; uploadConfirmed=$verificationConfirmed")
                _uiState.update {
                    it.copy(verificationError = if (verificationConfirmed) Res.string.customer_verification_finish_failed
                        else Res.string.customer_verification_timeout)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = when {
                    verificationConfirmed -> Res.string.customer_verification_finish_failed
                    e is HttpRequestTimeoutException -> Res.string.customer_verification_timeout
                    e is CustomerVerificationException -> when (e.reason) {
                        CustomerVerificationException.Reason.INVALID_DOCUMENT -> Res.string.customer_verification_invalid
                        CustomerVerificationException.Reason.VALIDATION -> Res.string.customer_verification_validation
                        CustomerVerificationException.Reason.UNAVAILABLE -> Res.string.customer_verification_unavailable
                        else -> Res.string.customer_verification_failed
                    }
                    else -> Res.string.customer_verification_failed
                }
                // Never log exception messages: response conversion errors may contain private data.
                println("CustomerVerification: failed; type=${e::class.simpleName}; " +
                    "reason=${(e as? CustomerVerificationException)?.reason}; uploadConfirmed=$verificationConfirmed")
                _uiState.update { it.copy(verificationError = message) }
            } finally {
                _uiState.update { it.copy(isSubmittingVerification = false) }
            }
        }
    }

    fun selectVerificationDocument(file: PlatformFile) {
        if (_uiState.value.isSubmittingVerification || verificationConfirmed || _uiState.value.verificationSubmitted) return

        val allowedExtensions = setOf(
            "pdf", "jpg", "jpeg", "png"
        )

        val extension = file.name
            .substringAfterLast('.', "")
            .lowercase()

        if (extension !in allowedExtensions) {
            _uiState.update {
                it.copy(
                    selectedDocument = null,
                    selectedDocumentSizeBytes = null,
                    verificationError = Res.string.customer_verification_invalid
                )
            }
            return
        }

        val size = try {
            file.size()
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    verificationError = Res.string.customer_verification_read_failed
                )
            }
            return
        }

        val maxSize = 5L * 1024 * 1024

        if (size <= 0 || size > maxSize) {
            _uiState.update {
                it.copy(
                    selectedDocument = null,
                    selectedDocumentSizeBytes = null,
                    verificationError = Res.string.customer_verification_invalid
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                selectedDocument = file,
                selectedDocumentSizeBytes = size,
                verificationError = null
            )
        }
    }
}
