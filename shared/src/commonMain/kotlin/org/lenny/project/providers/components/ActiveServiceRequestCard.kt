package org.lenny.project.providers.components

import lenny.shared.generated.resources.providers_default_request_title
import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.providers_active_service_request
import lenny.shared.generated.resources.providers_edit_request
import lenny.shared.generated.resources.providers_plumbing_service_inquiry
import lenny.shared.generated.resources.providers_urgency_value
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusModifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.Image
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_icon
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.post_job_icon
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.work_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.JobDraft
import org.lenny.project.home.components.IconText
import org.lenny.project.theme.lightGrey
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveServiceRequestCard(
    draft: JobDraft,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))) {
        Box(
            modifier = Modifier.fillMaxWidth(0.01f).height(215.dp)
                .background(primary, RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
        ) {}
        Column(
            modifier = modifier
                .fillMaxWidth(0.99f)
                .clip(RoundedCornerShape(12.dp))
                .background(surface)
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(0.6f)) {
                    Text(
                        text = stringResource(Res.string.providers_active_service_request),
                        modifier = Modifier,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = draft.title.ifBlank {
                            stringResource(Res.string.providers_default_request_title)
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = text
                    )
                }
                Spacer(modifier = Modifier.weight(0.05f))



                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(lightGrey, RoundedCornerShape(30))
                        .clickable(onClick = onEdit)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .weight(0.35f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(
                            Res.drawable.edit_icon
                        ),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))

                    Text(
                        stringResource(Res.string.providers_edit_request),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = draft.description.ifBlank { stringResource(Res.string.providers_plumbing_service_inquiry) },
                fontSize = 12.sp,
                color = text
            )


            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.background(lightGrey, shape = RoundedCornerShape(35)).padding(horizontal = 5.dp)
            ) {

                Row(modifier = Modifier.background(Color.Transparent),
                    verticalAlignment = Alignment.CenterVertically) {

                    if (draft.category.isNotBlank()) {
                        IconText(
                            icon=draft.icon,
                            text = draft.category,
                            fontSize = 10,
                            fontWeight = FontWeight.SemiBold,
                            textColor = text,
                            tint = primary
                        )

                    }

//                    draft.tags.forEach { tag ->
//                        Text(
//                            text = tag,
//                            modifier = Modifier.padding(
//                                horizontal = 9.dp,
//                                vertical = 5.dp
//                            ),
//                            fontSize = 10.sp,
//                            color = text
//                        )
//                    }
                }



            }
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                modifier = Modifier.background(color = lightGrey, shape = RoundedCornerShape(35)).padding(horizontal = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                IconText(
                    icon = Res.drawable.time_icon,
                    text = stringResource(Res.string.providers_urgency_value, localizedOptionLabel(draft.urgency)),
                    fontSize = 10,
                    fontWeight = FontWeight.SemiBold,
                    textColor = text,
                    tint = primary
                )
//                Icon(
//                    painter = painterResource(
//                        Res.drawable.time_icon
//                    ),
//                    contentDescription = null,
//                    tint = primary,
//                    modifier = Modifier.size(14.dp)
//                )
//
//                Text(
//                    text = stringResource(Res.string.providers_urgency_value, localizedOptionLabel(draft.urgency)),
//                    fontSize = 11.sp,
//                    color = text
//                )
            }
        }
    }
}

