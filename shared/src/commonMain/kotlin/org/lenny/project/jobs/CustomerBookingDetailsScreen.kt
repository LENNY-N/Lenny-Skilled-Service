package org.lenny.project.jobs

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.jobs_action_failed
import lenny.shared.generated.resources.jobs_cancel_confirm_message
import lenny.shared.generated.resources.jobs_cancel_job
import lenny.shared.generated.resources.jobs_cancel_reason_label
import lenny.shared.generated.resources.jobs_cancel_reason_placeholder
import lenny.shared.generated.resources.jobs_confirm_completion
import lenny.shared.generated.resources.jobs_customer_job_details
import lenny.shared.generated.resources.jobs_list_back
import lenny.shared.generated.resources.jobs_list_missing
import lenny.shared.generated.resources.jobs_rate_provider
import lenny.shared.generated.resources.jobs_rate_provider_subtitle
import lenny.shared.generated.resources.jobs_service_provider
import lenny.shared.generated.resources.jobs_untitled_service
import lenny.shared.generated.resources.request_keep_job
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.home.JobStatus
import org.lenny.project.jobs.components.ActiveJobScaffold
import org.lenny.project.jobs.components.BookingFeedbackActionBar
import org.lenny.project.jobs.components.BookingFeedbackSheet
import org.lenny.project.jobs.components.BookingRescheduleCard
import org.lenny.project.jobs.components.BookingRescheduleSheet
import org.lenny.project.jobs.components.JobRequestDetailsSkeleton
import org.lenny.project.jobs.components.ReportIssueSheet
import org.lenny.project.jobs.domain.model.BookingActionKind
import org.lenny.project.jobs.presentation.CustomerBookingDetailsUiEvent
import org.lenny.project.jobs.presentation.CustomerBookingDetailsUiState
import org.lenny.project.jobs.presentation.CustomerBookingDetailsViewModel
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.providers.components.displayName
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.components.LoadingOverlay
import org.lenny.project.utils.localizedOptionLabel

@Composable
fun CustomerBookingDetailsScreen(
    bookingId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onProviderProfile: (String) -> Unit = {},
    viewModel: CustomerBookingDetailsViewModel = koinViewModel(),
    onMessageProvider: ((String, String) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(bookingId, viewModel) {
        viewModel.load(bookingId)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }
    CustomerBookingDetailsContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::refresh,
        onEvent = viewModel::onEvent,
        onProviderProfile = onProviderProfile,
        onMessageProvider = onMessageProvider,
        modifier = modifier
    )
}

