@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.lenny.project.kyc.platform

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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.lenny.project.kyc.domain.model.FacePoseMetrics
import org.lenny.project.kyc.domain.model.FaceValidationState
import org.lenny.project.kyc.domain.model.FaceValidationThresholds
import org.lenny.project.kyc.domain.model.KycCapturedMedia
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVAuthorizationStatusRestricted
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureDevicePosition
import platform.AVFoundation.AVCaptureDevicePositionBack
import platform.AVFoundation.AVCaptureDevicePositionFront
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInWideAngleCamera
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCapturePhoto
import platform.AVFoundation.AVCapturePhotoCaptureDelegateProtocol
import platform.AVFoundation.AVCapturePhotoOutput
import platform.AVFoundation.AVCapturePhotoSettings
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureSessionPresetPhoto
import platform.AVFoundation.AVCaptureVideoDataOutput
import platform.AVFoundation.AVCaptureVideoDataOutputSampleBufferDelegateProtocol
import platform.AVFoundation.AVCaptureVideoOrientationPortrait
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.defaultDeviceWithDeviceType
import platform.AVFoundation.fileDataRepresentation
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGRectZero
import platform.CoreGraphics.CGSizeMake
import platform.CoreMedia.CMSampleBufferGetImageBuffer
import platform.CoreMedia.CMSampleBufferRef
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.ImageIO.kCGImagePropertyOrientationUp
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImageView
import platform.UIKit.UIView
import platform.UIKit.UIViewContentMode
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.Vision.VNFaceObservation
import platform.Vision.VNDetectFaceRectanglesRequest
import platform.Vision.VNDetectFaceRectanglesRequestRevision3
import platform.Vision.VNImageRequestHandler
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create
import platform.posix.memcpy
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max

@Composable
actual fun KycDocumentCameraPreview(
    captureTrigger: Int,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier
) {
    IosCameraPermissionGate(modifier = modifier) {
        IosCameraHost(
            position = AVCaptureDevicePositionBack,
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
    IosCameraPermissionGate(modifier = modifier) {
        IosCameraHost(
            position = AVCaptureDevicePositionFront,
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
    val targetContentMode = if (fitContent) {
        UIViewContentMode.UIViewContentModeScaleAspectFit
    } else {
        UIViewContentMode.UIViewContentModeScaleAspectFill
    }
    UIKitView(
        factory = {
            UIImageView(frame = CGRectZero.readValue()).apply {
                contentMode = targetContentMode
                clipsToBounds = true
                backgroundColor = UIColor.blackColor
                image = UIImage.imageWithContentsOfFile(filePath)
            }
        },
        update = { imageView ->
            imageView.contentMode = targetContentMode
            imageView.image = UIImage.imageWithContentsOfFile(filePath)
        },
        modifier = modifier
    )
}

actual suspend fun readKycMediaBytes(filePath: String): ByteArray = withContext(Dispatchers.IO) {
    val data = NSData.dataWithContentsOfFile(filePath) ?: return@withContext ByteArray(0)
    val length = data.length.toInt()
    if (length <= 0) return@withContext ByteArray(0)
    ByteArray(length).apply {
        usePinned { pinned ->
            memcpy(pinned.addressOf(0), data.bytes, data.length)
        }
    }
}

actual suspend fun deleteKycMediaFile(filePath: String) {
    withContext(Dispatchers.IO) {
        NSFileManager.defaultManager.removeItemAtPath(filePath, error = null)
    }
}

@Composable
private fun IosCameraPermissionGate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var status by remember { mutableStateOf(AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) }

    LaunchedEffect(Unit) {
        if (status == AVAuthorizationStatusNotDetermined) {
            AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                dispatch_async(dispatch_get_main_queue()) {
                    status = if (granted) AVAuthorizationStatusAuthorized else AVAuthorizationStatusDenied
                }
            }
        }
    }

    when (status) {
        AVAuthorizationStatusAuthorized -> content()
        AVAuthorizationStatusDenied, AVAuthorizationStatusRestricted -> {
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
                    OutlinedButton(onClick = {
                        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString)
                        if (url != null) {
                            UIApplication.sharedApplication.openURL(url)
                        }
                    }) {
                        Text("Open App Settings", color = Color.White)
                    }
                }
            }
        }
        else -> {
            Box(
                modifier = modifier.background(Color(0xFF111315)).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(onClick = {
                    AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                        dispatch_async(dispatch_get_main_queue()) {
                            status = if (granted) AVAuthorizationStatusAuthorized else AVAuthorizationStatusDenied
                        }
                    }
                }) {
                    Text("Allow Camera")
                }
            }
        }
    }
}

