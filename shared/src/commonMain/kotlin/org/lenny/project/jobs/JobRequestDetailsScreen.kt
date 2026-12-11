package org.lenny.project.jobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.components.RequestIdentity
import org.lenny.project.jobs.components.JobRequestDetailsSkeleton
import org.lenny.project.jobs.components.RequestImagesGrid
import org.lenny.project.jobs.components.requestBudget
import org.lenny.project.jobs.components.requestCategoryIcon
import org.lenny.project.jobs.components.requestSchedule
import org.lenny.project.jobs.components.requestStatus
import org.lenny.project.jobs.components.requestStatusColors
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.canCancelPosting
import org.lenny.project.jobs.domain.model.isPendingInvitation
import org.lenny.project.jobs.domain.model.acceptsProposals
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import org.lenny.project.jobs.presentation.JobsUiEvent
import org.lenny.project.jobs.presentation.JobsUiState
import org.lenny.project.jobs.presentation.JobsViewModel
import org.lenny.project.jobs.presentation.RequestImageState
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.localizedOptionLabel

@Composable
fun JobRequestDetailsScreen(
    jobId: String,
    role: JobsRole,
    viewModel: JobsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onProposals: (String) -> Unit = {},
    onSubmitProposal: (JobRequest) -> Unit = {},
    onReviewProposal: (JobRequest) -> Unit = {},
    onPostingFee: (String) -> Unit = {},
    onProviderProfile: (String) -> Unit = {},
    onCustomerProfile: (String, String?) -> Unit = { _, _ -> },
    onInviteMore: (JobRequest, Map<String, RequestImageState>) -> Unit = { _, _ -> }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmCancel by remember(jobId) { mutableStateOf(false) }
    if (confirmCancel) AlertDialog(
        onDismissRequest = { confirmCancel = false },
        title = { Text(stringResource(Res.string.request_cancel_title)) },
        text = { Text(stringResource(Res.string.request_cancel_message)) },
        confirmButton = { TextButton(onClick = {
            confirmCancel = false
            viewModel.onEvent(JobsUiEvent.CancelRequest)
        }) { Text(stringResource(Res.string.request_cancel_title)) } },
        dismissButton = { TextButton(onClick = { confirmCancel = false }) {
            Text(stringResource(Res.string.request_keep_job))
        } }
    )
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(JobsUiEvent.Retry)
    }
    JobRequestDetailsContent(
        jobId = jobId,
        role = role,
        state = state,
        onRetry = { viewModel.onEvent(JobsUiEvent.Retry) },
        onRefresh = { viewModel.onEvent(JobsUiEvent.Refresh) },
        onBack = onBack,
        modifier = modifier,
        onProviderProfile = onProviderProfile,
        onLoadImage = { viewModel.onEvent(JobsUiEvent.LoadImage(it)) },
        customerContent = { job ->
            org.lenny.project.customers.presentation.ProviderCustomerRow(
                job.id, job.invitationId, job.customerName, job.location,
                onOpen = { onCustomerProfile(job.id, job.invitationId) }
            )
        },
        actions = { job ->
            if (state.updateFailed) Text(
                stringResource(Res.string.marketplace_action_failed),
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp
            )
            val canPropose = job.acceptsProposals
            val hasSubmittedProposal = state.hasSubmittedProposal(job.id)
            val showContinuePublication = role == JobsRole.CUSTOMER && job.kind == JobsTab.POSTED &&
                job.status in setOf("DRAFT", "AWAITING_POSTING_FEE")
            val showInviteMore = role == JobsRole.CUSTOMER && job.kind == JobsTab.INVITED &&
                job.status !in setOf("BOOKED", "CANCELLED", "CANCELED", "COMPLETED", "CLOSED")
            val showWithdraw = role == JobsRole.CUSTOMER && job.isPendingInvitation

            if (role == JobsRole.CUSTOMER && (canPropose || job.status == "BOOKED")) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    enabled = !state.isUpdating,
                    onClick = { onProposals(job.id) }
                ) {
                    Text(stringResource(Res.string.marketplace_view_proposals), fontWeight = FontWeight.SemiBold)
                }
            } else if (role == JobsRole.PROVIDER && hasSubmittedProposal) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    enabled = !state.isUpdating,
                    onClick = { onReviewProposal(job) }
                ) {
                    Icon(painterResource(Res.drawable.document_icon), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.marketplace_review_submitted_proposal), fontWeight = FontWeight.SemiBold)
                }
            } else if (role == JobsRole.PROVIDER && canPropose) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    enabled = !state.isUpdating,
                    onClick = { onSubmitProposal(job) }
                ) {
                    Icon(painterResource(Res.drawable.invite_icon), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.marketplace_submit_proposal), fontWeight = FontWeight.SemiBold)
                }
            }

            if (showContinuePublication) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    enabled = !state.isUpdating,
                    onClick = { onPostingFee(job.id) }
                ) {
                    Text(stringResource(Res.string.marketplace_continue_publication), fontWeight = FontWeight.SemiBold)
                }
            }

            if (job.isPendingInvitation && role != JobsRole.CUSTOMER) {
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    enabled = !state.isUpdating,
                    onClick = { viewModel.onEvent(JobsUiEvent.RespondToInvitation(true)) }
                ) {
                    if (state.isUpdating) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(Res.string.marketplace_accept_invitation), fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    enabled = !state.isUpdating,
                    onClick = { viewModel.onEvent(JobsUiEvent.RespondToInvitation(false)) }
                ) {
                    if (state.isUpdating) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(Res.string.marketplace_decline_invitation))
                }
            }

            if (showInviteMore && showWithdraw) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, border),
                        enabled = !state.isUpdating,
                        onClick = { onInviteMore(job, state.images) }
                    ) {
                        Text(
                            stringResource(Res.string.jobs_invite_more_providers),
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            lineHeight = 16.sp
                        )
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, errorRed.copy(alpha = 0.55f)),
                        enabled = !state.isUpdating,
                        onClick = { viewModel.onEvent(JobsUiEvent.CancelRequest) }
                    ) {
                        if (state.isUpdating) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = errorRed)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            stringResource(Res.string.marketplace_withdraw_invitation),
                            color = errorRed,
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                if (showInviteMore) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, border),
                        enabled = !state.isUpdating,
                        onClick = { onInviteMore(job, state.images) }
                    ) {
                        Text(stringResource(Res.string.jobs_invite_more_providers))
                    }
                }
                if (showWithdraw) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, errorRed.copy(alpha = 0.55f)),
                        enabled = !state.isUpdating,
                        onClick = { viewModel.onEvent(JobsUiEvent.CancelRequest) }
                    ) {
                        if (state.isUpdating) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = errorRed)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(Res.string.marketplace_withdraw_invitation), color = errorRed)
                    }
                }
            }

            if (role == JobsRole.CUSTOMER && job.canCancelPosting) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, errorRed.copy(alpha = 0.55f)),
                    enabled = !state.isUpdating,
                    onClick = { confirmCancel = true }
                ) {
                    if (state.isUpdating) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = errorRed)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(Res.string.request_cancel_title), color = errorRed)
                }
            }
        }
    )
}

