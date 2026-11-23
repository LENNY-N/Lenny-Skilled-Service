package org.lenny.project.jobs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.components.requestBudget
import org.lenny.project.jobs.components.requestSchedule
import org.lenny.project.jobs.components.requestStatus
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.presentation.JobsUiEvent
import org.lenny.project.jobs.presentation.JobsUiState
import org.lenny.project.jobs.presentation.JobsViewModel
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.localizedOptionLabel

@Composable
fun JobRequestDetailsScreen(
    jobId: String,
    role: JobsRole,
    viewModel: JobsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    JobRequestDetailsContent(
        jobId = jobId,
        role = role,
        state = state,
        onRetry = { viewModel.onEvent(JobsUiEvent.Retry) },
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun JobRequestDetailsContent(
    jobId: String,
    role: JobsRole,
    state: JobsUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val job = state.jobs.firstOrNull { it.id == jobId }
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = { TopBar(title = stringResource(Res.string.jobs_list_details), onBack = onBack) }
    ) { padding ->
        when {
            state.isLoading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = primary)
            }

            state.loadFailed -> JobsLoadError(onRetry, Modifier.fillMaxSize().padding(padding))
            job == null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(Res.string.jobs_list_missing), color = secondaryText)
                TextButton(onClick = onBack) { Text(stringResource(Res.string.jobs_list_back)) }
            }

            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Surface(shape = MaterialTheme.shapes.medium, color = surface) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                requestStatus(job, role),
                                color = primary,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                                color = text,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (job.category.isNotBlank()) Text(
                                localizedOptionLabel(job.category),
                                color = secondaryText
                            )
                            if (job.services.isNotEmpty()) Text(job.services.map {
                                localizedOptionLabel(
                                    it
                                )
                            }.joinToString(" · "), color = secondaryText)
                            HorizontalDivider(color = border)
                            if (role == JobsRole.PROVIDER) {
                                RequestDetail(
                                    stringResource(Res.string.jobs_customer),
                                    job.customerName
                                )
                            } else if (job.providerId != null) {
                                RequestDetail(
                                    stringResource(Res.string.jobs_service_provider),
                                    job.providerName.orEmpty()
                                )
                            }
                            RequestDetail(
                                stringResource(Res.string.jobs_service_location),
                                job.location
                            )
                            RequestDetail(
                                stringResource(Res.string.jobs_list_schedule),
                                requestSchedule(job)
                            )
                            RequestDetail(
                                stringResource(if (role == JobsRole.CUSTOMER) Res.string.jobs_list_your_budget else Res.string.jobs_list_customer_budget),
                                requestBudget(job)
                            )
                        }
                    }
                }
                if (job.description.isNotBlank()) item {
                    RequestDetail(stringResource(Res.string.jobs_description), job.description)
                }
                if (job.instructions.isNotBlank()) item {
                    RequestDetail(
                        stringResource(Res.string.jobs_special_instructions),
                        job.instructions
                    )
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

@Composable
private fun RequestDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = secondaryText, style = MaterialTheme.typography.labelMedium)
        Text(
            value.ifBlank { stringResource(Res.string.jobs_list_not_specified) },
            color = text,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
