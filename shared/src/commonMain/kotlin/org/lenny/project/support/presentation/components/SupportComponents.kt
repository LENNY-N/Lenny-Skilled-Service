package org.lenny.project.support.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlin.random.Random
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.support_badge_action_needed
import lenny.shared.generated.resources.support_badge_admin_replied
import lenny.shared.generated.resources.support_category_account
import lenny.shared.generated.resources.support_category_billing
import lenny.shared.generated.resources.support_category_booking
import lenny.shared.generated.resources.support_category_conduct
import lenny.shared.generated.resources.support_category_other
import lenny.shared.generated.resources.support_category_technical
import lenny.shared.generated.resources.support_detail_sender_admin
import lenny.shared.generated.resources.support_detail_sender_system
import lenny.shared.generated.resources.support_detail_sender_user
import lenny.shared.generated.resources.support_error_generic
import lenny.shared.generated.resources.support_error_network
import lenny.shared.generated.resources.support_error_not_found
import lenny.shared.generated.resources.support_error_unauthenticated
import lenny.shared.generated.resources.support_remove_attachment
import lenny.shared.generated.resources.support_retry
import lenny.shared.generated.resources.support_status_closed
import lenny.shared.generated.resources.support_status_in_review
import lenny.shared.generated.resources.support_status_needs_info
import lenny.shared.generated.resources.support_status_open
import lenny.shared.generated.resources.support_status_resolved
import lenny.shared.generated.resources.support_type_booking
import lenny.shared.generated.resources.support_type_general
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.support.domain.SupportAttachment
import org.lenny.project.support.domain.SupportAttachmentDraft
import org.lenny.project.support.domain.SupportCategory
import org.lenny.project.support.domain.SupportFailure
import org.lenny.project.support.domain.SupportMessage
import org.lenny.project.support.domain.SupportMessageSender
import org.lenny.project.support.domain.SupportRequestStatus
import org.lenny.project.support.domain.SupportRequestSummary
import org.lenny.project.support.domain.SupportRequestType
import org.lenny.project.theme.border
import org.lenny.project.theme.doubleSoftSurface
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.lightGreen
import org.lenny.project.theme.lightRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.primaryDark
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.starYellow
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.compressImageIfNeeded
import org.lenny.project.utils.rememberRelativeTimeText

@Composable
fun supportStatusLabel(status: SupportRequestStatus): String = when (status) {
    SupportRequestStatus.OPEN -> stringResource(Res.string.support_status_open)
    SupportRequestStatus.IN_REVIEW -> stringResource(Res.string.support_status_in_review)
    SupportRequestStatus.NEEDS_INFO -> stringResource(Res.string.support_status_needs_info)
    SupportRequestStatus.RESOLVED -> stringResource(Res.string.support_status_resolved)
    SupportRequestStatus.CLOSED -> stringResource(Res.string.support_status_closed)
}

@Composable
fun supportCategoryLabel(category: SupportCategory): String = when (category) {
    SupportCategory.ACCOUNT -> stringResource(Res.string.support_category_account)
    SupportCategory.BILLING_PAYMENTS -> stringResource(Res.string.support_category_billing)
    SupportCategory.BOOKING_ISSUE -> stringResource(Res.string.support_category_booking)
    SupportCategory.PROVIDER_CONDUCT -> stringResource(Res.string.support_category_conduct)
    SupportCategory.TECHNICAL -> stringResource(Res.string.support_category_technical)
    SupportCategory.OTHER -> stringResource(Res.string.support_category_other)
}

@Composable
fun supportTypeLabel(type: SupportRequestType): String = when (type) {
    SupportRequestType.GENERAL -> stringResource(Res.string.support_type_general)
    SupportRequestType.BOOKING -> stringResource(Res.string.support_type_booking)
}

@Composable
fun supportFailureMessage(failure: SupportFailure): String = when (failure) {
    SupportFailure.NETWORK -> stringResource(Res.string.support_error_network)
    SupportFailure.UNAUTHENTICATED -> stringResource(Res.string.support_error_unauthenticated)
    SupportFailure.NOT_FOUND -> stringResource(Res.string.support_error_not_found)
    SupportFailure.FORBIDDEN,
    SupportFailure.SERVER,
    SupportFailure.INVALID_RESPONSE,
    SupportFailure.VALIDATION -> stringResource(Res.string.support_error_generic)
}

