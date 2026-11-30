package org.lenny.project.home.components

import androidx.compose.foundation.BorderStroke
import org.lenny.project.utils.formatScheduleSummary
import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_clock_icon
import lenny.shared.generated.resources.home_forward_icon
import lenny.shared.generated.resources.home_human_icon
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.carpenting_icon
import lenny.shared.generated.resources.cleaning_icon
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.electrician_icon
import lenny.shared.generated.resources.jobs_list_not_specified
import lenny.shared.generated.resources.jobs_service_provider
import lenny.shared.generated.resources.jobs_untitled_service
import lenny.shared.generated.resources.painting_icon
import lenny.shared.generated.resources.person_icon
import lenny.shared.generated.resources.plumbing_icon
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.tutor_icon
import lenny.shared.generated.resources.work_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.CustomerJob
import org.lenny.project.theme.border
import org.lenny.project.theme.lightGrey
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

@Composable
fun ActiveJobCard(
    job: CustomerJob,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        job.color != Color.Transparent -> job.color
        job.inProgress -> tealTint
        else -> softSurface
    }
    val statusColor = primary
    val (monthLabel, dayLabel, timeWindow) = rememberScheduleParts(job.schedule)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        border = BorderStroke(1.dp, border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top section: Date badge + Trade/Title + Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Date Badge
                Column(
                    modifier = Modifier
                        .size(width = 50.dp, height = 54.dp)
                        .background(color = softSurface, shape = RoundedCornerShape(12.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (monthLabel != null && dayLabel != null) {
                        Text(
                            text = monthLabel.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = statusColor,
                            lineHeight = 13.sp
                        )
                        Text(
                            text = dayLabel,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = text,
                            lineHeight = 22.sp
                        )
                    } else {
                        Icon(
                            painter = painterResource(Res.drawable.calendar_icon),
                            contentDescription = null,
                            tint = secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Middle + Top-Right Status
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (job.trade.isNotBlank()) {
                                Icon(
                                    painter = painterResource(tradeIconFor(job.trade)),
                                    contentDescription = null,
                                    tint = secondaryText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = job.trade,
                                    fontSize = 12.sp,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Swap between Option A and Option B below:
                        StatusLabelPill(
                            status = localizedOptionLabel(job.status),
                            backgroundColor = badgeColor,
                            textColor = statusColor
                        )
                    }

                    Text(
                        text = job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = border)

            // Bottom Footer: Provider + Time Window + Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.person_icon),
                        contentDescription = stringResource(Res.string.home_human_icon),
                        tint = secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = job.provider.ifBlank { stringResource(Res.string.jobs_service_provider) },
                        fontSize = 12.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(Res.drawable.time_icon),
                        contentDescription = stringResource(Res.string.home_clock_icon),
                        tint = secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = timeWindow.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
                        fontSize = 12.sp,
                        color = secondaryText,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(Res.drawable.dropdown_icon),
                        contentDescription = stringResource(Res.string.home_forward_icon),
                        tint = secondaryText,
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(270f)
                    )
                }
            }
        }
    }
}
@Composable
private fun StatusLabelPill(
    status: String,
    backgroundColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .background(color = backgroundColor, shape = RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

private data class ScheduleParts(
    val month: String?,
    val day: String?,
    val timeWindow: String
)

@Composable
private fun rememberScheduleParts(rawSchedule: String): ScheduleParts {
    val formatted = formatScheduleSummary(rawSchedule)
    val segments = formatted.split(" · ").map { it.trim() }.filter { it.isNotEmpty() }
    val dateSegment = segments.firstOrNull().orEmpty()
    val timeSegment = segments.drop(1).joinToString(" · ").ifBlank {
        if (segments.size == 1 && !dateSegment.matches(Regex("^[A-Za-z]{3}\\s+\\d{1,2}.*"))) dateSegment else ""
    }

    val dateMatch = Regex("^([A-Za-z]{3})\\s+(\\d{1,2})(?:,\\s*\\d{4})?$").matchEntire(dateSegment)
    return ScheduleParts(
        month = dateMatch?.groupValues?.get(1),
        day = dateMatch?.groupValues?.get(2)?.padStart(2, '0'),
        timeWindow = timeSegment
    )
}

private fun tradeIconFor(trade: String): DrawableResource = when {
    trade.contains("plumb", ignoreCase = true) -> Res.drawable.plumbing_icon
    trade.contains("electr", ignoreCase = true) -> Res.drawable.electrician_icon
    trade.contains("clean", ignoreCase = true) -> Res.drawable.cleaning_icon
    trade.contains("paint", ignoreCase = true) -> Res.drawable.painting_icon
    trade.contains("carpent", ignoreCase = true) -> Res.drawable.carpenting_icon
    trade.contains("tutor", ignoreCase = true) -> Res.drawable.tutor_icon
    else -> Res.drawable.work_icon
}

@Composable
private fun StatusLabelPlain(
    status: String
) {
    Text(
        text = status,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = primary,
        maxLines = 1
    )
}
//@Composable
//fun ActiveJobCard(
//    job: CustomerJob,
//    onClick: () -> Unit
//) {
//    val badgeColor = when {
//        job.color != Color.Transparent -> job.color
//        job.inProgress -> tealTint
//        else -> softSurface
//    }
//    JobCard(
//        modifier = Modifier.clickable(onClick = onClick)
//    ) {
//
//
//
//        Row(
//            modifier = Modifier.fillMaxWidth(),
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            Column(
//                modifier = Modifier.weight(1f),
//                verticalArrangement =
//                    Arrangement.spacedBy(5.dp)
//            ) {
//                Row(modifier = Modifier.fillMaxWidth(),
//                    horizontalArrangement = Arrangement.SpaceBetween,
//                    verticalAlignment = Alignment.CenterVertically) {
//                    Text(
//                        job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
//                        fontSize = 14.sp,
//                        color = text,
//                        fontWeight = FontWeight.SemiBold
//                    )
//                    Row(
//                        modifier = Modifier
//                            .background(color = badgeColor, RoundedCornerShape(50))
//                            .padding(horizontal = 8.dp),
//                        verticalAlignment = Alignment.CenterVertically,
//                        horizontalArrangement = Arrangement.Center
//                    ) {
//                        Text(
//                            text = localizedOptionLabel(job.status),
//                            fontSize = 8.sp,
//                            color = primary
//                        )
//
//                    }
//                }
//
//
//                Row(
//                    modifier = Modifier,
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    Icon(
//                        painter = painterResource(Res.drawable.person_icon),
//                        stringResource(Res.string.home_human_icon),
//                        tint = primary
//                    )
//                    Spacer(modifier = Modifier.width(5.dp))
//                    Text(
//                        job.provider.ifBlank { stringResource(Res.string.jobs_service_provider) },
//                        fontSize = 11.sp,
//                        color = secondaryText
//                    )
//                    if (job.trade.isNotBlank()) {
//                        Spacer(modifier = Modifier.width(5.dp))
//                        Row(
//                            modifier = Modifier.background(
//                                color = lightGrey,
//                                RoundedCornerShape(10.dp)
//                            ).padding(horizontal = 5.dp),
//                            verticalAlignment = Alignment.CenterVertically
//                        ) {
//                            Text(
//                                job.trade,
//                                fontSize = 8.sp,
//                                color = secondaryText
//                            )
//                        }
//                    }
//                }
//
//                Row(
//                    modifier = Modifier,
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    Icon(
//                        painter = painterResource(Res.drawable.time_icon),
//                        stringResource(Res.string.home_clock_icon),
//                        tint = secondaryText
//
//
//                    )
//                    Spacer(Modifier.width(5.dp))
//                    Text(
//                        formatScheduleSummary(job.schedule).ifBlank { stringResource(Res.string.jobs_list_not_specified) },
//                        fontSize = 11.sp,
//                        color = secondaryText
//                    )
//                }
//
//
//            }
//            Icon(
//                painter = painterResource(Res.drawable.dropdown_icon),
//                stringResource(Res.string.home_forward_icon),
//                modifier = Modifier.rotate(270f)
//            )
//        }
//    }
//}
