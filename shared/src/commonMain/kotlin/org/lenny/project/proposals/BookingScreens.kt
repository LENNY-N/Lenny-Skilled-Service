package org.lenny.project.proposals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.Proposal
import org.lenny.project.jobs.MarketplaceLoadState
import org.lenny.project.jobs.MarketplacePage
import org.lenny.project.jobs.components.BookingScheduleSkeleton
import org.lenny.project.jobs.components.ReceivedProposalsSkeleton
import org.lenny.project.jobs.components.requestSchedule
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.proposals.presentation.*
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.providers.components.displayName
import org.lenny.project.providers.components.mainCategoryLabel
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
/* Preserved imports for the full scheduling screen (commented out below):
import org.lenny.project.home.AppDatePickerDialog
import org.lenny.project.jobs.bookingDayLabel
import org.lenny.project.jobs.domain.model.ProviderBookingHours
import org.lenny.project.jobs.domain.model.bookingDateWeekday
import org.lenny.project.setup.components.TimePicker
*/

@Composable
internal fun ProposalSubmissionScreen(
    requestId: String,
    invitationId: String?,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    viewModel: JobProposalsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val handleSubmitted by rememberUpdatedState(onSubmitted)
    LaunchedEffect(requestId, invitationId, viewModel) {
        viewModel.onEvent(JobProposalsUiEvent.Load(requestId, JobsRole.PROVIDER, invitationId))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { if (it == JobProposalsEffect.Submitted) handleSubmitted() }
    }
    ProposalEligibilityDialog(state) { viewModel.onEvent(JobProposalsUiEvent.DismissEligibilityDialog) }
    ProposalSubmissionContent(state, viewModel::onEvent, onBack)
}

@Composable
internal fun ReviewSubmittedProposalScreen(
    requestId: String,
    invitationId: String?,
    onBack: () -> Unit,
    onWithdrawn: () -> Unit,
    viewModel: JobProposalsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val handleWithdrawn by rememberUpdatedState(onWithdrawn)
    LaunchedEffect(requestId, invitationId, viewModel) {
        viewModel.onEvent(JobProposalsUiEvent.Load(requestId, JobsRole.PROVIDER, invitationId))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { if (it == JobProposalsEffect.Withdrawn) handleWithdrawn() }
    }
    ProposalEligibilityDialog(state) { viewModel.onEvent(JobProposalsUiEvent.DismissEligibilityDialog) }
    ReviewProposalContent(state, viewModel::onEvent, onBack)
}