@Composable
fun SupportStatusChip(
    status: SupportRequestStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor) = when (status) {
        SupportRequestStatus.OPEN -> tealTint to primaryDark
        SupportRequestStatus.IN_REVIEW -> tealTint to primary
        SupportRequestStatus.NEEDS_INFO -> lightRed to errorRed
        SupportRequestStatus.RESOLVED -> lightGreen to primaryDark
        SupportRequestStatus.CLOSED -> doubleSoftSurface to secondaryText
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = supportStatusLabel(status),
            color = fgColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SupportRequestCard(
    request: SupportRequestSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val updatedText = rememberRelativeTimeText(request.updatedAt.toString())
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (request.needsUserAction || request.status == SupportRequestStatus.NEEDS_INFO) {
                errorRed.copy(alpha = 0.45f)
            } else {
                border
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${request.referenceCode}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText
                    )
                    Surface(
                        color = softSurface,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = supportTypeLabel(request.type),
                            fontSize = 11.sp,
                            color = secondaryText,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                SupportStatusChip(status = request.status)
            }

            Text(
                text = request.subject,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (request.bookingTitle != null) {
                Text(
                    text = request.bookingTitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (request.descriptionPreview.isNotBlank()) {
                Text(
                    text = request.descriptionPreview,
                    fontSize = 13.sp,
                    color = secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (request.needsUserAction || request.status == SupportRequestStatus.NEEDS_INFO) {
                        Text(
                            text = stringResource(Res.string.support_badge_action_needed),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = errorRed
                        )
                    } else if (request.hasAdminResponse) {
                        Text(
                            text = stringResource(Res.string.support_badge_admin_replied),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = primary
                        )
                    }
                }
                Text(
                    text = updatedText,
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }
    }
}

@Composable
fun SupportStatusTracker(
    status: SupportRequestStatus,
    modifier: Modifier = Modifier
) {
    val activeStep = when (status) {
        SupportRequestStatus.OPEN -> 0
        SupportRequestStatus.IN_REVIEW -> 1
        SupportRequestStatus.NEEDS_INFO -> 2
        SupportRequestStatus.RESOLVED, SupportRequestStatus.CLOSED -> 3
    }
    val steps = listOf(
        SupportRequestStatus.OPEN,
        SupportRequestStatus.IN_REVIEW,
        SupportRequestStatus.NEEDS_INFO,
        SupportRequestStatus.RESOLVED
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, stepStatus ->
            val isCompleted = index <= activeStep
            val barColor = when {
                !isCompleted -> doubleSoftSurface
                stepStatus == SupportRequestStatus.NEEDS_INFO && status == SupportRequestStatus.NEEDS_INFO -> starYellow
                else -> primary
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
                Text(
                    text = supportStatusLabel(stepStatus),
                    fontSize = 10.sp,
                    fontWeight = if (index == activeStep) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (index == activeStep) text else secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SupportAttachmentDraftChip(
    attachment: SupportAttachmentDraft,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = softSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = attachment.fileName,
                fontSize = 12.sp,
                color = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Text(
                text = "✕",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = errorRed,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun SupportAttachmentRow(
    attachment: SupportAttachment,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = softSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = attachment.fileName,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (attachment.sizeBytes > 0L) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatFileSize(attachment.sizeBytes),
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }
    }
}

@Composable
fun SupportMessageCard(
    message: SupportMessage,
    modifier: Modifier = Modifier
) {
    val isAdmin = message.sender == SupportMessageSender.ADMIN
    val isSystem = message.sender == SupportMessageSender.SYSTEM
    val containerColor = when {
        isAdmin -> tealTint.copy(alpha = 0.55f)
        isSystem -> doubleSoftSurface
        else -> surface
    }
    val senderLabel = when (message.sender) {
        SupportMessageSender.ADMIN -> message.senderName?.takeIf { it.isNotBlank() }
            ?: stringResource(Res.string.support_detail_sender_admin)
        SupportMessageSender.USER -> stringResource(Res.string.support_detail_sender_user)
        SupportMessageSender.SYSTEM -> stringResource(Res.string.support_detail_sender_system)
    }
    val timeText = rememberRelativeTimeText(message.createdAt.toString())

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isAdmin) primary.copy(alpha = 0.25f) else border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = senderLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isAdmin) primaryDark else text
                )
                Text(
                    text = timeText,
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
            Text(
                text = message.body,
                fontSize = 14.sp,
                color = text,
                lineHeight = 20.sp
            )
            if (message.attachments.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.attachments.forEach { attachment ->
                        SupportAttachmentRow(attachment = attachment)
                    }
                }
            }
        }
    }
}

@Composable
fun SupportErrorState(
    failure: SupportFailure,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = supportFailureMessage(failure),
            style = MaterialTheme.typography.bodyMedium,
            color = secondaryText
        )
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = primary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(stringResource(Res.string.support_retry))
        }
    }
}

suspend fun readSupportAttachmentDraft(file: PlatformFile): SupportAttachmentDraft {
    val rawBytes = file.readBytes()
    val ext = file.name.substringAfterLast('.', "").lowercase()
    val rawMime = when (ext) {
        "png" -> "image/png"
        "heic", "heif" -> "image/heic"
        "webp" -> "image/webp"
        "pdf" -> "application/pdf"
        else -> "image/jpeg"
    }
    return if (rawMime.startsWith("image/")) {
        val compressed = compressImageIfNeeded(rawBytes, file.name, rawMime)
        SupportAttachmentDraft(
            id = Random.nextInt(1, Int.MAX_VALUE).toString(),
            fileName = compressed.fileName,
            mimeType = compressed.mimeType,
            bytes = compressed.bytes
        )
    } else {
        SupportAttachmentDraft(
            id = Random.nextInt(1, Int.MAX_VALUE).toString(),
            fileName = file.name,
            mimeType = rawMime,
            bytes = rawBytes
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024L
    if (kb < 1024L) return "$kb KB"
    val mb = kb / 1024.0
    val rounded = ((mb * 10.0).toInt() / 10.0)
    return "$rounded MB"
}
