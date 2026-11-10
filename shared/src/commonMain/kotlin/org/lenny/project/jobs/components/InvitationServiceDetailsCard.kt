package org.lenny.project.jobs.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.lenny.project.home.JobDraft
import org.lenny.project.home.JobPhoto
import org.lenny.project.home.components.IconText
import org.lenny.project.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InvitationServiceDetailsCard(
    draft: JobDraft,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    photoPainter: (JobPhoto) -> DrawableResource? = { null },
    onPhotoClick: (JobPhoto) -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Service Details",
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
                IconText(
                    icon = Res.drawable.edit_icon,
                    text = "Edit",
                    fontSize = 11,
                    textColor = primary,
                    tint = primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onEdit)
                )
            }

            // Classification
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(softSurface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (draft.category.isNotBlank()) {
                        InvitationTag(draft.category)
                    }

                    draft.tags
                        .filterNot { it.equals(draft.category, ignoreCase = true) }
                        .forEach { tag ->
                            InvitationTag(tag)
                        }
                }

                Text(
                    text = draft.title.ifBlank { "Untitled Service" },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
            }

            // Description
            if (draft.description.isNotBlank()) {
                InvitationSectionLabel("DESCRIPTION")
                InvitationValueBox {
                    Text(
                        text = draft.description,
                        fontSize = 11.sp,
                        lineHeight = 17.sp,
                        color = text
                    )
                }
            }

            // Schedule
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.calendar_icon,
                    label = "Preferred Schedule",
                    value = "${draft.preferredDate} · ${draft.timeWindow}"
                )
            }

            // Urgency
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.time_icon,
                    label = "Urgency Level",
                    value = when (draft.urgency) {
                        "Normal" -> "Normal (24–48 hrs)"
                        "Urgent" -> "Urgent (< 24 hrs)"
                        else -> draft.urgency
                    }
                )
            }

            // Budget
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.cash_icon,
                    label = "Estimated Budget",
                    value = "ETB ${draft.budgetMin} – ${draft.budgetMax}",
                    detail = "Diagnostic & initial labor"
                )
            }

            // Service area
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.main_location_icon,
                    label = "Service Area",
                    value = draft.area
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    text = "Exact street address and contact details are kept private and only shared once booking agreement is reached.",
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    color = secondaryText
                )
            }

            if (draft.photos.isNotEmpty()) {
                InvitationAttachedMedia(
                    photos = draft.photos,
                    onPhotoClick = onPhotoClick,
                    photoPainter = photoPainter
                )
            }
        }
    }
}
