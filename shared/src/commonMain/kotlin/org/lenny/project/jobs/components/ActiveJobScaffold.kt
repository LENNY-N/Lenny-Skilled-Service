
package org.lenny.project.jobs.components

import lenny.shared.generated.resources.ui_duration_hours
import org.lenny.project.utils.formatDisplayDate
import org.lenny.project.utils.formatPreferredTime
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
import lenny.shared.generated.resources.jobs_in_progress_job
import lenny.shared.generated.resources.jobs_cancel_job
import lenny.shared.generated.resources.jobs_mark_completed
import lenny.shared.generated.resources.jobs_report_issue
import lenny.shared.generated.resources.jobs_view_full_info
import lenny.shared.generated.resources.jobs_under_review_info
import lenny.shared.generated.resources.jobs_waiting_confirmation_info
import lenny.shared.generated.resources.jobs_waiting_confirmation_provider_info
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
import lenny.shared.generated.resources.call_icon
import lenny.shared.generated.resources.location_icon
import lenny.shared.generated.resources.message_icon
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.calendar_icon
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.right_main_icon
import lenny.shared.generated.resources.jobs_reschedule_section_title
import lenny.shared.generated.resources.weekly_session_item_title
import lenny.shared.generated.resources.weekly_sessions_section_title
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobStatus
import org.lenny.project.home.components.ActiveJobCard
import org.lenny.project.home.components.IconText
import org.lenny.project.jobs.domain.model.BookingSession
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox

