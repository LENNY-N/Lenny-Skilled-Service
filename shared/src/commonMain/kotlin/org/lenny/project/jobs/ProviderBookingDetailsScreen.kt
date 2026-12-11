package org.lenny.project.jobs

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.jobs_action_failed
import lenny.shared.generated.resources.jobs_cancel_confirm_message
import lenny.shared.generated.resources.jobs_cancel_job
import lenny.shared.generated.resources.jobs_cancel_reason_label
import lenny.shared.generated.resources.jobs_cancel_reason_placeholder
import lenny.shared.generated.resources.jobs_in_progress_job
import lenny.shared.generated.resources.jobs_list_back
import lenny.shared.generated.resources.jobs_list_missing
import lenny.shared.generated.resources.jobs_list_not_specified
import lenny.shared.generated.resources.jobs_rate_customer
import lenny.shared.generated.resources.jobs_rate_customer_subtitle
import lenny.shared.generated.resources.jobs_report_work_complete
import lenny.shared.generated.resources.jobs_start_work
import lenny.shared.generated.resources.jobs_under_review
import lenny.shared.generated.resources.jobs_waiting_for_confirmation
import lenny.shared.generated.resources.location_address_unavailable
import lenny.shared.generated.resources.location_pin_selected
import lenny.shared.generated.resources.request_keep_job
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.customers.components.CustomerAvatar
import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.customers.presentation.CustomerProfileUiEvent
import org.lenny.project.customers.presentation.ProviderCustomerViewModel
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobStatus
import org.lenny.project.home.Provider
import org.lenny.project.jobs.components.ActiveJobScaffold
import org.lenny.project.jobs.components.BookingFeedbackActionBar
import org.lenny.project.jobs.components.BookingFeedbackSheet
import org.lenny.project.jobs.components.BookingRescheduleCard
import org.lenny.project.jobs.components.BookingRescheduleSheet
import org.lenny.project.jobs.components.JobRequestDetailsSkeleton
import org.lenny.project.jobs.components.ReportIssueSheet
import org.lenny.project.jobs.components.requestBudget
import org.lenny.project.jobs.domain.model.BookingActionKind
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.customerDialerUrl
import org.lenny.project.jobs.domain.model.serviceLocationAddress
import org.lenny.project.jobs.domain.model.serviceLocationLink
import org.lenny.project.jobs.domain.model.serviceLocationMapsUrl
import org.lenny.project.jobs.domain.model.serviceLocationPin
import org.lenny.project.jobs.domain.model.serviceLocationWithLink
import org.lenny.project.jobs.presentation.JobsUiEvent
import org.lenny.project.jobs.presentation.JobsViewModel
import org.lenny.project.theme.background
import org.lenny.project.theme.secondaryText
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.components.LoadingOverlay
import org.lenny.project.utils.rememberBookingLinkLauncher

