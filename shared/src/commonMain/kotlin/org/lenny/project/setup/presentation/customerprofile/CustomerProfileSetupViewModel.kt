package org.lenny.project.setup.presentation.customerprofile

import lenny.shared.generated.resources.setup_unable_to_save_your_profile
import lenny.shared.generated.resources.setup_unable_to_load_your_profile
import lenny.shared.generated.resources.setup_please_complete_the_required_fields
import lenny.shared.generated.resources.setup_photo_upload_is_unavailable_remove_the_selected_photo_to_continue
import lenny.shared.generated.resources.setup_photo_required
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
import org.lenny.project.setup.presentation.*
import org.lenny.project.setup.domain.model.SetupRequestException
import lenny.shared.generated.resources.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import org.lenny.project.utils.compressImageIfNeeded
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
import org.lenny.project.setup.components.Gender
import org.lenny.project.setup.components.isAtLeast18YearsOld
import org.lenny.project.setup.components.toSetupGender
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
    val dateOfBirth: String = "",
    val gender: Gender? = null,

    val photo: PlatformFile? = null,
    val profilePhotoUrl: String? = null,
    val profilePhotoBytes: ByteArray? = null,
    val hasUploadedPhoto: Boolean = false,

    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val isProfileSaved: Boolean = false,
    val issues: List<SetupIssue> = emptyList(),
    val verificationIssues: List<SetupIssue> = emptyList(),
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
                (photo != null || hasUploadedPhoto) &&
                fullName.isNotBlank() &&
                !isLoadingDistricts && !districtLoadFailed &&
                serviceArea != null && districtOptions.any { it.id == serviceArea.id } &&
                !preferredLanguage.isNullOrBlank() &&
                dateOfBirth.isNotBlank() && isAtLeast18YearsOld(dateOfBirth) &&
                gender != null &&
                ((phoneProvidedByAuth && email.isBlank()) || isValidEmail(email.trim())) &&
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

    data class DateOfBirthChanged(
        val value: String
    ) : CustomerProfileSetupUiEvent

    data class GenderChanged(
        val value: Gender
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
                            dateOfBirth = savedProfile.dateOfBirth.orEmpty(),
                            gender = savedProfile.gender?.toSetupGender(),
                            profilePhotoUrl = savedProfile.profilePhotoUrl,
                            profilePhotoBytes = savedProfile.profilePhotoBytes,
                            hasUploadedPhoto = !savedProfile.profilePhotoUrl.isNullOrBlank() ||
                                savedProfile.profilePhotoBytes?.isNotEmpty() == true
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
                            verificationIssues = emptyList(), verificationError = null
                        )
                    }

                is CustomerProfileSetupUiEvent.DocumentChanged ->
                    return@update if (state.isSubmittingVerification || verificationConfirmed || state.verificationSubmitted) {
                        state
                    } else {
                        state.copy(
                            selectedDocument = event.file,
                            selectedDocumentSizeBytes = null,
                            verificationIssues = emptyList(), verificationError = null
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
                        val normalizedPhone = org.lenny.project.auth.domain.validation.normalizeAndCapEthiopianPhone(event.value)
                        state.copy(
                            phone = normalizedPhone,
                            phoneVerified = if (state.phone == normalizedPhone) {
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

                is CustomerProfileSetupUiEvent.DateOfBirthChanged ->
                    state.copy(dateOfBirth = event.value)

                is CustomerProfileSetupUiEvent.GenderChanged ->
                    state.copy(gender = event.value)

                is CustomerProfileSetupUiEvent.PhotoChanged ->
                    state.copy(photo = event.file)

                is CustomerProfileSetupUiEvent.ErrorOccurred ->
                    return@update state.copy(
                        errorMessage = event.message,
                        errorResource = null
                    )
                  else -> state
            }

            val field = when (event) {
                is CustomerProfileSetupUiEvent.NameChanged -> "fullName"
                is CustomerProfileSetupUiEvent.EmailChanged -> "email"
                is CustomerProfileSetupUiEvent.PhoneChanged -> "phone"
                is CustomerProfileSetupUiEvent.DistrictChanged -> "serviceAreaId"
                is CustomerProfileSetupUiEvent.LanguageChanged -> "preferredLanguage"
                is CustomerProfileSetupUiEvent.DateOfBirthChanged -> "dateOfBirth"
                is CustomerProfileSetupUiEvent.GenderChanged -> "gender"
                is CustomerProfileSetupUiEvent.PhotoChanged -> "photo"
                else -> ""
            }
            updated.copy(errorMessage = null, errorResource = null,
                issues = updated.issues.filterNot { it.field == field || it.field.isBlank() })
        }
    }

    private fun submitProfile() {


        val form = _uiState.value
        if (form.isInteractionLocked) return
        val trimmedEmail = form.email.trim()
        val emailOptional = form.phoneProvidedByAuth
        val issues = buildList {
            fun invalid(field: String, resource: StringResource) { add(SetupIssue(field, resource)) }
            if (form.photo == null && !form.hasUploadedPhoto) invalid("photo", Res.string.setup_photo_required)
            if (form.fullName.isBlank()) invalid("fullName", Res.string.setup_error_name_required)
            if ((trimmedEmail.isNotEmpty() || !emailOptional) && !isValidEmail(trimmedEmail)) {
                invalid("email", Res.string.setup_error_email_invalid)
            }
            if (!form.emailProvidedByAuth && !form.phoneProvidedByAuth && form.phone.isNullOrBlank()) {
                invalid("phone", Res.string.setup_error_phone_required)
            }
            when {
                form.serviceArea == null -> invalid("serviceAreaId", Res.string.setup_error_district_required)
                form.districtOptions.none { it.id == form.serviceArea.id } -> invalid("serviceAreaId", Res.string.setup_error_district_invalid)
            }
            if (form.preferredLanguage.isNullOrBlank()) invalid("preferredLanguage", Res.string.setup_error_language_required)
            when {
                form.dateOfBirth.isBlank() -> invalid("dateOfBirth", Res.string.setup_error_dob_required)
                !isAtLeast18YearsOld(form.dateOfBirth) -> invalid("dateOfBirth", Res.string.setup_error_dob_underage)
            }
            if (form.gender == null) invalid("gender", Res.string.setup_error_gender_required)
        }
        _uiState.update { it.copy(issues = issues, errorMessage = null, errorResource = null) }
        if (issues.isNotEmpty() || form.isLoadingDistricts || form.districtLoadFailed) return
        _uiState.update { it.copy(isSubmitting = true) }

        viewModelScope.launch {

            try {
                val user = requireNotNull(
                    sessionManager.currentUser.value
                )


                val profile = createdProfile ?: setupRepository.createProfile(
                    CustomerProfileCreate(
                        fullName = form.fullName.trim(),
                        email = trimmedEmail.takeIf(String::isNotBlank),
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
                            requireNotNull(form.serviceArea).id,
                        dateOfBirth = form.dateOfBirth,
                        gender = form.gender?.name
                    )
                )

                check(profile.accountId == user.id)
                createdProfile = profile
                var uploadedPhotoBytes: ByteArray? = null
                val photo = form.photo
                if (photo != null) {
                    val rawBytes = photo.readBytes()
                    val photoExt = photo.name.substringAfterLast('.', "").lowercase().ifBlank { "jpg" }
                    val rawMime = when (photoExt) {
                        "png" -> "image/png"
                        "heic", "heif" -> "image/heic"
                        "webp" -> "image/webp"
                        else -> "image/jpeg"
                    }
                    val compressed = compressImageIfNeeded(rawBytes, "profile-photo.$photoExt", rawMime)
                    setupRepository.uploadProfilePhoto(
                        bytes = compressed.bytes,
                        fileName = compressed.fileName,
                        mimeType = compressed.mimeType
                    )
                    uploadedPhotoBytes = compressed.bytes
                }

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
                            email = profile.email?.takeIf(String::isNotBlank) ?: trimmedEmail.takeIf(String::isNotBlank),
                            phone = profile.phone ?: form.phone,
                            profilePhotoBytes = uploadedPhotoBytes ?: user.profilePhotoBytes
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
                        profilePhotoUrl = profile.profilePhotoUrl ?: form.profilePhotoUrl,
                        profilePhotoBytes = uploadedPhotoBytes ?: form.profilePhotoBytes,
                        hasUploadedPhoto = uploadedPhotoBytes != null || form.hasUploadedPhoto,
                        emailEditable = profile.email.isNullOrBlank(),
                        isProfileSaved = true,
                        errorMessage = null,
                        errorResource = null
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val issues = ((e as? SetupRequestException) ?: (e as? CustomerVerificationException)?.problem)?.issues().orEmpty()
                _uiState.update {
                    it.copy(
                        issues = issues,
                        errorMessage = null,
                        errorResource = if (issues.isEmpty()) Res.string.setup_unable_to_save_your_profile else null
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

    fun editProfile() {
        if (!_uiState.value.isSubmittingVerification) {
            _uiState.update { it.copy(isProfileSaved = false) }
        }
    }

    fun submitVerification() {
        val state = _uiState.value

        if (state.isLoading || state.isSubmittingVerification || state.verificationSubmitted) return
        if (!state.hasUploadedPhoto) {
            _uiState.update { it.copy(verificationError = Res.string.setup_photo_required) }
            return
        }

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
            it.copy(isSubmittingVerification = true, verificationIssues = emptyList(), verificationError = null)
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
                val issues = ((e as? SetupRequestException) ?: (e as? CustomerVerificationException)?.problem)?.issues().orEmpty()
                _uiState.update { it.copy(verificationIssues = issues, verificationError = if (issues.isEmpty()) message else null) }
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

        if (size <= 0 || (extension == "pdf" && size > maxSize)) {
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
                verificationIssues = emptyList(), verificationError = null
            )
        }
    }
}