@Composable
fun ActiveJobScaffold(
    job: ActiveJob,
    onBack: () -> Unit,
    isCustomer: Boolean,
    onPrimaryAction: () -> Unit,
    topAppBar: String = if (isCustomer)
        stringResource(Res.string.jobs_customer_job_details) else stringResource(Res.string.jobs_in_progress_job),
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
    agreedPriceText: String? = null,

    // Optional photo, customer metadata, and quick actions
    personPhoto: Painter? = null,
    avatarContent: (@Composable () -> Unit)? = null,
    customerSubtitle: String = stringResource(Res.string.auth_customer),
    onCustomerClick: (() -> Unit)? = null,
    onCallCustomer: (() -> Unit)? = null,
    onOpenMap: (() -> Unit)? = null,
    onCompleteJob: (() -> Unit)? = null,
    onCancelJobClick: (() -> Unit)? = null,
    onViewFullInfo: (() -> Unit)? = null,
    onReportClick: (() -> Unit)? = null,
    statusLabelOverride: String? = null,
    isWaitingForConfirmation: Boolean = false,
    isUnderReview: Boolean = false,
    bottomBarContent: (@Composable () -> Unit)? = null,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    onMessage: (() -> Unit)? = null,
    sessions: List<BookingSession> = emptyList(),
    rescheduleContent: (@Composable () -> Unit)? = null,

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
        bottomBar = {
            if (onCompleteJob != null || onCancelJobClick != null) {
                Surface(color = background) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onCancelJobClick != null) {
                                OutlinedButton(
                                    onClick = onCancelJobClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, errorRed.copy(alpha = 0.4f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = errorRed
                                    )
                                ) {
                                    Text(
                                        text = stringResource(Res.string.jobs_cancel_job),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (onCompleteJob != null) {
                                Button(
                                    onClick = onCompleteJob,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = stringResource(Res.string.jobs_mark_completed),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (bottomBarContent != null) {
                bottomBarContent()
            }
        }
    ) { padding ->
        val listContent: @Composable () -> Unit = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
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
                    status = job.status,
                    statusLabelOverride = statusLabelOverride
                )
            }

            // Job progress timeline
            item {
                ActiveJobProgressCard(
                    status = job.status,
                    isCustomer = isCustomer,
                    providerName = job.provider.name,
                    isWaitingForConfirmation = isWaitingForConfirmation,
                    isUnderReview = isUnderReview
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
                    avatarContent = avatarContent,
                    onCardClick = onCustomerClick,
                    onCallClick = onCallCustomer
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
                    durationLabel = durationLabel,
                    agreedPriceText = agreedPriceText,
                    onViewFullInfo = onViewFullInfo
                )
            }

            if (sessions.size > 1) {
                item {
                    ActiveJobSectionTitle(
                        stringResource(Res.string.weekly_sessions_section_title, sessions.size)
                    )

                    Spacer(Modifier.height(6.dp))

                    BookingSessionsCard(sessions = sessions)
                }
            }

            if (rescheduleContent != null) {
                item {
                    ActiveJobSectionTitle(
                        stringResource(Res.string.jobs_reschedule_section_title)
                    )

                    Spacer(Modifier.height(6.dp))

                    rescheduleContent()
                }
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
                    landmark = landmark,
                    onMapClick = onOpenMap
                )
            }

            if (onMessage != null) {
                item {
                    TextButton(
                        onClick = onMessage,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.message_icon),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isCustomer) Res.string.jobs_message_provider
                                else Res.string.jobs_message_customer
                            ),
                            fontSize = 13.sp
                        )
                    }
                }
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

            if (onReportClick != null) {
                item {
                    OutlinedButton(
                        onClick = onReportClick,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = secondaryText)
                    ) {
                        Text(
                            text = stringResource(Res.string.jobs_report_issue),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

        if (onRefresh != null) {
            LennyPullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                listContent()
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                listContent()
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
    status: JobStatus,
    statusLabelOverride: String? = null
) {
    ActiveJobCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val categoryLabel = listOf(category, specialization)
                .filter { it.isNotBlank() }
                .map { localizedOptionLabel(it) }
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
                    text = statusLabelOverride ?: when (status) {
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
    providerName: String,
    isWaitingForConfirmation: Boolean = false,
    isUnderReview: Boolean = false
) {
    val labels = listOf(
        stringResource(Res.string.home_confirmed),
        stringResource(Res.string.home_in_progress),
        stringResource(Res.string.home_completed)
    )

    val currentIndex = when (status) {
        JobStatus.CONFIRMED, JobStatus.SCHEDULED -> 0
        JobStatus.IN_PROGRESS -> 1
        JobStatus.COMPLETED -> 2
    }

    ActiveJobCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            labels.forEachIndexed { index, label ->
                val isDone = index <= currentIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                    ) {
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxWidth(0.5f)
                                    .height(2.dp)
                                    .background(if (isDone) primary else border)
                            )
                        }
                        if (index < labels.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxWidth(0.5f)
                                    .height(2.dp)
                                    .background(if (index < currentIndex) primary else border)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (isDone) primary else softSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    painterResource(Res.drawable.right_main_icon),
                                    stringResource(Res.string.jobs_done),
                                    tint = surface,
                                    modifier = Modifier.size(11.dp)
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
                    }

                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (isDone) FontWeight.Medium else FontWeight.Normal,
                        color = if (isDone) primary else secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

            val statusMessage = when {
                isUnderReview ->
                    stringResource(Res.string.jobs_under_review_info)

                isWaitingForConfirmation ->
                    if (isCustomer)
                        stringResource(Res.string.jobs_waiting_confirmation_info)
                    else
                        stringResource(Res.string.jobs_waiting_confirmation_provider_info)

                status == JobStatus.CONFIRMED ->
                    if (isCustomer)
                        stringResource(Res.string.jobs_provider_value_will_confirm_schedule_arrival, providerName)
                    else
                        stringResource(Res.string.jobs_proposal_accepted_by_customer_ready_to_schedule_arrival)

                status == JobStatus.SCHEDULED ->
                    stringResource(Res.string.jobs_the_appointment_has_been_scheduled)

                status == JobStatus.IN_PROGRESS ->
                    stringResource(Res.string.jobs_service_is_currently_in_progress)

                else ->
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
    avatarContent: (@Composable () -> Unit)? = null,
    onCardClick: (() -> Unit)? = null,
    onCallClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onCardClick != null) it.clickable(onClick = onCardClick) else it },
        color = surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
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
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onCallClick != null) {
                Surface(
                    onClick = onCallClick,
                    color = tealTint,
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.call_icon),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
    durationLabel: String? = null,
    agreedPriceText: String? = null,
    onViewFullInfo: (() -> Unit)? = null
) {
    ActiveJobCard {
        if (issueDescription.isNotBlank() || onViewFullInfo != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.jobs_issue_description),
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                    if (onViewFullInfo != null) {
                        Text(
                            text = stringResource(Res.string.jobs_view_full_info),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                            modifier = Modifier.clickable(onClick = onViewFullInfo)
                        )
                    }
                }

                if (issueDescription.isNotBlank()) {
                    Text(
                        text = issueDescription,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = text
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActiveJobDetailTile(
                label = stringResource(Res.string.jobs_agreed_price),
                value = agreedPriceText?.takeIf { it.isNotBlank() }
                    ?: stringResource(Res.string.jobs_etb_value, job.agreedRate),
                highlighted = true,
                modifier = Modifier.weight(1f)
            )

            ActiveJobDetailTile(
                label = stringResource(Res.string.jobs_agreed_date),
                value = formatDisplayDate(job.scheduledDate),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActiveJobDetailTile(
                label = stringResource(Res.string.jobs_agreed_time),
                value = formatPreferredTime(job.scheduledTime),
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
    landmark: String = "",
    onMapClick: (() -> Unit)? = null
) {
    ActiveJobCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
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

            if (onMapClick != null) {
                Surface(
                    onClick = onMapClick,
                    color = primary,
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.main_location_icon),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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

@Composable
private fun BookingSessionsCard(
    sessions: List<BookingSession>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            sessions.forEachIndexed { index, session ->
                if (index > 0) {
                    HorizontalDivider(color = border)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.weekly_session_item_title, session.sessionNumber),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )
                        val dateText = formatDisplayDate(session.scheduledDateText)
                            .ifBlank { session.scheduledDateText }
                        val timeText = session.scheduledTimeRangeText
                        val scheduleLine = listOf(dateText, timeText)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        if (scheduleLine.isNotBlank()) {
                            Text(
                                text = scheduleLine,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                    }
                    if (session.status.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = primary.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = localizedOptionLabel(session.statusOptionLabel),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