@Composable
fun JobRequestDetailsContent(
    jobId: String,
    role: JobsRole,
    state: JobsUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = onRetry,
    actions: @Composable (JobRequest) -> Unit = {},
    onProviderProfile: (String) -> Unit = {},
    onLoadImage: (String) -> Unit = {},
    customerContent: (@Composable (JobRequest) -> Unit)? = null
) {
    if (role == JobsRole.PROVIDER) {
        org.lenny.project.jobs.components.ProviderJobDetailsContent(jobId, state, onRetry, onBack, onLoadImage, modifier, onRefresh, actions, customerContent)
        return
    }
    val job = state.jobs.firstOrNull { it.id == jobId }
    val uriHandler = LocalUriHandler.current
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = { TopBar(title = stringResource(Res.string.jobs_list_details), onBack = onBack) },
        bottomBar = {
            if (job != null && !state.isLoading && !state.loadFailed) {
                Surface(color = background) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                        HorizontalDivider(color = border)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            actions(job)
                        }
                    }
                }
            }
        }
    ) { padding ->
        LennyPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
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
                job == null -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(Res.string.jobs_list_missing), color = secondaryText)
                    TextButton(onClick = onBack) { Text(stringResource(Res.string.jobs_list_back)) }
                }

                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        val (statusBgColor, statusTextColor) = requestStatusColors(job)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(requestCategoryIcon(job.category)),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = secondaryText
                                    )
                                    Text(
                                        text = localizedOptionLabel(job.category)
                                            .ifBlank { stringResource(Res.string.jobs_untitled_service) },
                                        color = secondaryText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(50), color = statusBgColor) {
                                    Text(
                                        text = requestStatus(job, role),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        color = statusTextColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }

                            Text(
                                text = job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                                color = text,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )

                            RequestIdentity(
                                job,
                                role,
                                provider = state.providers[job.providerId],
                                onProviderClick = job.providerId?.let { id -> { onProviderProfile(id) } }
                            )

                            if (job.providerId in state.providerFailures) TextButton(onClick = onRetry) {
                                Text(stringResource(Res.string.request_retry_provider))
                            }
                            if (job.services.isNotEmpty()) Text(
                                job.services.map { localizedOptionLabel(it) }.joinToString(" · "),
                                color = secondaryText,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // 2-column Schedule / Date + Your budget strip
                    item {
                        val scheduleLabel = stringResource(
                            if (job.timeWindow.isBlank()) Res.string.request_date_label else Res.string.proposals_schedule
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryMetricTile(
                                icon = Res.drawable.calendar_icon,
                                label = scheduleLabel,
                                value = requestSchedule(job).ifBlank { stringResource(Res.string.jobs_list_not_specified) },
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricTile(
                                icon = Res.drawable.money_icon,
                                label = stringResource(
                                    if (role == JobsRole.CUSTOMER) Res.string.jobs_list_your_budget else Res.string.jobs_list_customer_budget
                                ),
                                value = requestBudget(job),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Location card with Open Google Maps footer
                    item {
                        val showPrivateAddress = role == JobsRole.CUSTOMER && !job.exactLocation.isNullOrBlank()
                        val mapsUrl = job.locationUrl?.takeIf { role == JobsRole.CUSTOMER && it.isNotBlank() }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = surface,
                            border = BorderStroke(1.dp, border)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.location_icon),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = secondaryText
                                        )
                                        Text(
                                            text = job.location.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
                                            color = text,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (showPrivateAddress) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = stringResource(Res.string.marketplace_private_address),
                                                color = secondaryText,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = job.exactLocation.orEmpty(),
                                                color = text,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                                if (mapsUrl != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(tealTint)
                                            .clickable { uriHandler.openUri(mapsUrl) }
                                            .padding(vertical = 11.dp, horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${stringResource(Res.string.location_open_maps)} ↗",
                                            color = primary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Description card
                    if (job.description.isNotBlank()) item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = surface,
                            border = BorderStroke(1.dp, border)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(Res.string.jobs_description).uppercase(),
                                    color = secondaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = job.description,
                                    color = text,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }

                    // Photos grid
                    if (job.attachments.any { it.contentType.startsWith("image/") }) item {
                        RequestImagesGrid(job.attachments, state.images, onLoadImage)
                    }

                    if (job.instructions.isNotBlank()) item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = surface,
                            border = BorderStroke(1.dp, border)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(Res.string.jobs_special_instructions).uppercase(),
                                    color = secondaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(text = job.instructions, color = text, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }

                    if (job.message.isNotBlank()) item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = surface,
                            border = BorderStroke(1.dp, border)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(Res.string.jobs_list_invitation_message).uppercase(),
                                    color = secondaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(text = job.message, color = text, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    icon: DrawableResource,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = surface,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(color = tealTint, shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = primary
                )
            }
            Column() {
                Text(
                    text = label,
                    color = secondaryText,
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    color = text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