@Composable
internal fun BookingScheduleScreen(
    requestId: String,
    proposalId: String,
    onBack: () -> Unit,
    onBooked: (JobProposalsEffect.Booked) -> Unit,
    viewModel: JobProposalsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val handleBooked by rememberUpdatedState(onBooked)
    LaunchedEffect(requestId, viewModel) {
        viewModel.onEvent(JobProposalsUiEvent.Load(requestId, JobsRole.CUSTOMER))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { if (it is JobProposalsEffect.Booked) handleBooked(it) }
    }
    val proposal = state.proposals.firstOrNull { it.id == proposalId }
    val readyToConfirm = !state.isLoading && !state.loadFailed && proposal != null && proposal.canAccept

    Scaffold(
        modifier = Modifier.statusBarsPadding().imePadding(),
        containerColor = background,
        topBar = { TopBar(title = stringResource(Res.string.marketplace_confirm_booking), onBack = onBack) },
        bottomBar = {
            if (readyToConfirm) {
                Surface(color = surface, shadowElevation = 8.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.onEvent(JobProposalsUiEvent.Book(proposalId)) },
                            enabled = !state.isSubmitting,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = Color.White
                            )
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(Res.string.marketplace_confirming_booking),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Icon(
                                    painter = painterResource(Res.drawable.right_main_icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(Res.string.marketplace_confirm_booking),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                state.isLoading || state.loadFailed || proposal == null ->
                    MarketplaceLoadState(
                        loading = state.isLoading,
                        failed = state.loadFailed,
                        onRetry = { viewModel.onEvent(JobProposalsUiEvent.Refresh) },
                        loadingContent = { BookingScheduleSkeleton() }
                    )

                !proposal.canAccept -> BookingNoticeCard(
                    message = stringResource(Res.string.marketplace_request_unavailable),
                    isWarning = true
                )

                else -> {
                    Text(
                        text = stringResource(Res.string.marketplace_confirm_booking_subtitle),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = secondaryText
                    )

                    BookingSummaryCard(proposal = proposal)

                    ConfirmBookingDetailsCard(job = state.job, proposal = proposal)

                    BookingNoticeCard(
                        message = stringResource(Res.string.marketplace_booking_terms_notice),
                        isWarning = false
                    )

                    state.error?.let { error ->
                        BookingErrorBanner(error = error, detail = state.errorDetail)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmBookingDetailsCard(
    job: JobRequest?,
    proposal: Proposal
) {
    val scheduleText = if (job != null) requestSchedule(job) else ""
    val conditions = proposal.additionalConditions.trim()
    if (scheduleText.isBlank() && conditions.isBlank()) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (scheduleText.isNotBlank()) {
                Text(
                    text = stringResource(Res.string.marketplace_requested_schedule_label),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.calendar_icon_2),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = scheduleText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                }
            }

            if (scheduleText.isNotBlank() && conditions.isNotBlank()) {
                HorizontalDivider(color = border)
            }

            if (conditions.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.proposals_conditions),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryText
                    )
                    Text(
                        text = conditions,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = text
                    )
                }
            }
        }
    }
}

/* Previous "Schedule the service" UI preserved for future use:
@Composable
internal fun BookingScheduleScreen(
    requestId: String,
    proposalId: String,
    onBack: () -> Unit,
    onBooked: (JobProposalsEffect.Booked) -> Unit,
    viewModel: JobProposalsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectingDate by remember { mutableStateOf(false) }
    val handleBooked by rememberUpdatedState(onBooked)
    LaunchedEffect(requestId, viewModel) {
        viewModel.onEvent(JobProposalsUiEvent.Load(requestId, JobsRole.CUSTOMER))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { if (it is JobProposalsEffect.Booked) handleBooked(it) }
    }
    val proposal = state.proposals.firstOrNull { it.id == proposalId }
    if (selectingDate) AppDatePickerDialog(
        initialDate = state.date,
        onDateSelected = {
            viewModel.onEvent(JobProposalsUiEvent.DateChanged(it))
            selectingDate = false
        },
        onDismiss = { selectingDate = false }
    )

    val readyToSchedule = !state.isLoading && !state.loadFailed && proposal != null &&
        proposal.canAccept && proposal.provider.bookingHours.isNotEmpty()

    Scaffold(
        modifier = Modifier.statusBarsPadding().imePadding(),
        containerColor = background,
        topBar = { TopBar(title = stringResource(Res.string.marketplace_schedule_booking), onBack = onBack) },
        bottomBar = {
            if (readyToSchedule) {
                Surface(color = surface, shadowElevation = 8.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.onEvent(JobProposalsUiEvent.Book(proposalId)) },
                            enabled = !state.isSubmitting,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = Color.White
                            )
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(Res.string.marketplace_confirming_booking),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Icon(
                                    painter = painterResource(Res.drawable.right_main_icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(Res.string.marketplace_confirm_booking),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                state.isLoading || state.loadFailed || proposal == null ->
                    MarketplaceLoadState(
                        loading = state.isLoading,
                        failed = state.loadFailed,
                        onRetry = { viewModel.onEvent(JobProposalsUiEvent.Refresh) },
                        loadingContent = { BookingScheduleSkeleton() }
                    )

                !proposal.canAccept -> BookingNoticeCard(
                    message = stringResource(Res.string.marketplace_request_unavailable),
                    isWarning = true
                )

                else -> {
                    BookingSummaryCard(proposal = proposal)

                    ProviderHoursCard(
                        hours = proposal.provider.bookingHours,
                        selectedDate = state.date,
                        selectedStart = state.start,
                        selectedEnd = state.end,
                        enabled = !state.isSubmitting,
                        onSelectSlot = { slot ->
                            viewModel.onEvent(JobProposalsUiEvent.StartChanged(slot.startTime.take(5)))
                            viewModel.onEvent(JobProposalsUiEvent.EndChanged(slot.endTime.take(5)))
                        }
                    )

                    if (proposal.provider.bookingHours.isNotEmpty()) {
                        ScheduleSelectionCard(
                            state = state,
                            bookingHours = proposal.provider.bookingHours,
                            onSelectDate = { selectingDate = true },
                            onStartChanged = { viewModel.onEvent(JobProposalsUiEvent.StartChanged(it)) },
                            onEndChanged = { viewModel.onEvent(JobProposalsUiEvent.EndChanged(it)) }
                        )
                    }

                    state.error?.let { error ->
                        BookingErrorBanner(error = error, detail = state.errorDetail)
                    }
                }
            }
        }
    }
}
*/

@Composable
private fun BookingSummaryCard(proposal: Proposal) {
    val provider = proposal.provider
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(Res.string.marketplace_booking_summary),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(50.dp)) {
                    ProviderAvatar(
                        provider = provider,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(tealTint),
                        showInitial = true,
                        initialSize = 20.sp
                    )
                    if (provider.isVerified) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.right_main_icon),
                                contentDescription = stringResource(Res.string.jobs_verified_provider),
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = provider.displayName(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = provider.mainCategoryLabel(),
                        fontSize = 12.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
//                    Row(
//                        verticalAlignment = Alignment.CenterVertically,
//                        horizontalArrangement = Arrangement.spacedBy(4.dp)
//                    ) {
//                        Icon(
//                            painter = painterResource(Res.drawable.star_icon),
//                            contentDescription = null,
//                            tint = starYellow,
//                            modifier = Modifier.size(12.dp)
//                        )
//                        Text(
//                            text = pluralStringResource(
//                                Res.plurals.ui_rating_reviews_experience,
//                                provider.reviewCount,
//                                provider.rating,
//                                provider.reviewCount
//                            ),
//                            fontSize = 11.sp,
//                            color = secondaryText
//                        )
//                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tealTint
                ) {
                    Text(
                        text = if (proposal.weeklyOccurrences > 1) {
                            stringResource(Res.string.weekly_total_price_value, proposal.priceText)
                        } else {
                            stringResource(Res.string.marketplace_price, proposal.priceText)
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }

            if (proposal.jobTitle.isNotBlank() || proposal.expectedTimeline.isNotBlank() || proposal.weeklyOccurrences > 1) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = softSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (proposal.jobTitle.isNotBlank()) {
                            Text(
                                text = proposal.jobTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = text
                            )
                        }
                        if (proposal.weeklyOccurrences > 1) {
                            Text(
                                text = stringResource(
                                    Res.string.weekly_session_count_many,
                                    proposal.weeklyOccurrences
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primary
                            )
                        }
                        if (proposal.expectedTimeline.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.time_icon),
                                    contentDescription = null,
                                    tint = secondaryText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = proposal.expectedTimeline,
                                    fontSize = 12.sp,
                                    color = secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/*
@Composable
private fun ProviderHoursCard(
    hours: List<ProviderBookingHours>,
    selectedDate: String,
    selectedStart: String,
    selectedEnd: String,
    enabled: Boolean,
    onSelectSlot: (ProviderBookingHours) -> Unit
) {
    val selectedWeekday = remember(selectedDate) { bookingDateWeekday(selectedDate) }
    val sortedHours = remember(hours) {
        val dayOrder = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
        hours.sortedWith(compareBy({ dayOrder.indexOf(it.day.uppercase()).let { idx -> if (idx == -1) 99 else idx } }, { it.startTime }))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.marketplace_provider_hours),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = text
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = softSurface
                ) {
                    Text(
                        text = stringResource(Res.string.marketplace_booking_timezone),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText
                    )
                }
            }

            if (sortedHours.isEmpty()) {
                BookingNoticeCard(
                    message = stringResource(Res.string.marketplace_no_booking_hours),
                    isWarning = true
                )
            } else {
                Text(
                    text = stringResource(Res.string.marketplace_tap_slot_hint),
                    fontSize = 11.sp,
                    color = secondaryText,
                    lineHeight = 16.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sortedHours.forEach { range ->
                        val slotStart = range.startTime.take(5)
                        val slotEnd = range.endTime.take(5)
                        val isDayMatch = selectedWeekday != null && range.day.equals(selectedWeekday, ignoreCase = true)
                        val isTimeActive = selectedStart.isNotBlank() && selectedEnd.isNotBlank() &&
                            selectedStart >= slotStart && selectedEnd <= slotEnd
                        val isSelectedSlot = isDayMatch && isTimeActive
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isSelectedSlot -> tealTint
                                isDayMatch -> softSurface
                                else -> surface
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isSelectedSlot -> primary
                                    isDayMatch -> primary.copy(alpha = 0.4f)
                                    else -> border
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = enabled, role = Role.Button) { onSelectSlot(range) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bookingDayLabel(range.day),
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelectedSlot || isDayMatch) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelectedSlot) primary else text
                                )
                                Text(
                                    text = "$slotStart – $slotEnd",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelectedSlot) primary else secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleSelectionCard(
    state: JobProposalsUiState,
    bookingHours: List<ProviderBookingHours>,
    onSelectDate: () -> Unit,
    onStartChanged: (String) -> Unit,
    onEndChanged: (String) -> Unit
) {
    val selectedWeekday = remember(state.date) { bookingDateWeekday(state.date) }
    val matchingRanges = remember(selectedWeekday, bookingHours) {
        if (selectedWeekday == null) emptyList()
        else bookingHours.filter { it.day.equals(selectedWeekday, ignoreCase = true) }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(Res.string.marketplace_schedule_details),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryText
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.marketplace_booking_date_label),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = darkerSurface,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !state.isSubmitting, role = Role.Button, onClick = onSelectDate)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.calendar_icon_2),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.date.ifBlank { stringResource(Res.string.marketplace_select_booking_date) },
                            modifier = Modifier.weight(1f),
                            fontSize = 14.sp,
                            fontWeight = if (state.date.isBlank()) FontWeight.Normal else FontWeight.Medium,
                            color = if (state.date.isBlank()) secondaryText else text
                        )
                        Icon(
                            painter = painterResource(Res.drawable.dropdown_icon),
                            contentDescription = null,
                            tint = secondaryText,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                if (selectedWeekday != null) {
                    val dayName = bookingDayLabel(selectedWeekday)
                    if (matchingRanges.isNotEmpty()) {
                        val rangeText = matchingRanges.joinToString(", ") {
                            "${it.startTime.take(5)}–${it.endTime.take(5)}"
                        }
                        Text(
                            text = stringResource(Res.string.marketplace_day_available_hours, dayName, rangeText),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = primary
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.marketplace_day_unavailable, dayName),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = errorRed
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.marketplace_booking_start_label),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                    TimePicker(
                        value = state.start,
                        label = stringResource(Res.string.marketplace_select_time),
                        onChange = { onStartChanged(it.take(5)) },
                        enabled = !state.isSubmitting
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.marketplace_booking_end_label),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                    TimePicker(
                        value = state.end,
                        label = stringResource(Res.string.marketplace_select_time),
                        onChange = { onEndChanged(it.take(5)) },
                        enabled = !state.isSubmitting
                    )
                }
            }
        }
    }
}
*/

@Composable
private fun BookingNoticeCard(message: String, isWarning: Boolean) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isWarning) Color(0xFFFFF3E1) else softSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.info_icon),
                contentDescription = null,
                tint = if (isWarning) Color(0xFF8B621D) else primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = if (isWarning) Color(0xFF6B4B22) else text
            )
        }
    }
}

