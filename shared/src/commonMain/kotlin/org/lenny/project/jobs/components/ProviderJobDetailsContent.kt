package org.lenny.project.jobs.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.JobsLoadError
import org.lenny.project.jobs.domain.model.*
import org.lenny.project.jobs.presentation.JobsUiState
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.components.LennyPullToRefreshBox
import org.lenny.project.utils.formatDisplayDate
import org.lenny.project.utils.formatPreferredTime
import org.lenny.project.utils.localizedOptionLabel
import org.lenny.project.utils.rememberRelativeTimeText

@Composable
internal fun ProviderJobDetailsContent(
    jobId: String,
    state: JobsUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onLoadImage: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = onRetry,
    actions: @Composable (JobRequest) -> Unit = {},
    customerContent: (@Composable (JobRequest) -> Unit)? = null
) {
    val job = state.jobs.firstOrNull { it.id == jobId }
    val showActions = job != null && (
        job.acceptsProposals ||
        job.isPendingInvitation ||
        state.hasSubmittedProposal(job.id) ||
        state.isUpdating ||
        state.updateFailed
    )
    Scaffold(
        modifier = modifier.statusBarsPadding(), containerColor = background,
        topBar = { TopBar(stringResource(Res.string.provider_job_details), onBack) },
        bottomBar = {
            if (showActions && !state.isLoading && !state.loadFailed) Surface(color = background) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { actions(job) }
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
                    Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = text
                        )

                        job.postedAt?.let { postedAt ->
                            val postedText = rememberRelativeTimeText(postedAt)
                            if (postedText.isNotBlank()) {
                                Text(
                                    stringResource(
                                        Res.string.provider_job_posted,
                                        postedText
                                    ),
                                    style = MaterialTheme.typography.bodySmall, color = secondaryText
                                )
                            }
                        }
                        if (job.bookingId != null || !job.acceptsProposals) Text(
                            requestStatus(
                                job,
                                JobsRole.PROVIDER
                            ), color = primary
                        )
                    }
                }
                item {
                    if (customerContent != null) customerContent(job)
                    else Surface(color = surface, shape = RoundedCornerShape(18.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = tealTint,
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painterResource(Res.drawable.person_icon),
                                        null,
                                        Modifier.size(24.dp),
                                        tint = primary
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    job.customerName.ifBlank { stringResource(Res.string.jobs_customer) },
                                    color = text, fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    stringResource(Res.string.provider_customer_area, job.location),
                                    color = secondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(color = surface, shape = RoundedCornerShape(20.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            ProviderDetailTile(
                                Res.drawable.location_icon,
                                stringResource(Res.string.jobs_service_location),
                                job.location,
                                Modifier.fillMaxWidth()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.height(IntrinsicSize.Min)
                            ) {
                                ProviderDetailTile(
                                    Res.drawable.calendar_icon,
                                    stringResource(Res.string.home_preferred_date),
                                    formatDisplayDate(job.preferredDate),
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                                ProviderDetailTile(
                                    Res.drawable.time_icon,
                                    stringResource(Res.string.provider_preferred_time),
                                    formatPreferredTime(job.timeWindow),
                                    Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            Surface(color = softSurface, shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painterResource(Res.drawable.cash_icon),
                                        null,
                                        Modifier.size(26.dp),
                                        tint = primary
                                    )
                                    Column {
                                        Text(
                                            stringResource(if (job.bookingId == null) Res.string.jobs_list_customer_budget else Res.string.provider_agreed_price),
                                            color = secondaryText,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Text(
                                            requestBudget(job),
                                            color = text,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Text(
                                stringResource(Res.string.provider_job_description),
                                color = text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                job.description.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
                                color = text, style = MaterialTheme.typography.bodyMedium
                            )
                            if (job.instructions.isNotBlank()) {
                                Text(
                                    stringResource(Res.string.jobs_special_instructions),
                                    color = text,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    job.instructions,
                                    color = secondaryText,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (job.attachments.any { it.contentType.startsWith("image/") }) RequestImages(
                                job.attachments, state.images, onLoadImage,
                                heading = stringResource(
                                    Res.string.provider_customer_photos,
                                    job.attachments.count { it.contentType.startsWith("image/") })
                            )
                            if (job.bookingId == null) Surface(
                                color = softSurface,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        painterResource(Res.drawable.info_icon),
                                        null,
                                        Modifier.size(18.dp),
                                        tint = secondaryText
                                    )
                                    Text(
                                        stringResource(Res.string.provider_job_privacy),
                                        color = secondaryText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ProviderDetailTile(
    icon: DrawableResource,
    label: String,
    value: String,
    modifier: Modifier
) {
    Surface(modifier = modifier, color = softSurface, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(icon), null, Modifier.size(16.dp), tint = secondaryText)
                Text(label, color = secondaryText, style = MaterialTheme.typography.labelSmall)
            }
            Text(
                value.ifBlank { stringResource(Res.string.jobs_list_not_specified) }, color = text,
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium
            )
        }
    }
}
