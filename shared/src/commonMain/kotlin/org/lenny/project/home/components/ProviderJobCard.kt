package org.lenny.project.home.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.customer_home_location_description
import lenny.shared.generated.resources.home_agreed
import lenny.shared.generated.resources.home_completed
import lenny.shared.generated.resources.home_confirmed
import lenny.shared.generated.resources.home_customer_value
import lenny.shared.generated.resources.home_etb
import lenny.shared.generated.resources.home_in_progress
import lenny.shared.generated.resources.home_scheduled
import lenny.shared.generated.resources.home_time
import lenny.shared.generated.resources.home_view_details
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.time_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobStatus
import org.lenny.project.theme.*
import org.lenny.project.utils.formatDisplayDate
import org.lenny.project.utils.formatPreferredTime

@Composable
fun ProviderJobCard(
    job: ActiveJob,
    onViewDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusBg = when (job.status) {
        JobStatus.IN_PROGRESS -> tealTint
        JobStatus.CONFIRMED, JobStatus.SCHEDULED -> Color(0xFFD8E3FB)
        JobStatus.COMPLETED -> Color(0xFFE2F7E8)
    }

    val statusText = when (job.status) {
        JobStatus.IN_PROGRESS -> primary
        JobStatus.CONFIRMED, JobStatus.SCHEDULED -> Color(0xFF545F73)
        JobStatus.COMPLETED -> Color(0xFF1E7E34)
    }

    val statusLabel = when (job.status) {
        JobStatus.IN_PROGRESS -> stringResource(Res.string.home_in_progress)
        JobStatus.CONFIRMED -> stringResource(Res.string.home_confirmed)
        JobStatus.SCHEDULED -> stringResource(Res.string.home_scheduled)
        JobStatus.COMPLETED -> stringResource(Res.string.home_completed)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onViewDetails() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Category tag and status badge row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = softSurface
                ) {
                    Text(
                        text = "${job.category} · ${job.tag}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF545F73),
                        letterSpacing = 0.4.sp
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusText,
                        letterSpacing = 0.4.sp
                    )
                }
            }

            // Job title and customer name
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = job.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = stringResource(Res.string.home_customer_value, job.customerName),
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }

            // Location and Date rows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.location_icon),
                        contentDescription = stringResource(Res.string.customer_home_location_description),
                        tint = secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = job.address,
                        fontSize = 13.sp,
                        color = secondaryText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.time_icon),
                        contentDescription = stringResource(Res.string.home_time),
                        tint = secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${formatDisplayDate(job.scheduledDate)} · ${formatPreferredTime(job.scheduledTime)}",
                        fontSize = 13.sp,
                        color = secondaryText
                    )
                }
            }

            HorizontalDivider(color = border, thickness = 1.dp)

            // Agreed price & View Details action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.home_agreed),
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                    Text(
                        text = "${job.agreedRate}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                    Text(
                        text = stringResource(Res.string.home_etb),
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.clickable { onViewDetails() }
                ) {
                    Text(
                        text = stringResource(Res.string.home_view_details),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        text = "→",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }
        }
    }
}
