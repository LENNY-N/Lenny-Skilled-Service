package org.lenny.project.home



import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.ai_icon_2
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.calendar_icon_2
import lenny.shared.generated.resources.camera_icon
import lenny.shared.generated.resources.electrician_icon
import lenny.shared.generated.resources.main_location_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.components.JobHeader
import org.lenny.project.home.components.JobIcon
import org.lenny.project.home.components.JobPhotoTile
import org.lenny.project.home.components.JobPostingFeeCard
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.home.components.ServiceChoiceButton
import org.lenny.project.home.components.ServiceDropdown
import org.lenny.project.home.components.ServiceFormCard
import org.lenny.project.home.components.ServiceFormLabel
import org.lenny.project.home.components.ServiceTags
import org.lenny.project.home.components.ServiceTextField
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
fun ServiceDetailsScreen(
    draft: JobDraft,
    onDraftChange: (JobDraft) -> Unit,
    onBack: () -> Unit,
    onFindProviders: () -> Unit,
    onPickPhoto: () -> Unit,
    onChangeArea: () -> Unit = {},
    isPostJob: Boolean = false,
    onPostJob: (() -> Unit)? = null,
    postingFee: Int = 100,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = {
            TopBar(
                title = "Describe the issue ",
                onBack = onBack
            )
        },
        bottomBar = {
            Surface(
                color = surface,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement =
                        Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(0.27f)
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, border),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            "Back",
                            fontSize = 12.sp,
                            color = text
                        )
                    }

                    JobPrimaryButton(
                        title = if (isPostJob) "Post Job" else "Find Providers →",
                        modifier = Modifier.weight(0.73f),
                        onClick = {
                            if (isPostJob) {
                                (onPostJob ?: onFindProviders)()
                            } else {
                                onFindProviders()
                            }
                        },
                        enabled = draft.title.isNotBlank() &&
                                draft.category.isNotBlank() &&
                                draft.description.isNotBlank()
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            ServiceFormLabel(
                title = "Service Details",
                subtitle = "Add the details verified technicians need to accurately scope and accept your request."
            )

            // 1. Classification
            ServiceFormCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "CLASSIFICATION",
                        modifier = Modifier.weight(1f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryText
                    )

                    if (draft.aiPrefilled) {
                        Surface(
                            color = tealTint,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically)
                            {
                                Icon(painter = painterResource(Res.drawable.ai_icon_2),"ai icon")
                                Spacer(modifier=Modifier.width(5.dp))
                                Text(
                                    "AI Prefilled",
                                    modifier = Modifier.padding(
                                        horizontal = 8.dp,
                                        vertical = 5.dp
                                    ),
                                    fontSize = 10.sp,
                                    color = primary
                                )
                            }

                        }
                    }
                }

                ServiceFormLabel("Request Title")

                ServiceTextField(
                    value = draft.title,
                    onValueChange = {
                        onDraftChange(
                            draft.copy(title = it)
                        )
                    },
                    placeholder = "Kitchen Sink Leak Repair",
                    hasTrailingIcon = true
                )

                ServiceFormLabel("Service Category")