private class KycCameraPreviewUIView(
    private val previewLayer: AVCaptureVideoPreviewLayer
) : UIView(frame = CGRectZero.readValue()) {
    init {
        backgroundColor = UIColor.blackColor
        layer.addSublayer(previewLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        previewLayer.frame = bounds
    }
}

@Composable
private fun IosCameraHost(
    position: AVCaptureDevicePosition,
    captureTrigger: Int,
    thresholds: FaceValidationThresholds?,
    onValidationChanged: ((FaceValidationState) -> Unit)?,
    onCaptured: (KycCapturedMedia) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnCaptured by rememberUpdatedState(onCaptured)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnValidation by rememberUpdatedState(onValidationChanged)
    val currentThresholds by rememberUpdatedState(thresholds)

    val session = remember { AVCaptureSession() }
    val photoOutput = remember { AVCapturePhotoOutput() }
    val previewLayer = remember {
        AVCaptureVideoPreviewLayer(session = session).apply {
            videoGravity = AVLayerVideoGravityResizeAspectFill
        }
    }
    val sessionQueue = remember { dispatch_queue_create("org.lenny.kyc.session", null) }
    val analysisQueue = remember { dispatch_queue_create("org.lenny.kyc.vision", null) }

    var lastHandledTrigger by remember { mutableStateOf(captureTrigger) }
    var lastPreviewWidth by remember { mutableStateOf(0.0) }
    var lastPreviewHeight by remember { mutableStateOf(0.0) }
    val cropToDocumentFrame = position == AVCaptureDevicePositionBack

    val photoDelegate = remember(cropToDocumentFrame) {
        object : NSObject(), AVCapturePhotoCaptureDelegateProtocol {
            override fun captureOutput(
                output: AVCapturePhotoOutput,
                didFinishProcessingPhoto: AVCapturePhoto,
                error: NSError?
            ) {
                if (error != null) {
                    dispatch_async(dispatch_get_main_queue()) {
                        currentOnError(error.localizedDescription)
                    }
                    return
                }
                val rawData = didFinishProcessingPhoto.fileDataRepresentation()
                if (rawData == null) {
                    dispatch_async(dispatch_get_main_queue()) {
                        currentOnError("Failed to read captured photo")
                    }
                    return
                }
                val compressed = compressIosPhoto(
                    rawData = rawData,
                    cropToDocumentFrame = cropToDocumentFrame,
                    previewWidth = lastPreviewWidth,
                    previewHeight = lastPreviewHeight
                )
                dispatch_async(dispatch_get_main_queue()) {
                    if (compressed != null) {
                        currentOnCaptured(compressed)
                    } else {
                        currentOnError("Failed to compress captured photo")
                    }
                }
            }
        }
    }

    val videoDelegate = remember(position) {
        if (position == AVCaptureDevicePositionFront) {
            var isAnalyzing = false
            object : NSObject(), AVCaptureVideoDataOutputSampleBufferDelegateProtocol {
                override fun captureOutput(
                    output: AVCaptureOutput,
                    didOutputSampleBuffer: CMSampleBufferRef?,
                    fromConnection: AVCaptureConnection
                ) {
                    if (isAnalyzing || didOutputSampleBuffer == null) return
                    val pixelBuffer = CMSampleBufferGetImageBuffer(didOutputSampleBuffer) ?: return
                    isAnalyzing = true
                    try {
                        val request = VNDetectFaceRectanglesRequest().apply {
                            revision = VNDetectFaceRectanglesRequestRevision3
                        }
                        val handler = VNImageRequestHandler(
                            cVPixelBuffer = pixelBuffer,
                            orientation = kCGImagePropertyOrientationUp,
                            options = emptyMap<Any?, Any?>()
                        )
                        handler.performRequests(listOf(request), error = null)
                        val faces = request.results?.filterIsInstance<VNFaceObservation>().orEmpty()
                        val state = evaluateVisionFaces(
                            faces = faces,
                            thresholds = currentThresholds ?: FaceValidationThresholds()
                        )
                        dispatch_async(dispatch_get_main_queue()) {
                            currentOnValidation?.invoke(state)
                        }
                    } catch (e: Exception) {
                        dispatch_async(dispatch_get_main_queue()) {
                            currentOnValidation?.invoke(FaceValidationState.Error(e.message))
                        }
                    } finally {
                        isAnalyzing = false
                    }
                }
            }
        } else {
            null
        }
    }

    DisposableEffect(position) {
        dispatch_async(sessionQueue) {
            session.beginConfiguration()
            session.sessionPreset = AVCaptureSessionPresetPhoto
            session.inputs.forEach { input ->
                (input as? platform.AVFoundation.AVCaptureInput)?.let { session.removeInput(it) }
            }
            session.outputs.forEach { output ->
                (output as? AVCaptureOutput)?.let { session.removeOutput(it) }
            }

            val device = AVCaptureDevice.defaultDeviceWithDeviceType(
                deviceType = AVCaptureDeviceTypeBuiltInWideAngleCamera,
                mediaType = AVMediaTypeVideo,
                position = position
            )
            if (device == null) {
                session.commitConfiguration()
                dispatch_async(dispatch_get_main_queue()) {
                    currentOnError("Camera device unavailable")
                }
                return@dispatch_async
            }

            val input = AVCaptureDeviceInput.deviceInputWithDevice(device, error = null)
            if (input == null || !session.canAddInput(input)) {
                session.commitConfiguration()
                dispatch_async(dispatch_get_main_queue()) {
                    currentOnError("Unable to attach camera input")
                }
                return@dispatch_async
            }
            session.addInput(input)

            if (session.canAddOutput(photoOutput)) {
                session.addOutput(photoOutput)
            }

            if (position == AVCaptureDevicePositionFront && videoDelegate != null) {
                val videoOutput = AVCaptureVideoDataOutput().apply {
                    alwaysDiscardsLateVideoFrames = true
                    setSampleBufferDelegate(videoDelegate, queue = analysisQueue)
                }
                if (session.canAddOutput(videoOutput)) {
                    session.addOutput(videoOutput)
                    videoOutput.connectionWithMediaType(AVMediaTypeVideo)?.let { conn ->
                        if (conn.isVideoOrientationSupported()) {
                            conn.videoOrientation = AVCaptureVideoOrientationPortrait
                        }
                        if (conn.isVideoMirroringSupported()) {
                            conn.videoMirrored = true
                        }
                    }
                }
            }

            session.commitConfiguration()
            session.startRunning()
        }

        onDispose {
            dispatch_async(sessionQueue) {
                if (session.running) {
                    session.stopRunning()
                }
            }
        }
    }

    LaunchedEffect(captureTrigger) {
        if (captureTrigger <= 0 || captureTrigger == lastHandledTrigger) return@LaunchedEffect
        lastHandledTrigger = captureTrigger
        previewLayer.bounds.useContents {
            lastPreviewWidth = size.width
            lastPreviewHeight = size.height
        }
        val settings = AVCapturePhotoSettings.photoSettings()
        photoOutput.capturePhotoWithSettings(settings, delegate = photoDelegate)
    }

    UIKitView(
        factory = { KycCameraPreviewUIView(previewLayer) },
        modifier = modifier.fillMaxSize()
    )
}

private fun evaluateVisionFaces(
    faces: List<VNFaceObservation>,
    thresholds: FaceValidationThresholds
): FaceValidationState {
    if (faces.isEmpty()) return FaceValidationState.NoFaceDetected
    if (faces.size > 1) return FaceValidationState.MultipleFacesDetected

    val face = faces.first()
    var widthRatio = 0f
    var centerX = 0.5f
    var centerY = 0.5f
    face.boundingBox.useContents {
        widthRatio = size.width.toFloat()
        centerX = (origin.x + size.width / 2.0).toFloat()
        // Vision origin is bottom-left; flip Y to match top-left UI coordinates.
        centerY = (1.0 - (origin.y + size.height / 2.0)).toFloat()
    }

    if (widthRatio < thresholds.minFaceWidthRatio) return FaceValidationState.TooFar
    if (widthRatio > thresholds.maxFaceWidthRatio) return FaceValidationState.TooClose

    if (abs(centerX - 0.5f) > thresholds.maxCenterOffsetX ||
        abs(centerY - 0.5f) > thresholds.maxCenterOffsetY
    ) {
        return FaceValidationState.OffCenter
    }

    val yawRad = face.yaw?.floatValue ?: 0f
    val rollRad = face.roll?.floatValue ?: 0f
    val pitchRad = face.pitch?.floatValue ?: 0f
    val yawDeg = yawRad * 180f / PI.toFloat()
    val pitchDeg = pitchRad * 180f / PI.toFloat()
    val pose = FacePoseMetrics(yawDegrees = yawDeg, pitchDegrees = pitchDeg)

    val maxYawRad = thresholds.maxYawDegrees * PI.toFloat() / 180f
    val maxRollRad = thresholds.maxRollDegrees * PI.toFloat() / 180f
    val maxPitchRad = thresholds.maxPitchDegrees * PI.toFloat() / 180f
    if (abs(yawRad) > maxYawRad || abs(rollRad) > maxRollRad || abs(pitchRad) > maxPitchRad) {
        return FaceValidationState.IncorrectOrientation(pose)
    }

    return FaceValidationState.Valid(pose)
}

private fun compressIosPhoto(
    rawData: NSData,
    cropToDocumentFrame: Boolean = false,
    previewWidth: Double = 0.0,
    previewHeight: Double = 0.0
): KycCapturedMedia? {
    val image = UIImage(data = rawData) ?: return null
    val cropped = if (cropToDocumentFrame) {
        cropIosImageToDocumentFrame(image, previewWidth, previewHeight)
    } else {
        image
    }
    val scaled = scaleImageIfNeeded(cropped, maxDim = 1600.0)
    var quality = 0.85
    var jpegData: NSData? = UIImageJPEGRepresentation(scaled, quality)
    while (jpegData != null && jpegData.length.toLong() > 4L * 1024 * 1024 && quality >= 0.45) {
        quality -= 0.1
        jpegData = UIImageJPEGRepresentation(scaled, quality)
    }
    val finalData = jpegData ?: return null
    val path = "${NSTemporaryDirectory()}kyc-${NSUUID().UUIDString}.jpg"
    if (!finalData.writeToFile(path, atomically = true)) return null
    return KycCapturedMedia(filePath = path, sizeBytes = finalData.length.toLong())
}

private fun cropIosImageToDocumentFrame(
    image: UIImage,
    previewWidth: Double,
    previewHeight: Double
): UIImage {
    var imgW = 0.0
    var imgH = 0.0
    image.size.useContents {
        imgW = this.width
        imgH = this.height
    }
    if (imgW <= 1.0 || imgH <= 1.0) return image

    val (rawCropW, rawCropH) = if (previewWidth > 0.0 && previewHeight > 0.0) {
        val scale = max(previewWidth / imgW, previewHeight / imgH)
        val frameW = previewWidth * 0.86
        val frameH = frameW / 1.586
        (frameW / scale) to (frameH / scale)
    } else {
        val w = imgW * 0.86
        w to (w / 1.586)
    }

    val cropW = rawCropW.coerceIn(1.0, imgW)
    val cropH = rawCropH.coerceIn(1.0, imgH)
    val cropLeft = ((imgW - cropW) / 2.0).coerceIn(0.0, imgW - cropW)
    val cropTop = ((imgH - cropH) / 2.0).coerceIn(0.0, imgH - cropH)

    UIGraphicsBeginImageContextWithOptions(CGSizeMake(cropW, cropH), false, 1.0)
    image.drawInRect(CGRectMake(-cropLeft, -cropTop, imgW, imgH))
    val cropped = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    return cropped ?: image
}

private fun scaleImageIfNeeded(image: UIImage, maxDim: Double): UIImage {
    var width = 0.0
    var height = 0.0
    image.size.useContents {
        width = this.width
        height = this.height
    }
    val longest = max(width, height)
    if (longest <= maxDim || longest <= 0.0) return image
    val ratio = maxDim / longest
    val targetSize = CGSizeMake(width * ratio, height * ratio)
    UIGraphicsBeginImageContextWithOptions(targetSize, false, 1.0)
    image.drawInRect(CGRectMake(0.0, 0.0, width * ratio, height * ratio))
    val resized = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    return resized ?: image
}
