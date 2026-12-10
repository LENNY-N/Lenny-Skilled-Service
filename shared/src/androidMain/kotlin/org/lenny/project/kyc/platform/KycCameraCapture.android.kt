package org.lenny.project.kyc.platform

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.lenny.project.kyc.domain.model.FacePoseMetrics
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
    CameraPermissionGate(modifier = modifier) {
        AndroidCameraHost(
            lensFacing = CameraSelector.LENS_FACING_BACK,
            captureTrigger = captureTrigger,
            thresholds = null,
            onValidationChanged = null,
            onCaptured = onCaptured,
            onError = onError,
            modifier = modifier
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
    CameraPermissionGate(modifier = modifier) {
        AndroidCameraHost(
            lensFacing = CameraSelector.LENS_FACING_FRONT,
            captureTrigger = captureTrigger,
            thresholds = thresholds,
            onValidationChanged = onValidationChanged,
            onCaptured = onCaptured,
            onError = onError,
            modifier = modifier
        )
    }
}

@Composable
actual fun KycLocalImagePreview(
    filePath: String,
    contentDescription: String?,
    modifier: Modifier,
    fitContent: Boolean
) {
    var bitmap by remember(filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(filePath) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(filePath) }.getOrNull()
        }
    }
    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = if (fitContent) ContentScale.Fit else ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(Color(0xFF1A1A1A)))
    }
}

actual suspend fun readKycMediaBytes(filePath: String): ByteArray = withContext(Dispatchers.IO) {
    File(filePath).readBytes()
}

actual suspend fun deleteKycMediaFile(filePath: String) {
    withContext(Dispatchers.IO) {
        runCatching { File(filePath).delete() }
    }
}

@Composable
private fun CameraPermissionGate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var requestedOnce by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        granted = isGranted
        requestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!granted) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    if (granted) {
        content()
    } else {
        Box(
            modifier = modifier.background(Color(0xFF111315)).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Camera permission is required to capture your identity document and selfie.",
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                    Text("Allow Camera")
                }
                if (requestedOnce) {
                    OutlinedButton(onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(intent)
                    }) {
                        Text("Open App Settings", color = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun AndroidCameraHost(
    lensFacing: Int,
    captureTrigger: Int,
    thresholds: FaceValidationThresholds?,
    onValidationChanged: ((FaceValidationState) -> Unit)?,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val currentOnCaptured by rememberUpdatedState(onCaptured)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnValidation by rememberUpdatedState(onValidationChanged)
    val currentThresholds by rememberUpdatedState(thresholds)

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var lastHandledTrigger by remember { mutableStateOf(captureTrigger) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val faceDetector = remember(lensFacing) {
        if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
            val options = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build()
            FaceDetection.getClient(options)
        } else {
            null
        }
    }
    val isAnalyzing = remember { AtomicBoolean(false) }

    DisposableEffect(lifecycleOwner, lensFacing) {
        var boundProvider: ProcessCameraProvider? = null
        val job = scope.launch {
            try {
                val provider = awaitCameraProvider(context)
                boundProvider = provider
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()

                provider.unbindAll()
                if (lensFacing == CameraSelector.LENS_FACING_FRONT && faceDetector != null) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        if (!isAnalyzing.compareAndSet(false, true)) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            isAnalyzing.set(false)
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val rotation = imageProxy.imageInfo.rotationDegrees
                        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
                        val proxyWidth = imageProxy.width
                        val proxyHeight = imageProxy.height
                        faceDetector.process(inputImage)
                            .addOnSuccessListener { faces ->
                                val state = evaluateFaces(
                                    faces = faces,
                                    imageWidth = proxyWidth,
                                    imageHeight = proxyHeight,
                                    rotationDegrees = rotation,
                                    previewWidth = previewView.width,
                                    previewHeight = previewView.height,
                                    isFrontCamera = true,
                                    thresholds = currentThresholds ?: FaceValidationThresholds()
                                )
                                currentOnValidation?.invoke(state)
                            }
                            .addOnFailureListener { exc ->
                                currentOnValidation?.invoke(FaceValidationState.Error(exc.message))
                            }
                            .addOnCompleteListener {
                                isAnalyzing.set(false)
                                imageProxy.close()
                            }
                    }
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture, analysis)
                } else {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                }
                imageCapture = capture
            } catch (e: Exception) {
                currentOnError(e.message ?: "Unable to initialize camera")
            }
        }

        onDispose {
            job.cancel()
            runCatching { boundProvider?.unbindAll() }
            runCatching { faceDetector?.close() }
            runCatching { analysisExecutor.shutdown() }
            imageCapture = null
        }
    }

    LaunchedEffect(captureTrigger, imageCapture) {
        val capture = imageCapture ?: return@LaunchedEffect
        if (captureTrigger <= 0 || captureTrigger == lastHandledTrigger) return@LaunchedEffect
        lastHandledTrigger = captureTrigger

        val kycDir = File(context.cacheDir, "kyc").apply { mkdirs() }
        val rawFile = File(kycDir, "raw-${UUID.randomUUID()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(rawFile).build()
        val previewW = previewView.width
        val previewH = previewView.height
        val cropToDocumentFrame = lensFacing == CameraSelector.LENS_FACING_BACK
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        try {
                            val compressed = withContext(Dispatchers.IO) {
                                compressAndOrientImage(
                                    sourceFile = rawFile,
                                    targetDir = kycDir,
                                    mirrorHorizontally = lensFacing == CameraSelector.LENS_FACING_FRONT,
                                    cropToDocumentFrame = cropToDocumentFrame,
                                    previewWidth = previewW,
                                    previewHeight = previewH
                                )
                            }
                            rawFile.delete()
                            currentOnCaptured(compressed)
                        } catch (e: Exception) {
                            rawFile.delete()
                            currentOnError(e.message ?: "Failed to process captured image")
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    rawFile.delete()
                    currentOnError(exception.message ?: "Failed to capture image")
                }
            }
        )
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}

