package org.lenny.project.kyc.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.kyc.domain.model.FaceValidationState
import org.lenny.project.kyc.domain.model.FaceValidationThresholds
import org.lenny.project.kyc.domain.model.KycCapturedMedia
import org.lenny.project.kyc.domain.model.KycDocumentType
import org.lenny.project.kyc.domain.model.KycStep
import org.lenny.project.kyc.domain.model.KycSubmissionStatus
import org.lenny.project.kyc.domain.model.KycVerificationRecord
import org.lenny.project.kyc.domain.model.LivenessChallengeStep
import org.lenny.project.kyc.domain.repository.KycRepository
import org.lenny.project.kyc.platform.deleteKycMediaFile
import org.lenny.project.kyc.platform.readKycMediaBytes
import org.lenny.project.profile.domain.ProfileRole
import org.lenny.project.setup.domain.model.ProviderEvidence
import org.lenny.project.setup.domain.model.SetupRequestException

data class KycUiState(
    val role: ProfileRole = ProfileRole.CUSTOMER,
    val currentStep: KycStep = KycStep.INTRO,
    val consentAccepted: Boolean = false,
    val selectedDocumentType: KycDocumentType? = null,
    val frontMedia: KycCapturedMedia? = null,
    val backMedia: KycCapturedMedia? = null,
    val selfieMedia: KycCapturedMedia? = null,
    val pendingPreviewMedia: KycCapturedMedia? = null,
    val faceValidationState: FaceValidationState = FaceValidationState.Processing,
    val faceThresholds: FaceValidationThresholds = FaceValidationThresholds(),
    val livenessSteps: List<LivenessChallengeStep> = listOf(
        LivenessChallengeStep.TURN_LEFT,
        LivenessChallengeStep.TURN_RIGHT,
        LivenessChallengeStep.LOOK_UP,
        LivenessChallengeStep.LOOK_DOWN,
        LivenessChallengeStep.LOOK_STRAIGHT
    ),
    val currentLivenessIndex: Int = 0,
    val isSubmitting: Boolean = false,
    val isLoadingStatus: Boolean = false,
    val errorMessage: String? = null,
    val verificationRecord: KycVerificationRecord = KycVerificationRecord(),
    val hasSubmittedInCurrentFlow: Boolean = false,
    val singleCaptureRetakeTarget: KycStep? = null
) {
    fun canFinishWithSupportingEvidence(expectedIdentifiers: Set<String>): Boolean =
        expectedIdentifiers.isEmpty() ||
            (hasSubmittedInCurrentFlow && verificationRecord.evidenceIdentifiers.containsAll(expectedIdentifiers))

    val activeLivenessStep: LivenessChallengeStep
        get() = livenessSteps.getOrElse(currentLivenessIndex) { LivenessChallengeStep.LOOK_STRAIGHT }

    val isCurrentLivenessPoseMatched: Boolean
        get() {
            val pose = when (val s = faceValidationState) {
                is FaceValidationState.Valid -> s.pose
                is FaceValidationState.IncorrectOrientation -> s.pose
                else -> return false
            }
            return when (activeLivenessStep) {
                LivenessChallengeStep.TURN_LEFT -> pose.yawDegrees >= faceThresholds.challengeYawDegrees
                LivenessChallengeStep.TURN_RIGHT -> pose.yawDegrees <= -faceThresholds.challengeYawDegrees
                LivenessChallengeStep.LOOK_UP -> pose.pitchDegrees >= faceThresholds.challengePitchDegrees
                LivenessChallengeStep.LOOK_DOWN -> pose.pitchDegrees <= -faceThresholds.challengePitchDegrees
                LivenessChallengeStep.LOOK_STRAIGHT -> faceValidationState is FaceValidationState.Valid
            }
        }

    val isReadyToCaptureSelfie: Boolean
        get() = activeLivenessStep == LivenessChallengeStep.LOOK_STRAIGHT &&
            faceValidationState is FaceValidationState.Valid
}

