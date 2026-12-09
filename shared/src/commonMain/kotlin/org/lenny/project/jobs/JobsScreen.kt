package org.lenny.project.jobs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.customers.domain.CustomerProfileTarget
import org.lenny.project.jobs.components.*
import org.lenny.project.jobs.domain.model.CustomerJobsTab
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.presentation.*
import org.lenny.project.notifications.presentation.NotificationsUiEvent
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox

@Composable
fun JobsScreen(
    role: JobsRole,
    viewModel: JobsViewModel,
    onJobClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenInvitation: ((requestId: String, invitationId: String) -> Unit)? = null,
    onProviderProfile: (String) -> Unit = {},
    onBookingClick: (String) -> Unit = {},
    onVerificationClick: () -> Unit = {},
    onMessagesClick: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBookingClick by rememberUpdatedState(onBookingClick)
    val currentOnJobClick by rememberUpdatedState(onJobClick)
    val currentOnOpenInvitation by rememberUpdatedState(onOpenInvitation)
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(JobsUiEvent.Retry)
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is JobsEffect.OpenBooking -> currentOnBookingClick(effect.bookingId)
                is JobsEffect.OpenJob -> {
                    val openInvitation = currentOnOpenInvitation
                    if (openInvitation != null && effect.invitationId != null) {
                        openInvitation(effect.jobId, effect.invitationId)
                    } else currentOnJobClick(effect.jobId)
                }
            }
        }
    }
    JobsContent(
        state = state,
        role = role,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        onProviderProfile = onProviderProfile,
        onVerificationClick = onVerificationClick,
        onMessagesClick = onMessagesClick,
        bottomBar = bottomBar
    )
}

@Composable
fun JobsContent(
    state: JobsUiState,
    role: JobsRole,
    onEvent: (JobsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    onProviderProfile: (String) -> Unit = {},
    onVerificationClick: () -> Unit = {},
    onMessagesClick: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {}
) {
    val visibleJobs =
        if (role == JobsRole.PROVIDER) state.visibleProviderJobs else state.visibleCustomerJobs
    val failed = state.loadFailed ||
            (role == JobsRole.PROVIDER && state.applicationsFailed &&
                    state.providerTab == org.lenny.project.jobs.domain.model.ProviderJobsTab.HISTORY) ||
            (role == JobsRole.PROVIDER && state.bookingsFailed &&
                    state.providerTab != org.lenny.project.jobs.domain.model.ProviderJobsTab.PENDING) ||
            (role == JobsRole.CUSTOMER && state.bookingsFailed &&
                    (state.customerTab == CustomerJobsTab.ACTIVE || state.customerTab == CustomerJobsTab.HISTORY))
    Scaffold(
        modifier = modifier.fillMaxSize(), containerColor = background,
        bottomBar = bottomBar,
        topBar = {
            TopBar(
                title = stringResource(if (role == JobsRole.CUSTOMER) Res.string.jobs_card_customer_title else Res.string.jobs_list_title),
                trailingContent = if (onMessagesClick != null) {
                    {
                        IconButton(onClick = onMessagesClick) {
                            Icon(
                                painter = painterResource(Res.drawable.message_icon),
                                contentDescription = stringResource(Res.string.messages_open_inbox),
                                tint = text,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else null
            )
        }

    ) {padding->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {

                Text(
                    stringResource(if (role == JobsRole.CUSTOMER) Res.string.jobs_list_customer_intro else Res.string.jobs_list_provider_intro),
                    color = secondaryText, fontSize = 13.sp
                )
                if (role == JobsRole.PROVIDER) ProviderJobsTabRow(
                    selected = state.providerTab,
                    onSelected = { onEvent(JobsUiEvent.ProviderTabSelected(it)) }
                ) else JobsTabRow(
                    selectedTab = state.customerTab,
                    counts = CustomerJobsTab.entries.associateWith { state.customerTabCount(it) },
                    onTabSelected = { onEvent(JobsUiEvent.CustomerTabSelected(it)) }
                )
                if (role == JobsRole.PROVIDER && state.verificationRequirement != null &&
                    state.providerTab == org.lenny.project.jobs.domain.model.ProviderJobsTab.PENDING
                ) {
                    JobsVerificationNotice(state.verificationRequirement, onVerificationClick)
                }
            }
            LennyPullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onEvent(JobsUiEvent.Refresh) },
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                when {
                    state.isLoading -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(3) { JobRequestCardSkeleton() }
                    }

                    failed -> Box(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        JobsLoadError({ onEvent(JobsUiEvent.Retry) }, Modifier.fillMaxWidth())
                    }

                    visibleJobs.isEmpty() -> if (role == JobsRole.PROVIDER) {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                stringResource(
                                    when (state.providerTab) {
                                        org.lenny.project.jobs.domain.model.ProviderJobsTab.ACTIVE -> Res.string.provider_jobs_empty_active
                                        org.lenny.project.jobs.domain.model.ProviderJobsTab.PENDING -> Res.string.provider_jobs_empty_pending
                                        org.lenny.project.jobs.domain.model.ProviderJobsTab.HISTORY -> Res.string.provider_jobs_empty_history
                                    }
                                ), color = secondaryText
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            JobsEmptyState(state.customerTab, Modifier.fillMaxWidth())
                        }
                    }

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleJobs, key = { it.bookingId ?: it.id }) { job ->
                            val isBlocked = state.isJobBlocked(job, role)
                            if (role == JobsRole.CUSTOMER) {
                                CustomerJobRequestCard(
                                    job,
                                    onClick = {
                                        onEvent(
                                            JobsUiEvent.JobClicked(
                                                job.bookingId ?: job.id
                                            )
                                        )
                                    },
                                    provider = state.providers[job.providerId],
                                    onProviderClick = job.providerId?.let { id ->
                                        {
                                            onProviderProfile(
                                                id
                                            )
                                        }
                                    },
                                    isBlocked = isBlocked
                                )
                            } else {
                                ProviderJobRequestCard(
                                    job = job,
                                    onClick = {
                                        onEvent(
                                            JobsUiEvent.JobClicked(
                                                job.bookingId ?: job.id
                                            )
                                        )
                                    },
                                    customer = state.customers[CustomerProfileTarget(
                                        job.id,
                                        job.invitationId
                                    )],
                                    isBlocked = isBlocked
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
internal fun JobsLoadError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(Res.string.jobs_list_load_failed),
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = onRetry) { Text(stringResource(Res.string.jobs_list_retry)) }
    }
}

@Composable
private fun JobsEmptyState(tab: CustomerJobsTab, modifier: Modifier = Modifier) {
    val title = when (tab) {
        CustomerJobsTab.ACTIVE -> Res.string.jobs_list_customer_active_empty
        CustomerJobsTab.INVITED -> Res.string.jobs_list_customer_invited_empty
        CustomerJobsTab.POSTED -> Res.string.jobs_list_customer_posted_empty
        CustomerJobsTab.HISTORY -> Res.string.jobs_list_customer_history_empty
    }
    val hint = when (tab) {
        CustomerJobsTab.ACTIVE -> Res.string.jobs_list_customer_active_hint
        CustomerJobsTab.INVITED -> Res.string.jobs_list_customer_invited_hint
        CustomerJobsTab.POSTED -> Res.string.jobs_list_customer_posted_hint
        CustomerJobsTab.HISTORY -> Res.string.jobs_list_customer_history_hint
    }
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(title), color = text, fontWeight = FontWeight.SemiBold)
        Text(
            stringResource(hint),
            color = secondaryText,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
