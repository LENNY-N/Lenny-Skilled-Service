package org.lenny.project.kyc.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.kyc.domain.model.FaceValidationState
import org.lenny.project.kyc.domain.model.KycCapturedMedia
import org.lenny.project.kyc.domain.model.KycDocumentType
import org.lenny.project.kyc.domain.model.KycStep
import org.lenny.project.kyc.domain.model.KycSubmissionStatus
import org.lenny.project.kyc.domain.model.LivenessChallengeStep
import org.lenny.project.kyc.platform.KycDocumentCameraPreview
import org.lenny.project.kyc.platform.KycLocalImagePreview
import org.lenny.project.kyc.platform.KycSelfieCameraPreview
import org.lenny.project.profile.domain.ProfileRole
import org.lenny.project.setup.document.toFileSize
import org.lenny.project.setup.domain.model.ProviderEvidence
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun KycFlowScreen(
    role: ProfileRole,
    onExit: () -> Unit,
    onCompleted: () -> Unit,
    startAtStatusIfSubmitted: Boolean = true,
    extraProviderEvidence: List<ProviderEvidence> = emptyList(),
    viewModel: KycViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(role, startAtStatusIfSubmitted) {
        viewModel.onEvent(KycUiEvent.Initialize(role, startAtStatusIfSubmitted))
    }

    val handleBack: () -> Unit = {
        if (state.currentStep == KycStep.INTRO || state.currentStep == KycStep.STATUS) {
            onExit()
        } else {
            viewModel.onEvent(KycUiEvent.NavigateBack)
        }
    }

    BackHandler(onBack = handleBack)

    KycFlowContent(
        state = state,
        extraProviderEvidence = extraProviderEvidence,
        onEvent = viewModel::onEvent,
        onBack = handleBack,
        onDone = onCompleted
    )
}

@Composable
fun KycFlowContent(
    state: KycUiState,
    extraProviderEvidence: List<ProviderEvidence>,
    onEvent: (KycUiEvent) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    when (state.currentStep) {
        KycStep.INTRO -> KycIntroStep(state, onEvent, onBack)
        KycStep.DOCUMENT_TYPE -> KycDocumentTypeStep(state, onEvent, onBack)
        KycStep.ID_FRONT -> KycDocumentCaptureStep(
            title = stringResource(Res.string.kyc_capture_front_title),
            pendingMedia = state.pendingPreviewMedia,
            errorMessage = state.errorMessage,
            onCaptured = { onEvent(KycUiEvent.MediaCaptured(it)) },
            onError = { onEvent(KycUiEvent.CaptureError(it)) },
            onConfirm = { onEvent(KycUiEvent.ConfirmCapturedMedia) },
            onRetake = { onEvent(KycUiEvent.RetakePendingMedia) },
            onBack = onBack
        )
        KycStep.ID_BACK -> KycDocumentCaptureStep(
            title = stringResource(Res.string.kyc_capture_back_title),
            pendingMedia = state.pendingPreviewMedia,
            errorMessage = state.errorMessage,
            onCaptured = { onEvent(KycUiEvent.MediaCaptured(it)) },
            onError = { onEvent(KycUiEvent.CaptureError(it)) },
            onConfirm = { onEvent(KycUiEvent.ConfirmCapturedMedia) },
            onRetake = { onEvent(KycUiEvent.RetakePendingMedia) },
            onBack = onBack
        )
        KycStep.SELFIE -> KycSelfieCaptureStep(
            state = state,
            onValidationChanged = { onEvent(KycUiEvent.FaceValidationUpdated(it)) },
            onAdvanceLiveness = { onEvent(KycUiEvent.AdvanceLivenessStep) },
            onCaptured = { onEvent(KycUiEvent.MediaCaptured(it)) },
            onError = { onEvent(KycUiEvent.CaptureError(it)) },
            onConfirm = { onEvent(KycUiEvent.ConfirmCapturedMedia) },
            onRetake = { onEvent(KycUiEvent.RetakePendingMedia) },
            onBack = onBack
        )
        KycStep.REVIEW -> KycReviewStep(
            state = state,
            onRetakeFront = { onEvent(KycUiEvent.RetakeFrontFromReview) },
            onRetakeBack = { onEvent(KycUiEvent.RetakeBackFromReview) },
            onRetakeSelfie = { onEvent(KycUiEvent.RetakeSelfieFromReview) },
            onSubmit = { onEvent(KycUiEvent.SubmitVerification(extraProviderEvidence)) },
            onBack = onBack
        )
        KycStep.STATUS -> KycStatusStep(
            state = state,
            expectedEvidenceIdentifiers = extraProviderEvidence.map { it.identifier }.toSet(),
            onRefresh = { onEvent(KycUiEvent.RefreshStatus) },
            onResubmit = { onEvent(KycUiEvent.StartResubmission) },
            onDone = onDone,
            onBack = onBack
        )
    }
}

