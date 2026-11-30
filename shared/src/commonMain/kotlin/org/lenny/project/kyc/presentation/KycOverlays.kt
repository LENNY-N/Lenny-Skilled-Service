package org.lenny.project.kyc.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Rectangular positioning guide for rear-camera identity document capture.
 */
@Composable
fun DocumentFrameOverlay(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val frameWidth = size.width * 0.86f
        val frameHeight = frameWidth / 1.586f // Standard ID-1 card aspect ratio
        val left = (size.width - frameWidth) / 2f
        val top = (size.height - frameHeight) / 2f
        val cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())

        drawRect(Color.Black.copy(alpha = 0.55f))
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameWidth, frameHeight),
            cornerRadius = cornerRadius,
            blendMode = BlendMode.Clear
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(left, top),
            size = Size(frameWidth, frameHeight),
            cornerRadius = cornerRadius,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}

/**
 * Oval positioning guide for front-camera selfie capture.
 * Border turns green when [isValid] is true, and red otherwise.
 */
@Composable
fun SelfieOvalOverlay(
    isValid: Boolean,
    modifier: Modifier = Modifier
) {
    val guideColor = if (isValid) Color(0xFF22C55E) else Color(0xFFEF4444)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val ovalWidth = size.width * 0.68f
        val ovalHeight = ovalWidth * 1.32f
        val left = (size.width - ovalWidth) / 2f
        val top = (size.height - ovalHeight) / 2f - size.height * 0.04f
        val rect = Rect(left, top, left + ovalWidth, top + ovalHeight)

        drawRect(Color.Black.copy(alpha = 0.55f))
        val path = Path().apply { addOval(rect) }
        drawPath(
            path = path,
            color = Color.Transparent,
            blendMode = BlendMode.Clear
        )
        drawOval(
            color = guideColor,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = 4.dp.toPx())
        )
    }
}
