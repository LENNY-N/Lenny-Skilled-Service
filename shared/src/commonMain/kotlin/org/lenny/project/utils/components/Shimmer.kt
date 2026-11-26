package org.lenny.project.utils.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lenny.project.theme.LennyTheme

/**
 * Reusable Compose Multiplatform shimmer effect modifier for card skeletons and placeholders.
 * Defaults to theme-aware surface tones so skeletons adapt to light and dark themes.
 */
fun Modifier.shimmer(
    baseColor: Color = Color.Unspecified,
    highlightColor: Color = Color.Unspecified,
    durationMillis: Int = 1200
): Modifier = composed {
    val resolvedBase = if (baseColor != Color.Unspecified) {
        baseColor
    } else {
        LennyTheme.colors.lightGrey.copy(alpha = 0.55f)
    }
    val resolvedHighlight = if (highlightColor != Color.Unspecified) {
        highlightColor
    } else {
        LennyTheme.colors.secondaryText.copy(alpha = 0.22f)
    }

    val transition = rememberInfiniteTransition()
    val translateAnimation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = durationMillis,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        )
    )

    val brush = Brush.linearGradient(
        colors = listOf(
            resolvedBase,
            resolvedHighlight,
            resolvedBase
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnimation, y = translateAnimation)
    )

    background(brush)
}

/** Rectangular shimmer placeholder with configurable shape. */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    Box(modifier = modifier.clip(shape).shimmer())
}

/** Single-line text shimmer placeholder. */
@Composable
fun ShimmerLine(
    fraction: Float = 1f,
    height: Dp = 14.dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 4.dp
) {
    ShimmerBox(
        modifier = modifier.fillMaxWidth(fraction).height(height),
        shape = RoundedCornerShape(cornerRadius)
    )
}

/** Circular avatar or icon shimmer placeholder. */
@Composable
fun ShimmerCircle(
    size: Dp,
    modifier: Modifier = Modifier
) {
    ShimmerBox(
        modifier = modifier.size(size),
        shape = CircleShape
    )
}