sealed interface KycUiEvent {
    data class Initialize(val role: ProfileRole, val startAtStatusIfSubmitted: Boolean = false) : KycUiEvent
    data class ConsentChanged(val accepted: Boolean) : KycUiEvent
    data object ContinueFromIntro : KycUiEvent
    data class DocumentTypeSelected(val type: KycDocumentType) : KycUiEvent
    data object ContinueFromDocumentType : KycUiEvent
    data class MediaCaptured(val media: KycCapturedMedia) : KycUiEvent
    data class CaptureError(val message: String) : KycUiEvent
    data object ConfirmCapturedMedia : KycUiEvent
    data object RetakePendingMedia : KycUiEvent
    data class FaceValidationUpdated(val state: FaceValidationState) : KycUiEvent
    data object AdvanceLivenessStep : KycUiEvent
    data object RetakeFrontFromReview : KycUiEvent
    data object RetakeBackFromReview : KycUiEvent
    data object RetakeSelfieFromReview : KycUiEvent
    data class SubmitVerification(val extraProviderEvidence: List<ProviderEvidence> = emptyList()) : KycUiEvent
    data object RefreshStatus : KycUiEvent
    data object StartResubmission : KycUiEvent
    data object NavigateBack : KycUiEvent
    data object ClearError : KycUiEvent
}

