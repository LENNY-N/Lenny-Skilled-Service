package org.lenny.project.jobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.components.RequestCategoryHeader
import org.lenny.project.jobs.components.RequestIdentity
import org.lenny.project.jobs.components.RequestMetadata
import org.lenny.project.jobs.components.JobRequestDetailsSkeleton
import org.lenny.project.jobs.components.requestBudget
import org.lenny.project.jobs.components.requestSchedule
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.canCancelPosting
import org.lenny.project.jobs.components.RequestImages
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
            if (state.isUpdating) {
                CircularProgressIndicator()
            } else {
                if (state.updateFailed) Text(
                    stringResource(Res.string.marketplace_action_failed),
                    color = MaterialTheme.colorScheme.error
                )
                if (job.isPendingInvitation) {
                    if (role == JobsRole.CUSTOMER) {
                        OutlinedButton(onClick = { viewModel.onEvent(JobsUiEvent.CancelRequest) }) {
                            Text(stringResource(Res.string.marketplace_withdraw_invitation))
                        }
                    } else {
                        Button(onClick = { viewModel.onEvent(JobsUiEvent.RespondToInvitation(true)) }) {
                            Text(stringResource(Res.string.marketplace_accept_invitation))
                        }
                        OutlinedButton(onClick = { viewModel.onEvent(JobsUiEvent.RespondToInvitation(false)) }) {
                            Text(stringResource(Res.string.marketplace_decline_invitation))
                        }
                    }
                }
                if (role == JobsRole.CUSTOMER && job.canCancelPosting) {
                    TextButton(onClick = { confirmCancel = true }) {
                        Icon(org.jetbrains.compose.resources.painterResource(Res.drawable.close_icon), null,
                            Modifier.size(18.dp), tint = errorRed)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.request_cancel_title), color = errorRed)
                    }
                }
                val canPropose = job.acceptsProposals
                val hasSubmittedProposal = state.hasSubmittedProposal(job.id)
                if (role == JobsRole.CUSTOMER && (canPropose || job.status == "BOOKED")) {
                    Button(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp), onClick = { onProposals(job.id) }) {
                        Text(stringResource(Res.string.marketplace_view_proposals))
                    }
                } else if (role == JobsRole.PROVIDER && hasSubmittedProposal) {
                    Button(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp), onClick = { onReviewProposal(job) }) {
                        Icon(org.jetbrains.compose.resources.painterResource(Res.drawable.document_icon), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.marketplace_review_submitted_proposal))
                    }
                } else if (role == JobsRole.PROVIDER && canPropose) {
                    Button(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp), onClick = { onSubmitProposal(job) }) {
                        Icon(org.jetbrains.compose.resources.painterResource(Res.drawable.invite_icon), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.marketplace_submit_proposal))
                    }
                }
                if (role == JobsRole.CUSTOMER && job.kind == JobsTab.POSTED &&
                    job.status in setOf("DRAFT", "AWAITING_POSTING_FEE")
                ) {
                    Button(onClick = { onPostingFee(job.id) }) {
                        Text(stringResource(Res.string.marketplace_continue_publication))
                    }
                }
                if (role == JobsRole.CUSTOMER && job.kind == JobsTab.INVITED &&
                    job.status !in setOf("BOOKED", "CANCELLED", "CANCELED", "COMPLETED", "CLOSED")
                ) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp),
                        onClick = { onInviteMore(job, state.images) }
                    ) {
                        Icon(org.jetbrains.compose.resources.painterResource(Res.drawable.invite_icon), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.jobs_invite_more_providers))
                    }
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
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = { TopBar(title = stringResource(Res.string.jobs_list_details), onBack = onBack) }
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        RequestCategoryHeader(job, role)
                        Text(
                            job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                            color = text,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        RequestIdentity(job, role, provider = state.providers[job.providerId],
                            onProviderClick = job.providerId?.let { id -> { onProviderProfile(id) } })
                        if (job.providerId in state.providerFailures) TextButton(onClick = onRetry) {
                            Text(stringResource(Res.string.request_retry_provider))
                        }
                        if (job.services.isNotEmpty()) Text(
                            job.services.map { localizedOptionLabel(it) }.joinToString(" · "),
                            color = secondaryText
                        )
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp), color = surface,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            RequestMetadata(Res.drawable.location_icon, job.location.ifBlank {
                                stringResource(Res.string.jobs_list_not_specified)
                            })
                            if (role == JobsRole.CUSTOMER && !job.exactLocation.isNullOrBlank()) {
                                RequestDetail(stringResource(Res.string.marketplace_private_address), job.exactLocation)
                            }
                            if (role == JobsRole.CUSTOMER && !job.locationUrl.isNullOrBlank()) {
                                RequestDetail(stringResource(Res.string.location_maps_link), job.locationUrl)
                            }
                            HorizontalDivider(color = border)
                            RequestMetadata(Res.drawable.calendar_icon, requestSchedule(job).ifBlank {
                                stringResource(Res.string.jobs_list_not_specified)
                            })
                            HorizontalDivider(color = border)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(org.jetbrains.compose.resources.painterResource(Res.drawable.money_icon), null,
                                    Modifier.size(20.dp), tint = secondaryText)
                                RequestDetail(
                                    stringResource(if (role == JobsRole.CUSTOMER) Res.string.jobs_list_your_budget else Res.string.jobs_list_customer_budget),
                                    requestBudget(job)
                                )
                            }
                        }
                    }
                }
                if (job.description.isNotBlank()) item {
                    RequestDetail(stringResource(Res.string.jobs_description), job.description)
                }
                if (job.attachments.any { it.contentType.startsWith("image/") }) item {
                    RequestImages(job.attachments, state.images, onLoadImage)
                }
                if (job.instructions.isNotBlank()) item {
                    RequestDetail(
                        stringResource(Res.string.jobs_special_instructions),
                        job.instructions
                    )
                }
                item {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { actions(job) }
                }
                if (job.message.isNotBlank()) item {
                    RequestDetail(
                        stringResource(Res.string.jobs_list_invitation_message),
                        job.message
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun RequestDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = secondaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            value.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
            color = text,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