//
//                ServiceDropdown(
//                    value = draft.category,
//                    options = listOf(
//                        "Plumbing",
//                        "Electrical",
//                        "Cleaning",
//                        "Appliances",
//                        "Painting",
//                        "Carpentry"
//                    ),
//                    onChange = {
//                        onDraftChange(
//                            draft.copy(
//                                category = it,
//                                tags = emptyList(),
//                                aiPrefilled = false
//                            )
//                        )
//                    }
//                )
//
//                ServiceTags(
//                    tags = draft.tags,
//                    onRemove = { tag ->
//                        onDraftChange(
//                            draft.copy(
//                                tags = draft.tags - tag
//                            )
//                        )
//                    },
//                    onAdd = { tag ->
//                        onDraftChange(
//                            draft.copy(
//                                tags = draft.tags + tag
//                            )
//                        )
//                    }
//                )
            }

            // 2. Description
            ServiceFormCard {
                ServiceFormLabel(
                    title = "Describe the service",
                    trailing = "${draft.description.length}/500"
                )

                ServiceTextField(
                    value = draft.description,
                    onValueChange = {
                        onDraftChange(
                            draft.copy(description = it)
                        )
                    },
                    multiline = true,
                    maxCharacters = 500,
                    placeholder = "Describe the service you need..."
                )

                Text(
                    "Clear problem context improves quote accuracy",
                    color = primary,
                    fontSize = 10.sp
                )
            }

            // 3. Schedule
            ServiceFormCard {
                ServiceFormLabel("WHEN DO YOU NEED IT?")

                ServiceFormLabel("Preferred Date")

                ServiceDropdown(
                    value = draft.preferredDate,
                    options = listOf(
                        "Today",
                        "Tomorrow",
                        "This Weekend",
                        "Next Week",
                        "Flexible"
                    ),
                    onChange = {
                        onDraftChange(
                            draft.copy(preferredDate = it)
                        )
                    }
                )

                ServiceFormLabel("Preferred Time Window")

                ServiceDropdown(
                    value = draft.timeWindow,
                    options = listOf(
                        "8:00 AM – 11:00 AM",
                        "11:00 AM – 2:00 PM",
                        "2:00 PM – 5:00 PM",
                        "5:00 PM – 8:00 PM",
                        "Flexible"
                    ),
                    onChange = {
                        onDraftChange(
                            draft.copy(timeWindow = it)
                        )
                    }
                )

                ServiceFormLabel("Urgency Level")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ServiceChoiceButton(
                        label = "Normal (Flexible)",
                        selected = draft.urgency == "Normal",
                        onClick = {
                            onDraftChange(
                                draft.copy(urgency = "Normal")
                            )
                        },
                        modifier = Modifier.weight(1f),
                        icon = Res.drawable.calendar_icon_2
                    )

                    ServiceChoiceButton(
                        label = "Urgent (< 24h)",
                        selected = draft.urgency == "Urgent",
                        onClick = {
                            onDraftChange(
                                draft.copy(urgency = "Urgent")
                            )
                        },
                        modifier = Modifier.weight(1f),
                        icon = Res.drawable.electrician_icon
                    )
                }
            }

            // 4. Budget
            ServiceFormCard {
                ServiceFormLabel(
                    title = "Expected Budget",
                    trailing = "Standard Rates"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ETB",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )

                    ServiceTextField(
                        value = draft.budgetMin,
                        onValueChange = {
                            if (it.all(Char::isDigit)) {
                                onDraftChange(
                                    draft.copy(budgetMin = it)
                                )
                            }
                        },
                        numeric = true,
                        modifier = Modifier.weight(1f),
                        placeholder = "Min"
                    )

                    Text(
                        "–",
                        color = secondaryText
                    )

                    ServiceTextField(
                        value = draft.budgetMax,
                        onValueChange = {
                            if (it.all(Char::isDigit)) {
                                onDraftChange(
                                    draft.copy(budgetMax = it)
                                )
                            }
                        },
                        numeric = true,
                        modifier = Modifier.weight(1f),
                        placeholder = "Max"
                    )
                }

                Text(
                    "This is your expected budget. The final price can be confirmed directly with the provider before commencement.",
                    fontSize = 10.sp,
                    color = secondaryText,
                    lineHeight = 15.sp
                )
            }

            // 5. Location
            ServiceFormCard {
                ServiceFormLabel("Service Area")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JobIcon(
                        Res.drawable.main_location_icon,
                        size = 18
                    )

                    Text(
                        text = draft.area,
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp,
                        color = text
                    )

                    TextButton(
                        onClick = onChangeArea,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            "Change",
                            fontSize = 11.sp,
                            color = primary
                        )
                    }
                }

                HorizontalDivider(color = border)

                Text(
                    "General area only. Specific street address and compound details are shared only after technician confirmation.",
                    fontSize = 10.sp,
                    color = secondaryText,
                    lineHeight = 15.sp
                )
            }

            // 6. Special instructions
            ServiceFormCard {
                ServiceFormLabel(
                    title = "Constraints or Special Instructions",
                    trailing = "Optional"
                )

                ServiceTextField(
                    value = draft.instructions,
                    onValueChange = {
                        onDraftChange(
                            draft.copy(instructions = it)
                        )
                    },
                    placeholder = "Available after 2:00 PM. Please bring necessary tools.",
                    multiline = true,
                    maxCharacters = 500
                )
            }

            ServiceFormCard {
                ServiceFormCard {
                    ServiceFormLabel(
                        title = "Photos / Attachments",
                        subtitle = "Helps plumbers bring proper fixtures",
                        trailing = "${draft.photos.size} of 4 uploaded"
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(
                            count = draft.photos.size,
                            key = { index -> draft.photos[index].id }
                        ) { index ->
                            val photo = draft.photos[index]

                            JobPhotoTile(
                                label = photo.label,
                                painter = photo.drawableResource,
                                onClick = {
                                    // Open image preview
                                },
                                onRemove = {
                                    onDraftChange(
                                        draft.copy(
                                            photos = draft.photos.filterNot {
                                                it.id == photo.id
                                            }
                                        )
                                    )
                                }
                            )
                        }

                        if (draft.photos.size < 4) {
                            item(key = "add_photo") {
                                JobPhotoTile(
                                    label = "Add Photo",
                                    onClick = onPickPhoto
                                )
                            }
                        }
                    }
                }
            }

            if (isPostJob) {
                JobPostingFeeCard(feeAmount = postingFee)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