@Composable
private fun KycScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = softSurface,
        topBar = {
            TopBar(title = title, onBack = onBack)
        },
        bottomBar = bottomBar
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = secondaryText,
                    lineHeight = 20.sp
                )
            }
            content()
        }
    }
}

@Composable
private fun KycIntroStep(
    state: KycUiState,
    onEvent: (KycUiEvent) -> Unit,
    onBack: () -> Unit
) {
    KycScaffold(
        title = stringResource(Res.string.kyc_title),
        subtitle = stringResource(Res.string.kyc_intro_subtitle),
        onBack = onBack,
        bottomBar = {
            Surface(color = surface, shadowElevation = 4.dp) {
                Button(
                    onClick = { onEvent(KycUiEvent.ContinueFromIntro) },
                    enabled = state.consentAccepted,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(Res.string.kyc_continue), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        KycInfoCard(
            title = stringResource(Res.string.kyc_intro_why_title),
            body = stringResource(Res.string.kyc_intro_why_body)
        )
        KycInfoCard(
            title = stringResource(Res.string.kyc_intro_docs_title),
            body = stringResource(Res.string.kyc_intro_docs_body)
        )
        KycInfoCard(
            title = stringResource(Res.string.kyc_intro_selfie_title),
            body = stringResource(Res.string.kyc_intro_selfie_body)
        )
        Column(
            modifier = Modifier.fillMaxWidth().background(tealTint, RoundedCornerShape(12.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(Res.drawable.password_icon), contentDescription = null, tint = primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(Res.string.kyc_intro_privacy_title),
                    fontWeight = FontWeight.SemiBold,
                    color = primary,
                    fontSize = 14.sp
                )
            }
            Text(stringResource(Res.string.kyc_intro_privacy_body), fontSize = 13.sp, color = text.copy(alpha = 0.8f))
        }
        Surface(
            color = surface,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().clickable { onEvent(KycUiEvent.ConsentChanged(!state.consentAccepted)) }
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = state.consentAccepted,
                    onCheckedChange = { onEvent(KycUiEvent.ConsentChanged(it)) }
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.kyc_intro_consent), fontSize = 13.sp, color = text)
            }
        }
    }
}

