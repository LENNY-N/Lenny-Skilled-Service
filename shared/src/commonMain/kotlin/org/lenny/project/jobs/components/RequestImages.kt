package org.lenny.project.jobs.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.SubcomposeAsyncImage
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.RequestAttachment
import org.lenny.project.jobs.presentation.RequestImageState
import org.lenny.project.theme.*
import org.lenny.project.utils.components.shimmer

@Composable
internal fun RequestImages(
    attachments: List<RequestAttachment>,
    images: Map<String, RequestImageState>,
    onLoadImage: (String) -> Unit,
    modifier: Modifier = Modifier,
    heading: String? = null
) {
    var preview by remember { mutableStateOf<RequestAttachment?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(heading ?: stringResource(Res.string.jobs_attached_media), color = secondaryText, style = MaterialTheme.typography.labelMedium)
            Text(stringResource(Res.string.jobs_tap_to_expand), color = primary, style = MaterialTheme.typography.labelSmall)
        }
        attachments.filter { it.contentType.startsWith("image/") }.forEach { attachment ->
            LaunchedEffect(attachment.id) { onLoadImage(attachment.id) }
            Surface(shape = RoundedCornerShape(16.dp), color = softSurface) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequestImage(images[attachment.id], attachment.filename,
                        Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = images[attachment.id]?.bytes != null) { preview = attachment },
                        ContentScale.Crop, { onLoadImage(attachment.id) })
                    Text(attachment.filename, color = secondaryText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    preview?.let { attachment ->
        Dialog(onDismissRequest = { preview = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = surface) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RequestImage(images[attachment.id], attachment.filename,
                        Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp),
                        ContentScale.Fit, { onLoadImage(attachment.id) })
                    TextButton(onClick = { preview = null }) { Text(stringResource(Res.string.request_close_preview)) }
                }
            }
        }
    }
}

@Composable
internal fun RequestImagesGrid(
    attachments: List<RequestAttachment>,
    images: Map<String, RequestImageState>,
    onLoadImage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val photoAttachments = attachments.filter { it.contentType.startsWith("image/") }
    if (photoAttachments.isEmpty()) return

    var preview by remember { mutableStateOf<RequestAttachment?>(null) }
    val heading = if (photoAttachments.size == 1) {
        stringResource(Res.string.jobs_photo)
    } else {
        stringResource(Res.string.request_photos_count, photoAttachments.size)
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(heading, color = secondaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        val visible = photoAttachments.take(3)
        val extraCount = photoAttachments.size - visible.size
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            visible.forEachIndexed { index, attachment ->
                LaunchedEffect(attachment.id) { onLoadImage(attachment.id) }
                val tileModifier = if (photoAttachments.size == 1) {
                    Modifier.fillMaxWidth().height(160.dp)
                } else {
                    Modifier.weight(1f).aspectRatio(1f)
                }
                Box(
                    modifier = tileModifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = images[attachment.id]?.bytes != null) { preview = attachment }
                ) {
                    RequestImage(
                        state = images[attachment.id],
                        label = attachment.filename,
                        modifier = Modifier.fillMaxSize(),
                        scale = ContentScale.Crop,
                        onRetry = { onLoadImage(attachment.id) }
                    )
                    if (index == visible.lastIndex && extraCount > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+$extraCount",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    preview?.let { attachment ->
        RequestImagePreviewDialog(attachment, images[attachment.id], onLoadImage) { preview = null }
    }
}

@Composable
private fun RequestImagePreviewDialog(
    attachment: RequestAttachment,
    state: RequestImageState?,
    onLoadImage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RequestImage(
                    state, attachment.filename,
                    Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp),
                    ContentScale.Fit, { onLoadImage(attachment.id) }
                )
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.request_close_preview)) }
            }
        }
    }
}

@Composable
private fun RequestImage(
    state: RequestImageState?, label: String, modifier: Modifier,
    scale: ContentScale, onRetry: () -> Unit
) {
    when {
        state == null || state.loading -> Box(modifier.shimmer())
        state.bytes != null -> SubcomposeAsyncImage(
            model = state.bytes, contentDescription = label, modifier = modifier, contentScale = scale,
            loading = { Box(Modifier.fillMaxSize().shimmer()) },
            error = { Text(stringResource(Res.string.request_photo_failed), color = secondaryText) }
        )
        else -> Column(modifier) {
            Text(stringResource(Res.string.request_photo_failed), color = secondaryText)
            TextButton(onClick = onRetry) { Text(stringResource(Res.string.jobs_list_retry)) }
        }
    }
}
