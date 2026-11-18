package org.lenny.project.jobs.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.home.components.IconText
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.theme.*
import org.lenny.project.utils.localizedOptionLabel

@Composable
fun CustomerJobRequestCard(job: JobRequest, onClick: () -> Unit, modifier: Modifier = Modifier) {
    JobRequestCard(job, JobsRole.CUSTOMER, onClick, modifier)
}

@Composable
fun ProviderJobRequestCard(job: JobRequest, onClick: () -> Unit, modifier: Modifier = Modifier) {
    JobRequestCard(job, JobsRole.PROVIDER, onClick, modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JobRequestCard(job: JobRequest, role: JobsRole, onClick: () -> Unit, modifier: Modifier) {
    val isCustomer = role == JobsRole.CUSTOMER
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isCustomer) 13.dp else 16.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RequestBadge(stringResource(if (job.kind == JobsTab.INVITED) Res.string.jobs_list_invited else Res.string.jobs_list_posted))
                RequestBadge(requestStatus(job, role))
            }
            if (job.category.isNotBlank()) {
                Text(localizedOptionLabel(job.category), color = secondaryText, fontSize = 11.sp)
            }
            Text(
                text = job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                color = text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (!isCustomer) {
                    stringResource(Res.string.jobs_list_from_customer, job.customerName.ifBlank { stringResource(Res.string.jobs_customer) })
                } else if (job.kind == JobsTab.INVITED) {
                    stringResource(Res.string.jobs_list_to_provider, job.providerName?.takeIf { it.isNotBlank() }
                        ?: stringResource(Res.string.jobs_service_provider))
                } else stringResource(Res.string.jobs_list_provider_pending),
                color = secondaryText, fontSize = 12.sp
            )
            if (job.location.isNotBlank()) {
                IconText(icon = Res.drawable.location_icon, text = job.location, fontSize = 12, tint = secondaryText, textColor = secondaryText)
            }
            requestSchedule(job).takeIf { it.isNotBlank() }?.let { schedule ->
                IconText(icon = Res.drawable.time_icon, text = schedule, fontSize = 12, tint = secondaryText, textColor = secondaryText)
            }
            HorizontalDivider(color = border)
            Text(
                stringResource(if (isCustomer) Res.string.jobs_list_your_budget else Res.string.jobs_list_customer_budget),
                color = secondaryText, fontSize = 11.sp
            )
            Text(requestBudget(job), color = text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(stringResource(Res.string.home_view_details), color = primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RequestBadge(label: String) {
    Surface(shape = RoundedCornerShape(50), color = tealTint) {
        Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = primary, fontSize = 11.sp)
    }
}

@Composable
internal fun requestStatus(job: JobRequest, role: JobsRole): String = stringResource(
    when {
        job.kind == JobsTab.POSTED -> Res.string.jobs_list_open
        role == JobsRole.CUSTOMER -> Res.string.jobs_list_waiting
        else -> Res.string.jobs_list_received
    }
)

@Composable
internal fun requestBudget(job: JobRequest): String = when {
    job.budgetMin.isNotBlank() && job.budgetMax.isNotBlank() -> stringResource(Res.string.jobs_list_budget_range, job.budgetMin, job.budgetMax)
    job.budgetMin.isNotBlank() -> stringResource(Res.string.jobs_list_budget_from, job.budgetMin)
    job.budgetMax.isNotBlank() -> stringResource(Res.string.jobs_list_budget_up_to, job.budgetMax)
    else -> stringResource(Res.string.jobs_list_not_specified)
}

@Composable
internal fun requestSchedule(job: JobRequest): String = listOf(
    job.preferredDate.takeIf { it.isNotBlank() }?.let { localizedOptionLabel(it) },
    job.timeWindow.takeIf { it.isNotBlank() }?.let { localizedOptionLabel(it) }
).filterNotNull().joinToString(" · ")