@Composable
private fun BookingErrorBanner(error: ProposalError, detail: String? = null) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = lightRed,
        border = BorderStroke(1.dp, errorRed.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(Res.drawable.info_icon),
                contentDescription = null,
                tint = errorRed,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = detail?.takeIf { it.isNotBlank() } ?: stringResource(proposalErrorRes(error)),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = errorRed
            )
        }
    }
}

private fun proposalErrorRes(error: ProposalError) = when (error) {
    ProposalError.INVALID_PROPOSAL -> Res.string.marketplace_invalid_proposal
    ProposalError.INVALID_WINDOW -> Res.string.marketplace_invalid_window
    ProposalError.CONFLICT -> Res.string.marketplace_booking_conflict
    ProposalError.PROVIDER_NOT_ELIGIBLE -> Res.string.marketplace_proposal_ineligible_body
    ProposalError.SUBMISSION_FAILED -> Res.string.marketplace_action_failed
}

@Composable
internal fun ProposalEligibilityDialog(state: JobProposalsUiState, onDismiss: () -> Unit) {
    if (state.error == ProposalError.PROVIDER_NOT_ELIGIBLE) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(Res.string.marketplace_proposal_ineligible_title)) },
            text = { Text(stringResource(Res.string.marketplace_proposal_ineligible_body)) },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.marketplace_invitation_ineligible_confirm))
                }
            }
        )
    }
}

@Composable
internal fun ProposalFeedback(state: JobProposalsUiState) {
    state.error?.let {
        if (it == ProposalError.PROVIDER_NOT_ELIGIBLE) return
        Text(
            stringResource(proposalErrorRes(it)),
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
internal fun WithJobProposals(
    requestId: String,
    onBack: () -> Unit,
    viewModel: JobProposalsViewModel = koinViewModel(),
    content: @Composable (JobProposalsUiState) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(requestId, viewModel) {
        viewModel.onEvent(JobProposalsUiEvent.Load(requestId, JobsRole.CUSTOMER))
    }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(JobProposalsUiEvent.Refresh)
    }
    if (state.isLoading || state.loadFailed || state.job == null) {
        MarketplacePage(stringResource(Res.string.marketplace_view_proposals), onBack) {
            MarketplaceLoadState(
                loading = state.isLoading,
                failed = state.loadFailed,
                onRetry = { viewModel.onEvent(JobProposalsUiEvent.Refresh) },
                loadingContent = { ReceivedProposalsSkeleton() }
            )
        }
    } else content(state)
}