@Composable
fun CustomerBookingDetailsContent(
    state: CustomerBookingDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEvent: (CustomerBookingDetailsUiEvent) -> Unit = {},
    onProviderProfile: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    onMessageProvider: ((String, String) -> Unit)? = null
) {
    val data = state.booking
    when {
        data != null -> {
            val providerName = state.booking.provider?.displayName()
                ?: data.activeJob.provider.name.takeIf { it.isNotBlank() }
                ?: stringResource(Res.string.jobs_service_provider)
            val displayJob = data.activeJob.copy(
                provider = data.activeJob.provider.copy(name = providerName)
            )
            BookingFeedbackSheet(
                title = stringResource(Res.string.jobs_rate_provider),
                subtitle = stringResource(Res.string.jobs_rate_provider_subtitle),
                state = state.feedback,
                onRatingSelected = { onEvent(CustomerBookingDetailsUiEvent.SelectRating(it)) },
                onCommentChanged = { onEvent(CustomerBookingDetailsUiEvent.UpdateComment(it)) },
                onSubmit = { onEvent(CustomerBookingDetailsUiEvent.SubmitFeedback) },
                onDismiss = { onEvent(CustomerBookingDetailsUiEvent.DismissFeedback) }
            )
            ReportIssueSheet(
                state = state.report,
                onCategorySelected = { onEvent(CustomerBookingDetailsUiEvent.SelectReportCategory(it)) },
                onDescriptionChanged = { onEvent(CustomerBookingDetailsUiEvent.UpdateReportDescription(it)) },
                onSubmit = { onEvent(CustomerBookingDetailsUiEvent.SubmitReport) },
                onDismiss = { onEvent(CustomerBookingDetailsUiEvent.DismissReport) },
                onDismissConfirmation = { onEvent(CustomerBookingDetailsUiEvent.DismissReportConfirmation) }
            )
            BookingRescheduleSheet(
                state = state.reschedule,
                onDateChanged = { onEvent(CustomerBookingDetailsUiEvent.UpdateRescheduleDate(it)) },
                onTimeChanged = { onEvent(CustomerBookingDetailsUiEvent.UpdateRescheduleTime(it)) },
                onReasonChanged = { onEvent(CustomerBookingDetailsUiEvent.UpdateRescheduleReason(it)) },
                onSubmit = { onEvent(CustomerBookingDetailsUiEvent.SubmitReschedule) },
                onDismiss = { onEvent(CustomerBookingDetailsUiEvent.DismissReschedule) },
                sessionCount = state.booking?.sessions?.size ?: 1
            )
            if (state.showCancelDialog) {
                AlertDialog(
                    onDismissRequest = { onEvent(CustomerBookingDetailsUiEvent.DismissCancelDialog) },
                    title = { Text(stringResource(Res.string.jobs_cancel_job)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(Res.string.jobs_cancel_confirm_message))
                            OutlinedTextField(
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                value = state.cancelReason,
                                onValueChange = { onEvent(CustomerBookingDetailsUiEvent.UpdateCancelReason(it)) },
                                label = { Text(stringResource(Res.string.jobs_cancel_reason_label)) },
                                placeholder = { Text(stringResource(Res.string.jobs_cancel_reason_placeholder)) },
                                singleLine = false,
                                maxLines = 3,
                                enabled = !state.isActionLoading,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { onEvent(CustomerBookingDetailsUiEvent.SubmitCancel) },
                            enabled = !state.isActionLoading
                        ) {
                            Text(stringResource(Res.string.jobs_cancel_job), color = errorRed)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { onEvent(CustomerBookingDetailsUiEvent.DismissCancelDialog) },
                            enabled = !state.isActionLoading
                        ) {
                            Text(stringResource(Res.string.request_keep_job))
                        }
                    }
                )
            }
            val canConfirm = data.availableActions.any { it.kind == BookingActionKind.CONFIRM_COMPLETION }
            val isTerminal = displayJob.status == JobStatus.COMPLETED ||
                data.rawStatus.uppercase() in setOf("CANCELLED", "CANCELED")
            val isWaitingForConfirmation = data.rawStatus.uppercase() == "COMPLETION_PENDING"
            val isUnderReview = data.rawStatus.uppercase() == "UNDER_REVIEW"
            val hasCancelAction = data.availableActions.any { it.kind == BookingActionKind.CANCEL }
            val canCancel = if (data.availableActions.isNotEmpty()) {
                hasCancelAction
            } else {
                !isTerminal && !isWaitingForConfirmation && !isUnderReview
            }
            val statusLabelOverride = if (isWaitingForConfirmation || isUnderReview || data.rawStatus.uppercase() in setOf("CANCELLED", "CANCELED")) {
                localizedOptionLabel(data.statusLabel)
            } else null

            LoadingOverlay(
                isLoading = state.isActionLoading,
                modifier = modifier
            ) {
                ActiveJobScaffold(
                    job = displayJob,
                    isCustomer = true,
                    onBack = onBack,
                    onPrimaryAction = {},
                    onMessage = onMessageProvider?.takeIf { displayJob.id.isNotBlank() }?.let { message ->
                        { message(displayJob.id, providerName) }
                    },
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onEvent(CustomerBookingDetailsUiEvent.Refresh) },
                    jobTitle = displayJob.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                    category = data.category,
                    specialization = "",
                    issueDescription = data.issueDescription,
                    conditions = data.conditions,
                    generalArea = data.generalArea,
                    landmark = "",
                    durationLabel = data.durationLabel,
                    statusLabelOverride = statusLabelOverride,
                    isWaitingForConfirmation = isWaitingForConfirmation,
                    isUnderReview = isUnderReview,
                    onCustomerClick = data.activeJob.provider.id.takeIf { it.isNotBlank() }?.let { id ->
                        { onProviderProfile(id) }
                    },
                    onReportClick = { onEvent(CustomerBookingDetailsUiEvent.OpenReport) },
                    sessions = data.sessions,
                    rescheduleContent = if (data.reschedule != null || data.canProposeReschedule) {
                        {
                            BookingRescheduleCard(
                                reschedule = data.reschedule,
                                canProposeReschedule = data.canProposeReschedule,
                                isBusy = state.isActionLoading || state.reschedule.isSubmitting,
                                onProposeClick = { onEvent(CustomerBookingDetailsUiEvent.OpenReschedule) },
                                onRespond = { rescheduleId, decision ->
                                    onEvent(CustomerBookingDetailsUiEvent.RespondToReschedule(rescheduleId, decision))
                                },
                                sessionCount = data.sessions.size
                            )
                        }
                    } else null,
                    bottomBarContent = when {
                        canConfirm || canCancel || state.actionFailed -> {
                            {
                                Surface(color = background) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                                    ) {
                                        HorizontalDivider(color = border)
                                        if (state.actionFailed) {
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
                                                    onClick = { onEvent(CustomerBookingDetailsUiEvent.OpenCancelDialog) },
                                                    enabled = !state.isActionLoading,
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, errorRed.copy(alpha = 0.4f)),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = errorRed)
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
                                            if (canConfirm) {
                                                Button(
                                                    onClick = { onEvent(CustomerBookingDetailsUiEvent.ConfirmCompletion) },
                                                    enabled = !state.isActionLoading,
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = primary,
                                                        contentColor = Color.White
                                                    )
                                                ) {
                                                    Text(
                                                        text = stringResource(Res.string.jobs_confirm_completion),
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
                        displayJob.status == JobStatus.COMPLETED && state.canRateProvider -> {
                            {
                                BookingFeedbackActionBar(
                                    actionLabel = stringResource(Res.string.jobs_rate_provider),
                                    isSubmitted = state.feedback.isSubmitted,
                                    onOpenFeedback = { onEvent(CustomerBookingDetailsUiEvent.OpenFeedback) }
                                )
                            }
                        }
                        else -> null
                    },
                    avatarContent = data.provider?.let { provider ->
                        {
                            ProviderAvatar(
                                provider = provider,
                                modifier = Modifier.fillMaxSize(),
                                showInitial = true,
                                initialSize = 21.sp
                            )
                        }
                    }
                )
            }
        }

        else -> Scaffold(
            modifier = modifier.statusBarsPadding(),
            containerColor = background,
            topBar = {
                TopBar(
                    title = stringResource(Res.string.jobs_customer_job_details),
                    onBack = onBack
                )
            }
        ) { padding ->
            LennyPullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onEvent(CustomerBookingDetailsUiEvent.Refresh) },
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                when {
                    state.isLoading -> JobRequestDetailsSkeleton(Modifier.fillMaxSize())
                    state.loadFailed -> Box(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        JobsLoadError(onRetry, Modifier.fillMaxWidth())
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
}