private suspend fun awaitCameraProvider(context: Context): ProcessCameraProvider =
    suspendCancellableCoroutine { cont ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    cont.resume(future.get())
                } catch (e: Exception) {
                    cont.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

private fun evaluateFaces(
    faces: List<Face>,
    imageWidth: Int,
    imageHeight: Int,
    rotationDegrees: Int,
    previewWidth: Int,
    previewHeight: Int,
    isFrontCamera: Boolean,
    thresholds: FaceValidationThresholds
): FaceValidationState {
    if (faces.isEmpty()) return FaceValidationState.NoFaceDetected
    if (faces.size > 1) return FaceValidationState.MultipleFacesDetected

    val face = faces.first()
    val rotated = rotationDegrees == 90 || rotationDegrees == 270
    val uprightWidth = (if (rotated) imageHeight else imageWidth).toFloat().coerceAtLeast(1f)
    val uprightHeight = (if (rotated) imageWidth else imageHeight).toFloat().coerceAtLeast(1f)

    // Transform bounding box from ML Kit image space into normalized [0..1] PreviewView space
    // accounting for FILL_CENTER aspect-ratio cropping and front-camera mirroring.
    val viewW = previewWidth.toFloat().takeIf { it > 0f } ?: uprightWidth
    val viewH = previewHeight.toFloat().takeIf { it > 0f } ?: uprightHeight
    val scale = max(viewW / uprightWidth, viewH / uprightHeight)
    val scaledW = uprightWidth * scale
    val scaledH = uprightHeight * scale
    val cropOffsetX = (scaledW - viewW) / 2f
    val cropOffsetY = (scaledH - viewH) / 2f

    val box = face.boundingBox
    val leftInView = (box.left * scale - cropOffsetX) / viewW
    val rightInView = (box.right * scale - cropOffsetX) / viewW
    val topInView = (box.top * scale - cropOffsetY) / viewH
    val bottomInView = (box.bottom * scale - cropOffsetY) / viewH

    val rawCenterX = (leftInView + rightInView) / 2f
    val centerX = if (isFrontCamera) 1f - rawCenterX else rawCenterX
    val centerY = (topInView + bottomInView) / 2f
    val faceWidthRatio = abs(rightInView - leftInView)

    if (faceWidthRatio < thresholds.minFaceWidthRatio) return FaceValidationState.TooFar
    if (faceWidthRatio > thresholds.maxFaceWidthRatio) return FaceValidationState.TooClose

    if (abs(centerX - 0.5f) > thresholds.maxCenterOffsetX ||
        abs(centerY - 0.5f) > thresholds.maxCenterOffsetY
    ) {
        return FaceValidationState.OffCenter
    }

    val pose = FacePoseMetrics(
        yawDegrees = face.headEulerAngleY,
        pitchDegrees = face.headEulerAngleX
    )

    if (abs(face.headEulerAngleY) > thresholds.maxYawDegrees ||
        abs(face.headEulerAngleZ) > thresholds.maxRollDegrees ||
        abs(face.headEulerAngleX) > thresholds.maxPitchDegrees
    ) {
        return FaceValidationState.IncorrectOrientation(pose)
    }

    val leftEye = face.leftEyeOpenProbability
    val rightEye = face.rightEyeOpenProbability
    if (leftEye != null && rightEye != null &&
        leftEye < thresholds.minEyeOpenProbability &&
        rightEye < thresholds.minEyeOpenProbability
    ) {
        return FaceValidationState.IncorrectOrientation(pose)
    }

    return FaceValidationState.Valid(pose)
}

private fun compressAndOrientImage(
    sourceFile: File,
    targetDir: File,
    mirrorHorizontally: Boolean,
    cropToDocumentFrame: Boolean = false,
    previewWidth: Int = 0,
    previewHeight: Int = 0
): KycCapturedMedia {
    val exif = ExifInterface(sourceFile.absolutePath)
    val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath)
        ?: error("Unable to decode captured image")

    val orientMatrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> orientMatrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> orientMatrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> orientMatrix.postRotate(270f)
    }
    if (mirrorHorizontally) {
        orientMatrix.postScale(-1f, 1f)
    }

    val uprightBitmap = if (!orientMatrix.isIdentity) {
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, orientMatrix, true).also {
            if (it !== decoded) decoded.recycle()
        }
    } else {
        decoded
    }

    val croppedBitmap = if (cropToDocumentFrame) {
        cropBitmapToDocumentFrame(uprightBitmap, previewWidth, previewHeight).also {
            if (it !== uprightBitmap) uprightBitmap.recycle()
        }
    } else {
        uprightBitmap
    }

    val maxDim = 1600f
    val longest = max(croppedBitmap.width, croppedBitmap.height).toFloat()
    val finalBitmap = if (longest > maxDim) {
        val ratio = maxDim / longest
        val scaleMatrix = Matrix().apply { postScale(ratio, ratio) }
        Bitmap.createBitmap(croppedBitmap, 0, 0, croppedBitmap.width, croppedBitmap.height, scaleMatrix, true).also {
            if (it !== croppedBitmap) croppedBitmap.recycle()
        }
    } else {
        croppedBitmap
    }

    val outFile = File(targetDir, "kyc-${UUID.randomUUID()}.jpg")
    var quality = 85
    val baos = ByteArrayOutputStream()
    do {
        baos.reset()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        quality -= 10
    } while (baos.size() > 4 * 1024 * 1024 && quality >= 45)

    outFile.writeBytes(baos.toByteArray())
    finalBitmap.recycle()

    return KycCapturedMedia(filePath = outFile.absolutePath, sizeBytes = outFile.length())
}

private fun cropBitmapToDocumentFrame(
    bitmap: Bitmap,
    previewWidth: Int,
    previewHeight: Int
): Bitmap {
    val imgW = bitmap.width.toFloat()
    val imgH = bitmap.height.toFloat()
    if (imgW <= 1f || imgH <= 1f) return bitmap

    val (cropW, cropH) = if (previewWidth > 0 && previewHeight > 0) {
        val viewW = previewWidth.toFloat()
        val viewH = previewHeight.toFloat()
        val scale = max(viewW / imgW, viewH / imgH)
        val frameW = viewW * 0.86f
        val frameH = frameW / 1.586f
        (frameW / scale) to (frameH / scale)
    } else {
        val w = imgW * 0.86f
        w to (w / 1.586f)
    }

    val clampedW = cropW.toInt().coerceIn(1, bitmap.width)
    val clampedH = cropH.toInt().coerceIn(1, bitmap.height)
    val left = ((bitmap.width - clampedW) / 2).coerceIn(0, bitmap.width - clampedW)
    val top = ((bitmap.height - clampedH) / 2).coerceIn(0, bitmap.height - clampedH)

    return Bitmap.createBitmap(bitmap, left, top, clampedW, clampedH)
}
