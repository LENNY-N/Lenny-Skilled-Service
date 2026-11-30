package org.lenny.project.kyc.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.lenny.project.kyc.domain.model.FaceValidationState
import org.lenny.project.kyc.domain.model.FaceValidationThresholds
import org.lenny.project.kyc.domain.model.KycCapturedMedia

@Composable
actual fun KycDocumentCameraPreview(
    captureTrigger: Int,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier
) {
    Box(
        modifier = modifier.background(Color(0xFF111315)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Camera capture is currently available on Android devices.",
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
actual fun KycSelfieCameraPreview(
    captureTrigger: Int,
    thresholds: FaceValidationThresholds,
    onValidationChanged: (FaceValidationState) -> Unit,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier
) {
    Box(
        modifier = modifier.background(Color(0xFF111315)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "AI-assisted selfie capture is currently available on Android devices.",
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
actual fun KycLocalImagePreview(
    filePath: String,
    contentDescription: String?,
    modifier: Modifier
) {
    Box(modifier = modifier.background(Color(0xFF1A1A1A)))
}

actual suspend fun readKycMediaBytes(filePath: String): ByteArray = ByteArray(0)

actual suspend fun deleteKycMediaFile(filePath: String) = Unit
