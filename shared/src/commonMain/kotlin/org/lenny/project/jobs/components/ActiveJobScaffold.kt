
package org.lenny.project.jobs.components

import lenny.shared.generated.resources.ui_duration_hours
import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_customer
import lenny.shared.generated.resources.home_completed
import lenny.shared.generated.resources.home_confirmed
import lenny.shared.generated.resources.home_in_progress
import lenny.shared.generated.resources.home_scheduled
import lenny.shared.generated.resources.jobs_agreed_date
import lenny.shared.generated.resources.jobs_agreed_price
import lenny.shared.generated.resources.jobs_agreed_service_details
import lenny.shared.generated.resources.jobs_agreed_time
import lenny.shared.generated.resources.jobs_customer
import lenny.shared.generated.resources.jobs_customer_job_details
import lenny.shared.generated.resources.jobs_direct_payment_upon_service_completion_no_upfront_deposit_required
import lenny.shared.generated.resources.jobs_done
import lenny.shared.generated.resources.jobs_duration
import lenny.shared.generated.resources.jobs_etb_value
import lenny.shared.generated.resources.jobs_expected_duration
import lenny.shared.generated.resources.jobs_issue_description
import lenny.shared.generated.resources.jobs_labor_covered_replacement_materials_will_be_discussed_with_customer_before
import lenny.shared.generated.resources.jobs_landmark_value
import lenny.shared.generated.resources.jobs_message_customer
import lenny.shared.generated.resources.jobs_message_provider
import lenny.shared.generated.resources.jobs_need_to_make_changes_cancel_job
import lenny.shared.generated.resources.jobs_proposal_accepted_by_customer_ready_to_schedule_arrival
import lenny.shared.generated.resources.jobs_provider_job_details
import lenny.shared.generated.resources.jobs_provider_value_will_confirm_schedule_arrival
import lenny.shared.generated.resources.jobs_scope_materials
import lenny.shared.generated.resources.jobs_service_is_currently_in_progress
import lenny.shared.generated.resources.jobs_service_location
import lenny.shared.generated.resources.jobs_service_provider
import lenny.shared.generated.resources.jobs_special_instructions
import lenny.shared.generated.resources.jobs_the_appointment_has_been_scheduled
import lenny.shared.generated.resources.jobs_the_service_has_been_completed
import lenny.shared.generated.resources.jobs_this_location_is_only_shared_between_you_and_the_confirmed_service_provider
import lenny.shared.generated.resources.jobs_unlocked
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.message_icon
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.right_main_icon
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobStatus
import org.lenny.project.home.components.ActiveJobCard
import org.lenny.project.home.components.IconText
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
fun ActiveJobScaffold(
    job: ActiveJob,
    onBack: () -> Unit,
    isCustomer: Boolean,
    onPrimaryAction: () -> Unit,
    topAppBar: String = if (isCustomer)
        stringResource(Res.string.jobs_customer_job_details) else stringResource(Res.string.jobs_provider_job_details),
    primaryLabel: String = if (isCustomer)
        stringResource(Res.string.jobs_message_provider) else stringResource(Res.string.jobs_message_customer),
    onCancelJob: () -> Unit = {},
    modifier: Modifier = Modifier,

    // Additional service details
    jobTitle: String = "Kitchen Sink Leak Repair",
    category: String = "Plumbing",
    specialization: String = "Leak Repair",
    issueDescription: String = "",
    conditions: String = "",
    landmark: String = "",
    generalArea: String = "",
    durationLabel: String? = null,

    // Optional photo and customer metadata
    personPhoto: Painter? = null,
    avatarContent: (@Composable () -> Unit)? = null,
    customerSubtitle: String = stringResource(Res.string.auth_customer),

    // Bottom navigation callback
    onBottomNavigation: (String) -> Unit = {}
) {
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = {
            TopBar(
                title = topAppBar,
                onBack = onBack
            )
        },
//        bottomBar = {
////            ActiveJobBottomBar(
////                isCustomer = isCustomer,
////                primaryLabel = primaryLabel,
////                onPrimaryAction = onPrimaryAction,
////                onCancelJob = onCancelJob,
////                onNavigate = onBottomNavigation
////            )
//        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 10.dp,
                bottom = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Job title and status
            item {
                ActiveJobTitleCard(
                    title = jobTitle,
                    category = category,
                    specialization = specialization,
                    status = job.status
                )
            }

            // Job progress timeline
            item {
                ActiveJobProgressCard(
                    status = job.status,
                    isCustomer = isCustomer,
                    providerName = job.provider.name
                )
            }

            // Service provider or customer
            item {
                ActiveJobSectionTitle(
                    if (isCustomer)
                        stringResource(Res.string.jobs_service_provider)
                    else stringResource(Res.string.jobs_customer)
                )

                Spacer(Modifier.height(6.dp))

                ActiveJobPersonCard(
                    name = if (isCustomer)
                        job.provider.name
                    else
                        job.customerName,
                    subtitle = if (isCustomer)
                        job.provider.trade
                    else
                        customerSubtitle,
                    photo = personPhoto,
                    avatarContent = avatarContent
                )
            }

            // Agreed service details
            item {
                ActiveJobSectionTitle(
                    stringResource(Res.string.jobs_agreed_service_details)
                )

                Spacer(Modifier.height(6.dp))

                AgreedServiceDetailsCard(
                    job = job,
                    isCustomer = isCustomer,
                    issueDescription = issueDescription,
                    conditions = conditions,
                    durationLabel = durationLabel
                )
            }

            // Service location
            item {
                ActiveJobSectionTitle(
                    stringResource(Res.string.jobs_service_location),
                    trailing = if (!isCustomer) stringResource(Res.string.jobs_unlocked) else null
                )

                Spacer(Modifier.height(6.dp))

                ActiveJobLocationCard(
                    address = job.address,
                    generalArea = generalArea,
                    landmark = landmark
                )
            }

            // Existing special instructions
            if (job.notes.isNotBlank()) {
                item {
                    ActiveJobSectionTitle(
                        stringResource(Res.string.jobs_special_instructions)
                    )

                    Spacer(Modifier.height(6.dp))

                    ActiveJobCard {
                        Text(
                            text = job.notes,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveJobCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun ActiveJobSectionTitle(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = secondaryText
        )

        if (trailing != null) {
            IconText(
                icon = Res.drawable.password_icon,
                text = trailing,
                tint = primary,
                textColor = primary,
                fontSize = 10
            )

        }
    }
}

@Composable
private fun ActiveJobTitleCard(
    title: String,
    category: String,
    specialization: String,
    status: JobStatus
) {
    ActiveJobCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val categoryLabel = listOf(category, specialization)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (categoryLabel.isNotBlank()) {
                Surface(
                    color = softSurface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = categoryLabel,
                        modifier = Modifier.padding(
                            horizontal = 9.dp,
                            vertical = 5.dp
                        ),
                        fontSize = 10.sp,
                        color = secondaryText
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Surface(
                color = tealTint,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = when (status) {
                        JobStatus.CONFIRMED -> stringResource(Res.string.home_confirmed)
                        JobStatus.SCHEDULED -> stringResource(Res.string.home_scheduled)
                        JobStatus.IN_PROGRESS -> stringResource(Res.string.home_in_progress)
                        JobStatus.COMPLETED -> stringResource(Res.string.home_completed)
                    },
                    modifier = Modifier.padding(
                        horizontal = 9.dp,
                        vertical = 5.dp
                    ),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )
            }
        }

        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = text,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun ActiveJobProgressCard(
    status: JobStatus,
    isCustomer: Boolean,
    providerName: String
) {
    val statuses = listOf(
        JobStatus.CONFIRMED,
        JobStatus.SCHEDULED,
        JobStatus.IN_PROGRESS,
        JobStatus.COMPLETED
    )

    val labels = listOf(
        stringResource(Res.string.home_confirmed),
        stringResource(Res.string.home_scheduled),
        stringResource(Res.string.home_in_progress),
        stringResource(Res.string.home_completed)
    )

    val currentIndex = statuses.indexOf(status)
        .coerceAtLeast(0)

    ActiveJobCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            labels.forEachIndexed { index, label ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (index <= currentIndex)
                                    primary
                                else softSurface
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (index <= currentIndex) {
                         Icon(
                             painterResource(Res.drawable.right_main_icon),
                             stringResource(Res.string.jobs_done),
                             tint =surface,
                             modifier = Modifier.size(10.dp)
                         )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        secondaryText.copy(alpha = 0.45f),
                                        CircleShape
                                    )
                            )
                        }
                    }

                    Text(
                        text = label,
                        fontSize = 9.sp,
                        color = if (index <= currentIndex)
                            primary else secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                if (index < labels.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier
                            .weight(0.3f)
                            .padding(top = 11.dp),
                        color = border
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(softSurface)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(
                    Res.drawable.info_icon
                ),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = primary
            )

            val statusMessage = when (status) {
                JobStatus.CONFIRMED ->
                    if (isCustomer)
                        stringResource(Res.string.jobs_provider_value_will_confirm_schedule_arrival, providerName)
                    else
                        stringResource(Res.string.jobs_proposal_accepted_by_customer_ready_to_schedule_arrival)

                JobStatus.SCHEDULED ->
                    stringResource(Res.string.jobs_the_appointment_has_been_scheduled)

                JobStatus.IN_PROGRESS ->
                    stringResource(Res.string.jobs_service_is_currently_in_progress)

                JobStatus.COMPLETED ->
                    stringResource(Res.string.jobs_the_service_has_been_completed)
            }

            Text(
                text = statusMessage,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = secondaryText
            )
        }
    }
}

@Composable
private fun ActiveJobPersonCard(
    name: String,
    subtitle: String,
    photo: Painter? = null,
    avatarContent: (@Composable () -> Unit)? = null
) {
    ActiveJobCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                if (avatarContent != null) {
                    avatarContent()
                } else if (photo != null) {
                    Image(
                        painter = photo,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = name.take(1).uppercase(),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun AgreedServiceDetailsCard(
    job: ActiveJob,
    isCustomer: Boolean,
    issueDescription: String,
    conditions: String,
    durationLabel: String? = null
) {
    ActiveJobCard {
        if (issueDescription.isNotBlank()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(Res.string.jobs_issue_description),
                    fontSize = 11.sp,
                    color = secondaryText
                )

                Text(
                    text = issueDescription,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = text
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActiveJobDetailTile(
                label = stringResource(Res.string.jobs_agreed_price),
                value = stringResource(Res.string.jobs_etb_value, job.agreedRate),
                highlighted = true,
                modifier = Modifier.weight(1f)
            )

            ActiveJobDetailTile(
                label = stringResource(Res.string.jobs_agreed_date),
                value = job.scheduledDate,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActiveJobDetailTile(
                label = stringResource(Res.string.jobs_agreed_time),
                value = job.scheduledTime,
                modifier = Modifier.weight(1f)
            )

            ActiveJobDetailTile(
                label = if (isCustomer)
                    stringResource(Res.string.jobs_expected_duration)
                else stringResource(Res.string.jobs_duration),
                value = durationLabel?.takeIf { it.isNotBlank() }
                    ?: pluralStringResource(Res.plurals.ui_duration_hours, job.estimatedHours, job.estimatedHours),
                modifier = Modifier.weight(1f)
            )
        }

        if (conditions.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(softSurface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(Res.string.jobs_scope_materials),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText
                )

                Text(
                    text = conditions,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = text
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isCustomer)
                        tealTint else softSurface
                )
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "ⓘ",
                fontSize = 15.sp,
                color = primary
            )

            Text(
                text = if (isCustomer)
                    stringResource(Res.string.jobs_direct_payment_upon_service_completion_no_upfront_deposit_required)
                else
                    stringResource(Res.string.jobs_labor_covered_replacement_materials_will_be_discussed_with_customer_before),
                fontSize = 10.sp,
                lineHeight = 15.sp,
                color = primary
            )
        }
    }
}

@Composable
private fun ActiveJobDetailTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(softSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = secondaryText
        )

        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) primary else text,
            maxLines = 2,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun ActiveJobLocationCard(
    address: String,
    generalArea: String = "",
    landmark: String = ""
) {
    ActiveJobCard {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(softSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        Res.drawable.main_location_icon
                    ),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = address,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                if (generalArea.isNotBlank() && generalArea != address) {
                    Text(
                        text = generalArea,
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }
            }
        }

        if (landmark.isNotBlank()) {
            Text(
                text = stringResource(Res.string.jobs_landmark_value, landmark),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(softSurface)
                    .padding(9.dp),
                fontSize = 10.sp,
                color = text
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top
        ) {
           Icon(
               painterResource(Res.drawable.password_icon),
               "",
               tint=secondaryText
           )
            Text(
                text = stringResource(Res.string.jobs_this_location_is_only_shared_between_you_and_the_confirmed_service_provider),
                fontSize = 10.sp,
                lineHeight = 15.sp,
                color = secondaryText
            )
        }
    }
}

@Composable
private fun ActiveJobBottomBar(
    isCustomer: Boolean,
    primaryLabel: String,
    onPrimaryAction: () -> Unit,
    onCancelJob: () -> Unit,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary
                )
            ) {
                Icon(
                    painter = painterResource(
                        Res.drawable.message_icon
                    ),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = primaryLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            TextButton(
                onClick = onCancelJob
            ) {
                Text(
                    text = stringResource(Res.string.jobs_need_to_make_changes_cancel_job),
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }

        HorizontalDivider(color = border)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "Home",
                "Jobs",
                "Profile"
            ).forEach { destination ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onNavigate(destination)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = when (destination) {
                            "Home" -> "⌂"
                            "Jobs" -> "▣"
                            else -> "♙"
                        },
                        fontSize = 18.sp,
                        color = if (destination == "Jobs")
                            primary else text
                    )

                    Text(
                        text = localizedOptionLabel(destination),
                        fontSize = 10.sp,
                        color = if (destination == "Jobs")
                            primary else secondaryText
                    )
                }
            }
        }
    }
}
