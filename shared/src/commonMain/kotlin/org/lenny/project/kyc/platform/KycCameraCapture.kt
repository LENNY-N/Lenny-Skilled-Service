package org.lenny.project.kyc.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.lenny.project.kyc.domain.model.FaceValidationState
import org.lenny.project.kyc.domain.model.FaceValidationThresholds
import org.lenny.project.kyc.domain.model.KycCapturedMedia

@Composable
expect fun KycDocumentCameraPreview(
    captureTrigger: Int,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
)

@Composable
expect fun KycSelfieCameraPreview(
    captureTrigger: Int,
    thresholds: FaceValidationThresholds,
    onValidationChanged: (FaceValidationState) -> Unit,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
)

@Composable
expect fun KycLocalImagePreview(
    filePath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fitContent: Boolean = false
)

expect suspend fun readKycMediaBytes(filePath: String): ByteArray

expect suspend fun deleteKycMediaFile(filePath: String)
