package org.lenny.project.jobs.components

import org.lenny.project.utils.formatDisplayDate
import org.lenny.project.utils.formatPreferredTime
import org.lenny.project.utils.localizedOptionLabel
import org.lenny.project.utils.localizedServiceArea
import org.jetbrains.compose.resources.stringResource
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
                    text = stringResource(Res.string.home_service_details),
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
                IconText(
                    icon = Res.drawable.edit_icon,
                    text = stringResource(Res.string.jobs_edit),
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
                        InvitationTag(localizedOptionLabel(draft.category))
                    }

                    draft.tags
                        .filterNot { it.equals(draft.category, ignoreCase = true) }
                        .forEach { tag ->
                            InvitationTag(localizedOptionLabel(tag))
                        }
                }

                Text(
                    text = draft.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
            }

            // Description
            if (draft.description.isNotBlank()) {
                InvitationSectionLabel(stringResource(Res.string.jobs_description))
                InvitationValueBox {
                    Text(
                        text = draft.description,
                        fontSize = 11.sp,
                        lineHeight = 17.sp,
                        color = text
                    )
                }
            }

            if (draft.instructions.isNotBlank()) {
                InvitationSectionLabel(stringResource(Res.string.jobs_special_instructions))
                InvitationValueBox {
                    Text(draft.instructions, color = text, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }

            // Schedule
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.calendar_icon,
                    label = stringResource(Res.string.jobs_preferred_schedule),
                    value = "${formatDisplayDate(draft.preferredDate)} · ${formatPreferredTime(draft.timeWindow)}"
                )
            }

            // Urgency
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.time_icon,
                    label = stringResource(Res.string.home_urgency_level),
                    value = when (draft.urgency) {
                        "Normal" -> stringResource(Res.string.jobs_normal_24_48_hrs)
                        "Urgent" -> stringResource(Res.string.jobs_urgent_24_hrs)
                        else -> draft.urgency
                    }
                )
            }

            // Budget
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.cash_icon,
                    label = stringResource(Res.string.jobs_estimated_budget),
                    value = stringResource(Res.string.jobs_etb_value_value, draft.budgetMin, draft.budgetMax),
//                    detail = stringResource(Res.string.jobs_diagnostic_initial_labor)
                )
            }

            // Service area
            InvitationValueBox {
                InvitationDetailLine(
                    icon = Res.drawable.main_location_icon,
                    label = stringResource(Res.string.home_service_area),
                    value = localizedServiceArea(draft.area)
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    text = stringResource(Res.string.jobs_exact_street_address_and_contact_details_are_kept_private_and_only_shared_o),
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
