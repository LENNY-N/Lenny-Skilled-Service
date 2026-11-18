package org.lenny.project.home

import lenny.shared.generated.resources.home_kitchen_sink_leak_repair
import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_change
import lenny.shared.generated.resources.home_add_photo
import lenny.shared.generated.resources.home_add_the_details_verified_technicians_need_to_accurately_scope_and_accept_yo
import lenny.shared.generated.resources.home_ai_icon
import lenny.shared.generated.resources.home_ai_prefilled
import lenny.shared.generated.resources.home_available_after_2_00_pm_please_bring_necessary_tools
import lenny.shared.generated.resources.home_back
import lenny.shared.generated.resources.home_classification
import lenny.shared.generated.resources.home_clear_problem_context_improves_quote_accuracy
import lenny.shared.generated.resources.home_constraints_or_special_instructions
import lenny.shared.generated.resources.home_describe_the_issue_2
import lenny.shared.generated.resources.home_describe_the_service
import lenny.shared.generated.resources.home_describe_the_service_you_need
import lenny.shared.generated.resources.home_etb
import lenny.shared.generated.resources.home_expected_budget
import lenny.shared.generated.resources.home_find_providers
import lenny.shared.generated.resources.home_general_area_only_specific_street_address_and_compound_details_are_shared_o
import lenny.shared.generated.resources.home_helps_plumbers_bring_proper_fixtures
import lenny.shared.generated.resources.home_max
import lenny.shared.generated.resources.home_min
import lenny.shared.generated.resources.home_normal_flexible
import lenny.shared.generated.resources.home_optional
import lenny.shared.generated.resources.home_photos_attachments
import lenny.shared.generated.resources.home_post_job
import lenny.shared.generated.resources.home_preferred_date
import lenny.shared.generated.resources.home_preferred_time_window
import lenny.shared.generated.resources.home_request_title
import lenny.shared.generated.resources.home_service_area
import lenny.shared.generated.resources.home_service_category
import lenny.shared.generated.resources.home_service_details
import lenny.shared.generated.resources.home_standard_rates
import lenny.shared.generated.resources.home_this_is_your_expected_budget_the_final_price_can_be_confirmed_directly_with
import lenny.shared.generated.resources.home_urgency_level
import lenny.shared.generated.resources.home_urgent_24h
import lenny.shared.generated.resources.home_value_of_4_uploaded
import lenny.shared.generated.resources.home_when_do_you_need_it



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
                title = stringResource(Res.string.home_describe_the_issue_2),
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
                            stringResource(Res.string.home_back),
                            fontSize = 12.sp,
                            color = text
                        )
                    }

                    JobPrimaryButton(
                        title = if (isPostJob) stringResource(Res.string.home_post_job) else stringResource(Res.string.home_find_providers),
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
                title = stringResource(Res.string.home_service_details),
                subtitle = stringResource(Res.string.home_add_the_details_verified_technicians_need_to_accurately_scope_and_accept_yo)
            )

            // 1. Classification
            ServiceFormCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(Res.string.home_classification),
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
                                Icon(painter = painterResource(Res.drawable.ai_icon_2),stringResource(Res.string.home_ai_icon))
                                Spacer(modifier=Modifier.width(5.dp))
                                Text(
                                    stringResource(Res.string.home_ai_prefilled),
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

                ServiceFormLabel(stringResource(Res.string.home_request_title))

                ServiceTextField(
                    value = draft.title,
                    onValueChange = {
                        onDraftChange(
                            draft.copy(title = it)
                        )
                    },
                    placeholder = stringResource(Res.string.home_kitchen_sink_leak_repair),
                    hasTrailingIcon = true
                )

                ServiceFormLabel(stringResource(Res.string.home_service_category))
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
                    title = stringResource(Res.string.home_describe_the_service),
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
                    placeholder = stringResource(Res.string.home_describe_the_service_you_need)
                )

                Text(
                    stringResource(Res.string.home_clear_problem_context_improves_quote_accuracy),
                    color = primary,
                    fontSize = 10.sp
                )
            }

            // 3. Schedule
            ServiceFormCard {
                ServiceFormLabel(stringResource(Res.string.home_when_do_you_need_it))

                ServiceFormLabel(stringResource(Res.string.home_preferred_date))

                ServiceDropdown(
                    value = draft.preferredDate,
                    optionLabel = { localizedOptionLabel(it) },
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

                ServiceFormLabel(stringResource(Res.string.home_preferred_time_window))

                ServiceDropdown(
                    value = draft.timeWindow,
                    optionLabel = { localizedOptionLabel(it) },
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

                ServiceFormLabel(stringResource(Res.string.home_urgency_level))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ServiceChoiceButton(
                        label = stringResource(Res.string.home_normal_flexible),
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
                        label = stringResource(Res.string.home_urgent_24h),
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
                    title = stringResource(Res.string.home_expected_budget),
                    trailing = stringResource(Res.string.home_standard_rates)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(Res.string.home_etb),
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
                        placeholder = stringResource(Res.string.home_min)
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
                        placeholder = stringResource(Res.string.home_max)
                    )
                }

                Text(
                    stringResource(Res.string.home_this_is_your_expected_budget_the_final_price_can_be_confirmed_directly_with),
                    fontSize = 10.sp,
                    color = secondaryText,
                    lineHeight = 15.sp
                )
            }

            // 5. Location
            ServiceFormCard {
                ServiceFormLabel(stringResource(Res.string.home_service_area))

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
                            stringResource(Res.string.auth_change),
                            fontSize = 11.sp,
                            color = primary
                        )
                    }
                }

                HorizontalDivider(color = border)

                Text(
                    stringResource(Res.string.home_general_area_only_specific_street_address_and_compound_details_are_shared_o),
                    fontSize = 10.sp,
                    color = secondaryText,
                    lineHeight = 15.sp
                )
            }

            // 6. Special instructions
            ServiceFormCard {
                ServiceFormLabel(
                    title = stringResource(Res.string.home_constraints_or_special_instructions),
                    trailing = stringResource(Res.string.home_optional)
                )

                ServiceTextField(
                    value = draft.instructions,
                    onValueChange = {
                        onDraftChange(
                            draft.copy(instructions = it)
                        )
                    },
                    placeholder = stringResource(Res.string.home_available_after_2_00_pm_please_bring_necessary_tools),
                    multiline = true,
                    maxCharacters = 500
                )
            }

            ServiceFormCard {
                ServiceFormCard {
                    ServiceFormLabel(
                        title = stringResource(Res.string.home_photos_attachments),
                        subtitle = stringResource(Res.string.home_helps_plumbers_bring_proper_fixtures),
                        trailing = stringResource(Res.string.home_value_of_4_uploaded, draft.photos.size)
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
                                    label = stringResource(Res.string.home_add_photo),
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