@Composable
fun ProviderBookingDetailsScreen(
    bookingId: String,
    viewModel: JobsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCustomerProfile: (String, String?) -> Unit = { _, _ -> },
    onViewFullInfo: (JobRequest) -> Unit = {},
    onMessageCustomer: ((String, String) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val job = state.jobs.firstOrNull { it.bookingId == bookingId || it.id == bookingId }
        ?: state.jobs.firstOrNull()

    when {
        state.isLoading || state.loadFailed || job == null -> {
            Scaffold(
                modifier = modifier.statusBarsPadding(),
                containerColor = background,
                topBar = { TopBar(stringResource(Res.string.jobs_in_progress_job), onBack) }
            ) { padding ->
                LennyPullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.onEvent(JobsUiEvent.Refresh) },
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) {
                    when {
                        state.isLoading -> JobRequestDetailsSkeleton(Modifier.fillMaxSize())
                        state.loadFailed -> Box(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            JobsLoadError(
                                onRetry = { viewModel.onEvent(JobsUiEvent.Retry) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(stringResource(Res.string.jobs_list_missing), color = secondaryText)
                            TextButton(onClick = onBack) { Text(stringResource(Res.string.jobs_list_back)) }
                        }
                    }
                }
            }
        }

        else -> {
            val customerTarget = CustomerProfileTarget(job.id, job.invitationId)
            val customerModel = koinViewModel<ProviderCustomerViewModel>(
                key = "booking-customer-${job.id}-${job.invitationId.orEmpty()}"
            )
            val localCustomerState by customerModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(customerModel, customerTarget) {
                customerModel.onEvent(CustomerProfileUiEvent.Load(customerTarget))
            }
            val sharedCustomerState = state.customers[customerTarget]
            val customerState = when {
                localCustomerState.photo != null -> localCustomerState
                sharedCustomerState?.photo != null -> sharedCustomerState
                localCustomerState.profile != null -> localCustomerState
                sharedCustomerState != null -> sharedCustomerState
                else -> localCustomerState
            }

            val launch = rememberBookingLinkLauncher()
            val rawAddress = job.exactLocation.orEmpty()
            val location = serviceLocationWithLink(
                serviceLocationAddress(rawAddress),
                job.locationUrl ?: serviceLocationLink(rawAddress).orEmpty()
            )
            val pin = serviceLocationPin(location)
            val streetAddress = serviceLocationAddress(location)
            val generalArea = customerState.profile?.generalArea?.takeIf { it.isNotBlank() } ?: job.location
            val displayAddress = streetAddress.ifBlank {
                if (pin != null) stringResource(Res.string.location_pin_selected, pin.coordinates)
                else generalArea.ifBlank { stringResource(Res.string.location_address_unavailable) }
            }
            val mapsUrl = serviceLocationMapsUrl(location, generalArea, directions = false)
            val phoneUrl = customerDialerUrl(job.customerPhone)

            val customerName = customerState.profile?.fullName?.takeIf { it.isNotBlank() }
                ?: job.customerName.ifBlank { stringResource(Res.string.jobs_list_not_specified) }
            val customerSubtitle = job.customerPhone?.takeIf { it.isNotBlank() }
                ?: generalArea.ifBlank { stringResource(Res.string.jobs_list_not_specified) }

            var showCancelDialog by remember(job.id) { mutableStateOf(false) }
            var cancelReason by remember(job.id) { mutableStateOf("") }

            val activeJob = job.toActiveJob(
                customerName = customerName,
                address = displayAddress
            )
            val resolvedBookingId = job.bookingId ?: bookingId
            val startAction = job.availableActions.firstOrNull { it.kind == BookingActionKind.START }
            val reportCompleteAction = job.availableActions.firstOrNull { it.kind == BookingActionKind.REPORT_COMPLETE }
            val cancelAction = job.availableActions.firstOrNull { it.kind == BookingActionKind.CANCEL }
            val isTerminal = activeJob.status == JobStatus.COMPLETED ||
                job.status.uppercase() in setOf("CANCELLED", "CANCELED")
            val isWaitingForConfirmation = job.status.uppercase() == "COMPLETION_PENDING"
            val isUnderReview = job.status.uppercase() == "UNDER_REVIEW"
            val canCancel = if (job.availableActions.isNotEmpty()) {
                cancelAction != null
            } else {
                !isTerminal && !isWaitingForConfirmation && !isUnderReview
            }
            val statusLabelOverride = when {
                isWaitingForConfirmation -> stringResource(Res.string.jobs_waiting_for_confirmation)
                isUnderReview -> stringResource(Res.string.jobs_under_review)
                else -> null
            }

            if (showCancelDialog) {
                AlertDialog(
                    onDismissRequest = { showCancelDialog = false },
                    title = { Text(stringResource(Res.string.jobs_cancel_job)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(Res.string.jobs_cancel_confirm_message))
                            OutlinedTextField(
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                value = cancelReason,
                                onValueChange = { cancelReason = it },
                                label = { Text(stringResource(Res.string.jobs_cancel_reason_label)) },
                                placeholder = { Text(stringResource(Res.string.jobs_cancel_reason_placeholder)) },
                                singleLine = false,
                                maxLines = 3,
                                enabled = !state.isUpdating,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showCancelDialog = false
                                viewModel.onEvent(
                                    JobsUiEvent.CancelBooking(
                                        bookingId = resolvedBookingId,
                                        reason = cancelReason,
                                        actionPath = cancelAction?.path
                                    )
                                )
                            },
                            enabled = !state.isUpdating
                        ) {
                            Text(
                                stringResource(Res.string.jobs_cancel_job),
                                color = org.lenny.project.theme.errorRed
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showCancelDialog = false },
                            enabled = !state.isUpdating
                        ) {
                            Text(stringResource(Res.string.request_keep_job))
                        }
                    }
                )
            }

            BookingFeedbackSheet(
                title = stringResource(Res.string.jobs_rate_customer),
                subtitle = stringResource(Res.string.jobs_rate_customer_subtitle),
                state = state.customerFeedback,
                onRatingSelected = { viewModel.onEvent(JobsUiEvent.SelectCustomerRating(it)) },
                onCommentChanged = { viewModel.onEvent(JobsUiEvent.UpdateCustomerFeedbackComment(it)) },
                onSubmit = { viewModel.onEvent(JobsUiEvent.SubmitCustomerFeedback(resolvedBookingId)) },
                onDismiss = { viewModel.onEvent(JobsUiEvent.DismissCustomerFeedback) }
            )

            ReportIssueSheet(
                state = state.report,
                onCategorySelected = { viewModel.onEvent(JobsUiEvent.SelectReportCategory(it)) },
                onDescriptionChanged = { viewModel.onEvent(JobsUiEvent.UpdateReportDescription(it)) },
                onSubmit = {
                    viewModel.onEvent(
                        JobsUiEvent.SubmitReport(
                            bookingId = resolvedBookingId,
                            reportedAccountId = job.customerId
                        )
                    )
                },
                onDismiss = { viewModel.onEvent(JobsUiEvent.DismissReport) },
                onDismissConfirmation = { viewModel.onEvent(JobsUiEvent.DismissReportConfirmation) }
            )

            BookingRescheduleSheet(
                state = state.reschedule,
                onDateChanged = { viewModel.onEvent(JobsUiEvent.UpdateRescheduleDate(it)) },
                onTimeChanged = { viewModel.onEvent(JobsUiEvent.UpdateRescheduleTime(it)) },
                onReasonChanged = { viewModel.onEvent(JobsUiEvent.UpdateRescheduleReason(it)) },
                onSubmit = { viewModel.onEvent(JobsUiEvent.SubmitReschedule(resolvedBookingId)) },
                onDismiss = { viewModel.onEvent(JobsUiEvent.DismissReschedule) },
                sessionCount = job.sessions.size
            )

            LoadingOverlay(
                isLoading = state.isUpdating,
                modifier = modifier
            ) {
                ActiveJobScaffold(
                    job = activeJob,
                    onBack = onBack,
                    isCustomer = false,
                    onPrimaryAction = {},
                    onMessage = onMessageCustomer?.takeIf {
                        resolvedBookingId.isNotBlank() && (job.bookingId == bookingId || job.id == bookingId)
                    }?.let { message ->
                        { message(resolvedBookingId, customerName) }
                    },
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.onEvent(JobsUiEvent.Refresh) },
                    topAppBar = stringResource(Res.string.jobs_in_progress_job),
                    jobTitle = job.title.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
                    category = job.category,
                    specialization = job.services.joinToString(", "),
                    issueDescription = job.description,
                    generalArea = generalArea,
                    agreedPriceText = requestBudget(job),
                    statusLabelOverride = statusLabelOverride,
                    isWaitingForConfirmation = isWaitingForConfirmation,
                    isUnderReview = isUnderReview,
                    avatarContent = { CustomerAvatar(customerState, customerName, 50.dp) },
                    customerSubtitle = customerSubtitle,
                    onCustomerClick = { onCustomerProfile(job.id, job.invitationId) },
                    onCallCustomer = phoneUrl?.let { url -> { launch(url) } },
                    onOpenMap = mapsUrl?.let { url -> { launch(url) } },
                    onReportClick = { viewModel.onEvent(JobsUiEvent.OpenReport) },
                    sessions = job.sessions,
                    rescheduleContent = if (job.reschedule != null || job.canProposeReschedule) {
                        {
                            BookingRescheduleCard(
                                reschedule = job.reschedule,
                                canProposeReschedule = job.canProposeReschedule,
                                isBusy = state.isUpdating || state.reschedule.isSubmitting,
                                onProposeClick = {
                                    viewModel.onEvent(
                                        JobsUiEvent.OpenReschedule(
                                            initialDate = job.preferredDate,
                                            initialTime = job.timeWindow
                                        )
                                    )
                                },
                                onRespond = { rescheduleId, decision ->
                                    viewModel.onEvent(
                                        JobsUiEvent.RespondToReschedule(
                                            bookingId = resolvedBookingId,
                                            rescheduleId = rescheduleId,
                                            decision = decision
                                        )
                                    )
                                },
                                sessionCount = job.sessions.size
                            )
                        }
                    } else null,
                    bottomBarContent = when {
                        canCancel || startAction != null || reportCompleteAction != null || state.updateFailed -> {
                            {
                                Surface(color = background) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                                    ) {
                                        HorizontalDivider(color = org.lenny.project.theme.border)
                                        if (state.updateFailed) {
                                            Text(
                                                text = stringResource(Res.string.jobs_action_failed),
                                                color = MaterialTheme.colorScheme.error,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (canCancel) {
                                                OutlinedButton(
                                                    onClick = { showCancelDialog = true },
                                                    enabled = !state.isUpdating,
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        org.lenny.project.theme.errorRed.copy(alpha = 0.4f)
                                                    ),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        contentColor = org.lenny.project.theme.errorRed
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
                                            if (startAction != null || reportCompleteAction != null) {
                                                val actionButtonLabel = if (startAction != null) {
                                                    stringResource(Res.string.jobs_start_work)
                                                } else {
                                                    stringResource(Res.string.jobs_report_work_complete)
                                                }
                                                Button(
                                                    onClick = {
                                                        if (startAction != null) {
                                                            viewModel.onEvent(JobsUiEvent.StartBooking(resolvedBookingId, startAction.path))
                                                        } else if (reportCompleteAction != null) {
                                                            viewModel.onEvent(JobsUiEvent.ReportBookingComplete(resolvedBookingId, reportCompleteAction.path))
                                                        }
                                                    },
                                                    enabled = !state.isUpdating,
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = org.lenny.project.theme.primary,
                                                        contentColor = Color.White
                                                    )
                                                ) {
                                                    Text(
                                                        text = actionButtonLabel,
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
                            }
                        }
                        activeJob.status == JobStatus.COMPLETED -> {
                            {
                                BookingFeedbackActionBar(
                                    actionLabel = stringResource(Res.string.jobs_rate_customer),
                                    isSubmitted = state.customerFeedback.isSubmitted,
                                    onOpenFeedback = { viewModel.onEvent(JobsUiEvent.OpenCustomerFeedback) }
                                )
                            }
                        }
                        else -> null
                    },
                    onViewFullInfo = { onViewFullInfo(job) }
                )
            }
        }
    }
}

private fun JobRequest.toActiveJob(
    customerName: String,
    address: String
): ActiveJob = ActiveJob(
    id = bookingId ?: id,
    title = title,
    category = category,
    provider = Provider(
        id = providerId.orEmpty(),
        name = providerName.orEmpty(),
        trade = category,
        rating = 0f,
        reviewCount = 0,
        distanceKm = 0f,
        area = location,
        hourlyRate = 0
    ),
    customerName = customerName,
    customerPhone = customerPhone.orEmpty(),
    status = when (status.uppercase()) {
        "IN_PROGRESS", "STARTED", "COMPLETION_PENDING", "UNDER_REVIEW" -> JobStatus.IN_PROGRESS
        "COMPLETED" -> JobStatus.COMPLETED
        "SCHEDULED" -> JobStatus.SCHEDULED
        else -> JobStatus.CONFIRMED
    },
    scheduledDate = preferredDate,
    scheduledTime = timeWindow,
    address = address,
    agreedRate = budgetMin.toIntOrNull() ?: budgetMax.toIntOrNull() ?: 0,
    estimatedHours = 1,
    notes = instructions
)
