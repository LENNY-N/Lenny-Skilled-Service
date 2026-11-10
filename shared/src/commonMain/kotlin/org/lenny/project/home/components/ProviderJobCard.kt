package org.lenny.project.home.components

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
        JobStatus.IN_PROGRESS -> "In Progress"
        JobStatus.CONFIRMED -> "Confirmed"
        JobStatus.SCHEDULED -> "Scheduled"
        JobStatus.COMPLETED -> "Completed"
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
                    text = "Customer: ${job.customerName}",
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
                        contentDescription = "Location",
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
                        contentDescription = "Time",
                        tint = secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${job.scheduledDate} · ${job.scheduledTime}",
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
                        text = "Agreed:",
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
                        text = "ETB",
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
                        text = "View Details",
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
