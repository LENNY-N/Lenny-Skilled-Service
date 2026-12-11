package org.lenny.project.support.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.support.domain.*
import org.lenny.project.theme.*
import org.lenny.project.utils.rememberRelativeTimeText

@Composable
fun supportStatusLabel(status: SupportRequestStatus): String = when (status) {
    SupportRequestStatus.OPEN -> stringResource(Res.string.support_status_open)
    SupportRequestStatus.IN_REVIEW -> stringResource(Res.string.support_status_in_review)
    SupportRequestStatus.RESOLVED -> stringResource(Res.string.support_status_resolved)
    SupportRequestStatus.CLOSED -> stringResource(Res.string.support_status_closed)
}

@Composable
fun supportTypeLabel(type: SupportRequestType): String = when (type) {
    SupportRequestType.SUPPORT -> stringResource(Res.string.support_type_general)
    SupportRequestType.BOOKING_DISPUTE -> stringResource(Res.string.support_type_booking)
}

@Composable
fun supportBookingStatusLabel(status: String): String = when (status.trim().uppercase()) {
    "CANCELLED", "CANCELED" -> stringResource(Res.string.marketplace_status_cancelled)
    "COMPLETED" -> stringResource(Res.string.home_completed)
    "CONFIRMED" -> stringResource(Res.string.home_confirmed)
    "SCHEDULED" -> stringResource(Res.string.home_scheduled)
    "IN_PROGRESS", "STARTED" -> stringResource(Res.string.home_in_progress)
    "COMPLETION_PENDING" -> stringResource(Res.string.jobs_waiting_for_confirmation)
    "UNDER_REVIEW" -> stringResource(Res.string.jobs_under_review)
    else -> stringResource(Res.string.support_booking_status_unavailable)
}

@Composable
fun supportFailureMessage(failure: SupportFailure): String = when (failure) {
    SupportFailure.NETWORK -> stringResource(Res.string.support_error_network)
    SupportFailure.UNAUTHENTICATED -> stringResource(Res.string.support_error_unauthenticated)
    SupportFailure.NOT_FOUND -> stringResource(Res.string.support_error_not_found)
    SupportFailure.FORBIDDEN -> stringResource(Res.string.support_error_forbidden)
    SupportFailure.VALIDATION -> stringResource(Res.string.support_error_validation)
    SupportFailure.SERVER, SupportFailure.INVALID_RESPONSE -> stringResource(Res.string.support_error_generic)
}

@Composable
fun SupportStatusChip(status: SupportRequestStatus, modifier: Modifier = Modifier) {
    val (backgroundColor, foregroundColor) = when (status) {
        SupportRequestStatus.OPEN -> tealTint to primaryDark
        SupportRequestStatus.IN_REVIEW -> tealTint to primary
        SupportRequestStatus.RESOLVED -> lightGreen to primaryDark
        SupportRequestStatus.CLOSED -> doubleSoftSurface to secondaryText
    }
    Surface(modifier = modifier, color = backgroundColor, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = supportStatusLabel(status),
            color = foregroundColor,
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
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surface),
        border = BorderStroke(1.dp, border)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = supportTypeLabel(request.type), color = primary, fontSize = 12.sp)
                SupportStatusChip(request.status)
            }
            Text(
                text = request.description,
                color = text,
                fontSize = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = updatedText, color = secondaryText, fontSize = 11.sp)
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
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = supportFailureMessage(failure), style = MaterialTheme.typography.bodyMedium, color = secondaryText)
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) { Text(stringResource(Res.string.support_retry)) }
    }
}
