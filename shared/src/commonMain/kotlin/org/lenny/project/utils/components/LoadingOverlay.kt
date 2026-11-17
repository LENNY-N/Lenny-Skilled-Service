package org.lenny.project.utils.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.loading_generic
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.background
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

/**
 * Wrap screen or component content in a modal loading layer.
 * The scrim remains visible on platforms where the blur modifier is unsupported.
 * Supply a screen's loading state and a localized message; no ViewModel is required.
 */
@Composable
fun LoadingOverlay(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    message: String = stringResource(Res.string.loading_generic),
    blurRadius: Dp = 6.dp,
    scrimColor: Color = background.copy(alpha = 0.7f),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.clipToBounds(), propagateMinConstraints = true) {
        Box(
            modifier = if (isLoading) {
                Modifier.blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .clearAndSetSemantics { }
            } else Modifier,
            propagateMinConstraints = true,
            content = content
        )
        if (isLoading) {
            Box(
                modifier = Modifier.matchParentSize()
                    .background(scrimColor)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.padding(24.dp).widthIn(max = 300.dp)
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(20.dp),
                    color = surface,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(40.dp), color = primary, strokeWidth = 3.dp
                        )
                        Text(
                            text = message, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium, color = text, textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