@Composable
private fun KycInfoCard(title: String, body: String) {
    Surface(color = surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = text)
            Text(body, fontSize = 13.sp, color = text.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun KycDocumentTypeStep(
    state: KycUiState,
    onEvent: (KycUiEvent) -> Unit,
    onBack: () -> Unit
) {
    KycScaffold(
        title = stringResource(Res.string.kyc_doc_type_title),
        subtitle = stringResource(Res.string.kyc_doc_type_subtitle),
        onBack = onBack,
        bottomBar = {
            Surface(color = surface, shadowElevation = 4.dp) {
                Button(
                    onClick = { onEvent(KycUiEvent.ContinueFromDocumentType) },
                    enabled = state.selectedDocumentType != null,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(Res.string.kyc_continue), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        KycDocumentType.entries.forEach { docType ->
            val selected = state.selectedDocumentType == docType
            Surface(
                color = surface,
                shape = RoundedCornerShape(14.dp),
                border = if (selected) BorderStroke(2.dp, primary) else null,
                modifier = Modifier.fillMaxWidth().clickable { onEvent(KycUiEvent.DocumentTypeSelected(docType)) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onEvent(KycUiEvent.DocumentTypeSelected(docType)) }
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(documentTypeLabel(docType), fontWeight = FontWeight.SemiBold, color = text)
                        Text(documentTypeDescription(docType), fontSize = 12.sp, color = text.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
private fun KycDocumentCaptureStep(
    title: String,
    pendingMedia: KycCapturedMedia?,
    errorMessage: String?,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    onConfirm: () -> Unit,
    onRetake: () -> Unit,
    onBack: () -> Unit
) {
    var captureTrigger by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (pendingMedia == null) {
            KycDocumentCameraPreview(
                captureTrigger = captureTrigger,
                onCaptured = onCaptured,
                onError = onError,
                modifier = Modifier.fillMaxSize()
            )
            DocumentFrameOverlay(modifier = Modifier.fillMaxSize())
        } else {
            KycLocalImagePreview(
                filePath = pendingMedia.filePath,
                contentDescription = title,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "‹",
                    color = Color.White,
                    fontSize = 32.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 12.dp, vertical = 4.dp)
                )
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = Color.White,
                        modifier = Modifier.background(errorRed.copy(alpha = 0.9f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
                if (pendingMedia == null) {
                    Text(
                        text = stringResource(Res.string.kyc_capture_doc_guide),
                        color = Color.White,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { captureTrigger += 1 },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(Res.string.kyc_capture_button), fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetake,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Black.copy(alpha = 0.6f))
                        ) {
                            Text(stringResource(Res.string.kyc_retake_button), color = Color.White)
                        }
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(Res.string.kyc_use_photo_button), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KycSelfieCaptureStep(
    state: KycUiState,
    onValidationChanged: (FaceValidationState) -> Unit,
    onAdvanceLiveness: () -> Unit,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    onConfirm: () -> Unit,
    onRetake: () -> Unit,
    onBack: () -> Unit
) {
    var captureTrigger by remember { mutableIntStateOf(0) }
    val pendingMedia = state.pendingPreviewMedia
    val activeStep = state.activeLivenessStep
    val poseMatched = state.isCurrentLivenessPoseMatched
    val readyToCapture = state.isReadyToCaptureSelfie

    // Advance after holding each directional liveness pose briefly.
    LaunchedEffect(poseMatched, state.currentLivenessIndex, pendingMedia) {
        if (poseMatched && pendingMedia == null && activeStep != LivenessChallengeStep.LOOK_STRAIGHT) {
            delay(350L)
            onAdvanceLiveness()
        }
    }

    // Automatic capture after holding the final straight-ahead pose.
    LaunchedEffect(readyToCapture, pendingMedia) {
        if (readyToCapture && pendingMedia == null) {
            delay(1200L)
            captureTrigger += 1
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (pendingMedia == null) {
            KycSelfieCameraPreview(
                captureTrigger = captureTrigger,
                thresholds = state.faceThresholds,
                onValidationChanged = onValidationChanged,
                onCaptured = onCaptured,
                onError = onError,
                modifier = Modifier.fillMaxSize()
            )
            SelfieOvalOverlay(isValid = poseMatched, modifier = Modifier.fillMaxSize())
        } else {
            KycLocalImagePreview(
                filePath = pendingMedia.filePath,
                contentDescription = stringResource(Res.string.kyc_selfie_title),
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "‹",
                    color = Color.White,
                    fontSize = 32.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 12.dp, vertical = 4.dp)
                )
                Text(stringResource(Res.string.kyc_selfie_title), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = Color.White,
                        modifier = Modifier.background(errorRed.copy(alpha = 0.9f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
                if (pendingMedia == null) {
                    val isFaceInFrame = state.faceValidationState is FaceValidationState.Valid ||
                        state.faceValidationState is FaceValidationState.IncorrectOrientation
                    val feedbackText = if (isFaceInFrame) {
                        livenessStepPrompt(activeStep, readyToCapture)
                    } else {
                        faceValidationFeedback(state.faceValidationState)
                    }
                    val badgeColor = if (poseMatched) Color(0xFF16A34A) else Color(0xFFDC2626)
                    Text(
                        text = stringResource(
                            Res.string.kyc_liveness_step_progress,
                            state.currentLivenessIndex + 1,
                            state.livenessSteps.size
                        ),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    Text(
                        text = feedbackText,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(badgeColor.copy(alpha = 0.88f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                    if (readyToCapture) {
                        Text(
                            text = stringResource(Res.string.kyc_selfie_auto_hint),
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = { captureTrigger += 1 },
                        enabled = readyToCapture,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(Res.string.kyc_capture_button), fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetake,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Black.copy(alpha = 0.6f))
                        ) {
                            Text(stringResource(Res.string.kyc_retake_button), color = Color.White)
                        }
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(Res.string.kyc_use_photo_button), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KycReviewStep(
    state: KycUiState,
    onRetakeFront: () -> Unit,
    onRetakeBack: () -> Unit,
    onRetakeSelfie: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    val docType = state.selectedDocumentType
    KycScaffold(
        title = stringResource(Res.string.kyc_review_title),
        subtitle = stringResource(Res.string.kyc_review_subtitle),
        onBack = onBack,
        bottomBar = {
            Surface(color = surface, shadowElevation = 4.dp) {
                Button(
                    onClick = onSubmit,
                    enabled = !state.isSubmitting && state.frontMedia != null && state.selfieMedia != null &&
                        (docType?.requiresBack != true || state.backMedia != null),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.kyc_submitting))
                    } else {
                        Text(stringResource(Res.string.kyc_submit_button), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) {
        docType?.let {
            Surface(color = surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.kyc_review_doc_type),
                        color = secondaryText,
                        fontSize = 13.sp
                    )
                    Text(
                        text = documentTypeLabel(it),
                        fontWeight = FontWeight.SemiBold,
                        color = text,
                        fontSize = 14.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        state.frontMedia?.let { media ->
            ReviewEvidenceCard(
                label = stringResource(Res.string.kyc_review_front_label),
                media = media,
                enabled = !state.isSubmitting,
                onRetake = onRetakeFront
            )
        }
        if (docType?.requiresBack == true) {
            state.backMedia?.let { media ->
                ReviewEvidenceCard(
                    label = stringResource(Res.string.kyc_review_back_label),
                    media = media,
                    enabled = !state.isSubmitting,
                    onRetake = onRetakeBack
                )
            }
        }
        state.selfieMedia?.let { media ->
            ReviewEvidenceCard(
                label = stringResource(Res.string.kyc_review_selfie_label),
                media = media,
                enabled = !state.isSubmitting,
                onRetake = onRetakeSelfie
            )
        }

        state.errorMessage?.let { msg ->
            Text(text = msg, color = errorRed, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ReviewEvidenceCard(
    label: String,
    media: KycCapturedMedia,
    enabled: Boolean,
    onRetake: () -> Unit
) {
    Surface(color = surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(label, fontWeight = FontWeight.SemiBold, color = text)
                    Text(media.sizeBytes.toFileSize(), fontSize = 12.sp, color = text.copy(alpha = 0.65f))
                }
                TextButton(onClick = onRetake, enabled = enabled) {
                    Text(stringResource(Res.string.kyc_retake_button), color = primary)
                }
            }
            KycLocalImagePreview(
                filePath = media.filePath,
                contentDescription = label,
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(10.dp))
            )
        }
    }
}

@Composable
private fun KycStatusStep(
    state: KycUiState,
    expectedEvidenceIdentifiers: Set<String>,
    onRefresh: () -> Unit,
    onResubmit: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val record = state.verificationRecord
    val missingSupportingDocuments = !state.canFinishWithSupportingEvidence(expectedEvidenceIdentifiers)
    KycScaffold(
        title = stringResource(Res.string.kyc_status_title),
        onBack = onBack,
        bottomBar = {
            Surface(color = surface, shadowElevation = 4.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (record.status == KycSubmissionStatus.NOT_SUBMITTED || record.status == KycSubmissionStatus.REJECTED) {
                        Button(
                            onClick = onResubmit,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                stringResource(
                                    if (record.status == KycSubmissionStatus.REJECTED) Res.string.kyc_resubmit_button
                                    else Res.string.kyc_start_button
                                ),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        if (missingSupportingDocuments) {
                            Text(stringResource(Res.string.kyc_supporting_not_submitted))
                        }
                        Button(
                            onClick = onDone,
                            enabled = !missingSupportingDocuments,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(Res.string.kyc_done_button), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    OutlinedButton(
                        onClick = onRefresh,
                        enabled = !state.isLoadingStatus,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(Res.string.kyc_refresh_button))
                    }
                }
            }
        }
    ) {
        if (state.isLoadingStatus) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        Surface(color = surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val (statusTitle, statusDesc, badgeBg) = when (record.status) {
                    KycSubmissionStatus.APPROVED -> Triple(
                        stringResource(Res.string.kyc_status_approved),
                        stringResource(Res.string.kyc_status_approved_desc),
                        Color(0xFFDCFCE7)
                    )
                    KycSubmissionStatus.PENDING -> Triple(
                        stringResource(Res.string.kyc_status_pending),
                        stringResource(Res.string.kyc_status_pending_desc),
                        tealTint
                    )
                    KycSubmissionStatus.REJECTED -> Triple(
                        stringResource(Res.string.kyc_status_rejected),
                        record.decisionReason?.let {
                            stringResource(Res.string.kyc_status_rejection_reason, it)
                        }.orEmpty(),
                        errorRed.copy(alpha = 0.12f)
                    )
                    KycSubmissionStatus.NOT_SUBMITTED -> Triple(
                        stringResource(Res.string.kyc_status_not_submitted),
                        stringResource(Res.string.kyc_status_not_submitted_desc),
                        softSurface
                    )
                }
                Row(
                    modifier = Modifier.background(badgeBg, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (record.status == KycSubmissionStatus.APPROVED) {
                        Icon(painterResource(Res.drawable.verified_inline_status), contentDescription = null, tint = Color(0xFF16A34A))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(statusTitle, fontWeight = FontWeight.Bold, color = text, fontSize = 14.sp)
                }
                if (statusDesc.isNotBlank()) {
                    Text(statusDesc, fontSize = 13.sp, color = text.copy(alpha = 0.8f))
                }
            }
        }
        state.errorMessage?.let { msg ->
            Text(text = msg, color = errorRed, fontSize = 13.sp)
        }
    }
}

@Composable
private fun documentTypeLabel(type: KycDocumentType): String = when (type) {
    KycDocumentType.NATIONAL_ID -> stringResource(Res.string.kyc_doc_national_id)
    KycDocumentType.KEBELE_ID -> stringResource(Res.string.kyc_doc_kebele_id)
    KycDocumentType.PASSPORT -> stringResource(Res.string.kyc_doc_passport)
    KycDocumentType.DRIVERS_LICENSE -> stringResource(Res.string.kyc_doc_drivers_license)
}

@Composable
private fun documentTypeDescription(type: KycDocumentType): String = when (type) {
    KycDocumentType.NATIONAL_ID -> stringResource(Res.string.kyc_doc_national_id_desc)
    KycDocumentType.KEBELE_ID -> stringResource(Res.string.kyc_doc_kebele_id_desc)
    KycDocumentType.PASSPORT -> stringResource(Res.string.kyc_doc_passport_desc)
    KycDocumentType.DRIVERS_LICENSE -> stringResource(Res.string.kyc_doc_drivers_license_desc)
}

@Composable
private fun livenessStepPrompt(step: LivenessChallengeStep, readyToCapture: Boolean): String = when (step) {
    LivenessChallengeStep.TURN_LEFT -> stringResource(Res.string.kyc_liveness_turn_left)
    LivenessChallengeStep.TURN_RIGHT -> stringResource(Res.string.kyc_liveness_turn_right)
    LivenessChallengeStep.LOOK_UP -> stringResource(Res.string.kyc_liveness_look_up)
    LivenessChallengeStep.LOOK_DOWN -> stringResource(Res.string.kyc_liveness_look_down)
    LivenessChallengeStep.LOOK_STRAIGHT -> if (readyToCapture) {
        stringResource(Res.string.kyc_selfie_valid)
    } else {
        stringResource(Res.string.kyc_liveness_look_straight)
    }
}

@Composable
private fun faceValidationFeedback(state: FaceValidationState): String = when (state) {
    FaceValidationState.NoFaceDetected -> stringResource(Res.string.kyc_selfie_no_face)
    FaceValidationState.MultipleFacesDetected -> stringResource(Res.string.kyc_selfie_multiple_faces)
    FaceValidationState.TooFar -> stringResource(Res.string.kyc_selfie_too_far)
    FaceValidationState.TooClose -> stringResource(Res.string.kyc_selfie_too_close)
    FaceValidationState.OffCenter -> stringResource(Res.string.kyc_selfie_off_center)
    is FaceValidationState.IncorrectOrientation -> stringResource(Res.string.kyc_selfie_orientation)
    is FaceValidationState.Valid -> stringResource(Res.string.kyc_selfie_valid)
    FaceValidationState.Processing -> stringResource(Res.string.kyc_selfie_processing)
    is FaceValidationState.Error -> state.message ?: stringResource(Res.string.kyc_selfie_processing)
}