class KycViewModel(
    private val repository: KycRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(KycUiState())
    val uiState: StateFlow<KycUiState> = _uiState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KycUiState())

    private var initializedRole: ProfileRole? = null
    private var initializedAccountId: String? = null

    fun onEvent(event: KycUiEvent) {
        when (event) {
            is KycUiEvent.Initialize -> initialize(event.role, event.startAtStatusIfSubmitted)
            is KycUiEvent.ConsentChanged -> _uiState.update { it.copy(consentAccepted = event.accepted) }
            KycUiEvent.ContinueFromIntro -> {
                if (_uiState.value.consentAccepted) {
                    _uiState.update { it.copy(currentStep = KycStep.DOCUMENT_TYPE, errorMessage = null) }
                }
            }
            is KycUiEvent.DocumentTypeSelected -> _uiState.update {
                val clearBack = !event.type.requiresBack
                it.copy(
                    selectedDocumentType = event.type,
                    backMedia = if (clearBack) null else it.backMedia,
                    errorMessage = null
                )
            }
            KycUiEvent.ContinueFromDocumentType -> {
                if (_uiState.value.selectedDocumentType != null) {
                    _uiState.update {
                        it.copy(
                            currentStep = KycStep.ID_FRONT,
                            pendingPreviewMedia = null,
                            errorMessage = null
                        )
                    }
                }
            }
            is KycUiEvent.MediaCaptured -> _uiState.update {
                it.copy(pendingPreviewMedia = event.media, errorMessage = null)
            }
            is KycUiEvent.CaptureError -> _uiState.update {
                it.copy(errorMessage = event.message)
            }
            KycUiEvent.RetakePendingMedia -> {
                val pending = _uiState.value.pendingPreviewMedia
                _uiState.update {
                    it.copy(
                        pendingPreviewMedia = null,
                        currentLivenessIndex = if (it.currentStep == KycStep.SELFIE) 0 else it.currentLivenessIndex,
                        errorMessage = null
                    )
                }
                if (pending != null) {
                    viewModelScope.launch { deleteKycMediaFile(pending.filePath) }
                }
            }
            KycUiEvent.ConfirmCapturedMedia -> confirmPendingMedia()
            is KycUiEvent.FaceValidationUpdated -> {
                if (_uiState.value.faceValidationState != event.state) {
                    _uiState.update { it.copy(faceValidationState = event.state) }
                }
            }
            KycUiEvent.AdvanceLivenessStep -> {
                _uiState.update { state ->
                    if (state.currentLivenessIndex < state.livenessSteps.lastIndex && state.isCurrentLivenessPoseMatched) {
                        state.copy(currentLivenessIndex = state.currentLivenessIndex + 1)
                    } else {
                        state
                    }
                }
            }
            KycUiEvent.RetakeFrontFromReview -> _uiState.update {
                it.copy(
                    currentStep = KycStep.ID_FRONT,
                    pendingPreviewMedia = null,
                    singleCaptureRetakeTarget = KycStep.REVIEW,
                    errorMessage = null
                )
            }
            KycUiEvent.RetakeBackFromReview -> _uiState.update {
                it.copy(
                    currentStep = KycStep.ID_BACK,
                    pendingPreviewMedia = null,
                    singleCaptureRetakeTarget = KycStep.REVIEW,
                    errorMessage = null
                )
            }
            KycUiEvent.RetakeSelfieFromReview -> _uiState.update {
                it.copy(
                    currentStep = KycStep.SELFIE,
                    pendingPreviewMedia = null,
                    faceValidationState = FaceValidationState.Processing,
                    currentLivenessIndex = 0,
                    singleCaptureRetakeTarget = KycStep.REVIEW,
                    errorMessage = null
                )
            }
            is KycUiEvent.SubmitVerification -> submit(event.extraProviderEvidence)
            KycUiEvent.RefreshStatus -> loadStatus()
            KycUiEvent.StartResubmission -> resetDraftForCapture()
            KycUiEvent.NavigateBack -> navigateBack()
            KycUiEvent.ClearError -> _uiState.update { it.copy(errorMessage = null) }
        }
    }

    private fun initialize(role: ProfileRole, startAtStatusIfSubmitted: Boolean) {
        _uiState.update { it.copy(hasSubmittedInCurrentFlow = false) }
        val currentAccountId = sessionManager.currentUser.value?.id
        val accountOrRoleChanged = initializedRole != role || initializedAccountId != currentAccountId
        initializedRole = role
        initializedAccountId = currentAccountId
        if (accountOrRoleChanged) {
            _uiState.value = KycUiState(role = role)
        }
        if (startAtStatusIfSubmitted) {
            loadStatus(jumpToStatusIfSubmitted = true)
        }
    }

    private fun confirmPendingMedia() {
        val state = _uiState.value
        val captured = state.pendingPreviewMedia ?: return
        val docType = state.selectedDocumentType
        val returnToReview = state.singleCaptureRetakeTarget == KycStep.REVIEW

        when (state.currentStep) {
            KycStep.ID_FRONT -> {
                val old = state.frontMedia
                val nextStep = when {
                    returnToReview -> KycStep.REVIEW
                    docType?.requiresBack == true -> KycStep.ID_BACK
                    else -> KycStep.SELFIE
                }
                _uiState.update {
                    it.copy(
                        frontMedia = captured,
                        pendingPreviewMedia = null,
                        singleCaptureRetakeTarget = null,
                        currentStep = nextStep,
                        faceValidationState = FaceValidationState.Processing
                    )
                }
                if (old != null && old.filePath != captured.filePath) {
                    viewModelScope.launch { deleteKycMediaFile(old.filePath) }
                }
            }
            KycStep.ID_BACK -> {
                val old = state.backMedia
                val nextStep = if (returnToReview) KycStep.REVIEW else KycStep.SELFIE
                _uiState.update {
                    it.copy(
                        backMedia = captured,
                        pendingPreviewMedia = null,
                        singleCaptureRetakeTarget = null,
                        currentStep = nextStep,
                        faceValidationState = FaceValidationState.Processing
                    )
                }
                if (old != null && old.filePath != captured.filePath) {
                    viewModelScope.launch { deleteKycMediaFile(old.filePath) }
                }
            }
            KycStep.SELFIE -> {
                val old = state.selfieMedia
                _uiState.update {
                    it.copy(
                        selfieMedia = captured,
                        pendingPreviewMedia = null,
                        singleCaptureRetakeTarget = null,
                        currentStep = KycStep.REVIEW
                    )
                }
                if (old != null && old.filePath != captured.filePath) {
                    viewModelScope.launch { deleteKycMediaFile(old.filePath) }
                }
            }
            else -> Unit
        }
    }

    private fun submit(extraProviderEvidence: List<ProviderEvidence>) {
        val state = _uiState.value
        if (state.isSubmitting) return
        val docType = state.selectedDocumentType ?: return
        val front = state.frontMedia ?: return
        val selfie = state.selfieMedia ?: return
        val back = state.backMedia
        if (docType.requiresBack && back == null) {
            _uiState.update { it.copy(errorMessage = "Back of ID is required for this document type.") }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val frontBytes = readKycMediaBytes(front.filePath)
                val backBytes = back?.let { readKycMediaBytes(it.filePath) }
                val selfieBytes = readKycMediaBytes(selfie.filePath)
                val record = repository.submitKycVerification(
                    role = state.role,
                    documentType = docType,
                    frontBytes = frontBytes,
                    backBytes = backBytes,
                    selfieBytes = selfieBytes,
                    extraProviderEvidence = extraProviderEvidence
                )
                cleanupTempFiles(listOfNotNull(front.filePath, back?.filePath, selfie.filePath))
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        verificationRecord = record,
                        hasSubmittedInCurrentFlow = true,
                        frontMedia = null,
                        backMedia = null,
                        selfieMedia = null,
                        pendingPreviewMedia = null,
                        currentStep = KycStep.STATUS
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = (e as? SetupRequestException)?.detail
                    ?: e.message
                    ?: "Failed to submit identity verification."
                _uiState.update { it.copy(isSubmitting = false, errorMessage = message) }
            }
        }
    }

    private fun loadStatus(jumpToStatusIfSubmitted: Boolean = false) {
        val role = _uiState.value.role
        _uiState.update { it.copy(isLoadingStatus = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val record = repository.getVerificationStatus(role)
                _uiState.update { state ->
                    val nextStep = if (jumpToStatusIfSubmitted) {
                        if (record.status != KycSubmissionStatus.NOT_SUBMITTED) KycStep.STATUS else KycStep.INTRO
                    } else {
                        state.currentStep
                    }
                    state.copy(
                        isLoadingStatus = false,
                        verificationRecord = record,
                        currentStep = nextStep
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingStatus = false,
                        verificationRecord = if (jumpToStatusIfSubmitted) KycVerificationRecord() else it.verificationRecord,
                        currentStep = if (jumpToStatusIfSubmitted) KycStep.INTRO else it.currentStep,
                        errorMessage = (e as? SetupRequestException)?.detail ?: e.message
                    )
                }
            }
        }
    }

    private fun resetDraftForCapture() {
        val state = _uiState.value
        val paths = listOfNotNull(
            state.frontMedia?.filePath,
            state.backMedia?.filePath,
            state.selfieMedia?.filePath,
            state.pendingPreviewMedia?.filePath
        )
        viewModelScope.launch { cleanupTempFiles(paths) }
        _uiState.update {
            it.copy(
                currentStep = KycStep.INTRO,
                consentAccepted = false,
                selectedDocumentType = null,
                frontMedia = null,
                backMedia = null,
                selfieMedia = null,
                pendingPreviewMedia = null,
                singleCaptureRetakeTarget = null,
                faceValidationState = FaceValidationState.Processing,
                errorMessage = null
            )
        }
    }

    private fun navigateBack() {
        val state = _uiState.value
        if (state.pendingPreviewMedia != null) {
            onEvent(KycUiEvent.RetakePendingMedia)
            return
        }
        val prev = when (state.currentStep) {
            KycStep.INTRO -> null
            KycStep.DOCUMENT_TYPE -> KycStep.INTRO
            KycStep.ID_FRONT -> if (state.singleCaptureRetakeTarget == KycStep.REVIEW) KycStep.REVIEW else KycStep.DOCUMENT_TYPE
            KycStep.ID_BACK -> if (state.singleCaptureRetakeTarget == KycStep.REVIEW) KycStep.REVIEW else KycStep.ID_FRONT
            KycStep.SELFIE -> when {
                state.singleCaptureRetakeTarget == KycStep.REVIEW -> KycStep.REVIEW
                state.selectedDocumentType?.requiresBack == true -> KycStep.ID_BACK
                else -> KycStep.ID_FRONT
            }
            KycStep.REVIEW -> KycStep.SELFIE
            KycStep.STATUS -> null
        }
        if (prev != null) {
            _uiState.update {
                it.copy(
                    currentStep = prev,
                    singleCaptureRetakeTarget = null,
                    errorMessage = null
                )
            }
        }
    }

    private suspend fun cleanupTempFiles(paths: List<String>) {
        paths.forEach { deleteKycMediaFile(it) }
    }

    override fun onCleared() {
        val state = _uiState.value
        val paths = listOfNotNull(
            state.frontMedia?.filePath,
            state.backMedia?.filePath,
            state.selfieMedia?.filePath,
            state.pendingPreviewMedia?.filePath
        )
        paths.forEach { path ->
            viewModelScope.launch { deleteKycMediaFile(path) }
        }
        super.onCleared()
    }
}
