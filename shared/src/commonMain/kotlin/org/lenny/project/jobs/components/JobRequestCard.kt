package org.lenny.project.jobs.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import org.lenny.project.customers.components.CustomerAvatar
import org.lenny.project.customers.presentation.CustomerProfileUiState
import org.lenny.project.home.Provider
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.providers.components.displayName
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.theme.*
import org.lenny.project.utils.formatDisplayDate
import org.lenny.project.utils.formatPreferredTime
import org.lenny.project.utils.localizedOptionLabel

@Composable
fun CustomerJobRequestCard(job: JobRequest, onClick: () -> Unit, modifier: Modifier = Modifier,
    provider: Provider? = null, onProviderClick: (() -> Unit)? = null) {
    JobRequestCard(job, JobsRole.CUSTOMER, onClick, modifier, provider, onProviderClick)
}

@Composable
fun ProviderJobRequestCard(
    job: JobRequest,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customer: CustomerProfileUiState? = null
) {
    JobRequestCard(job, JobsRole.PROVIDER, onClick, modifier, customer = customer)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JobRequestCard(
    job: JobRequest,
    role: JobsRole,
    onClick: () -> Unit,
    modifier: Modifier,
    provider: Provider? = null,
    onProviderClick: (() -> Unit)? = null,
    customer: CustomerProfileUiState? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RequestCategoryHeader(job, role)
            Text(
                job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                color = text, fontSize = 19.sp, lineHeight = 25.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            RequestIdentity(job, role, provider = provider, onProviderClick = onProviderClick, customer = customer)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RequestMetadata(Res.drawable.location_icon, job.location.ifBlank {
                    stringResource(Res.string.jobs_list_not_specified)
                })
                RequestMetadata(Res.drawable.calendar_icon, requestSchedule(job).ifBlank {
                    stringResource(Res.string.jobs_list_not_specified)
                })
            }
            HorizontalDivider(color = border)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(Modifier.weight(1f).widthIn(min = 120.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(when {
                            job.bookingId != null -> Res.string.provider_agreed_price
                            role == JobsRole.CUSTOMER -> Res.string.jobs_list_your_budget
                            else -> Res.string.jobs_list_customer_budget
                        }),
                        color = secondaryText, fontSize = 11.sp
                    )
                    Text(requestBudget(job), color = text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(Res.string.home_view_details), color = primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Icon(painterResource(Res.drawable.arrow), contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RequestCategoryHeader(job: JobRequest, role: JobsRole) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(requestCategoryIcon(job.category)), null, Modifier.size(22.dp), tint = secondaryText)
            Text(
                localizedOptionLabel(job.category).ifBlank { stringResource(Res.string.jobs_untitled_service) },
                color = secondaryText, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        val negative = job.status in setOf("CANCELLED", "CANCELED") || job.invitationStatus == "DECLINED"
        val positive = job.status in setOf("OPEN", "BOOKED") || job.invitationStatus == "ACCEPTED"
        Surface(
            shape = RoundedCornerShape(50),
            color = when { negative -> lightRed; positive -> tealTint; else -> softSurface }
        ) {
            Text(
                requestStatus(job, role), Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                color = when { negative -> errorRed; positive -> primary; else -> secondaryText },
                fontSize = 11.sp, fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
internal fun RequestIdentity(
    job: JobRequest,
    role: JobsRole,
    provider: Provider? = null,
    onProviderClick: (() -> Unit)? = null,
    customer: CustomerProfileUiState? = null
) {
    if (role == JobsRole.CUSTOMER && job.kind == JobsTab.POSTED) {
        Text(stringResource(Res.string.jobs_card_your_posted_job), color = secondaryText, fontSize = 13.sp)
        return
    }
    val name = if (role == JobsRole.PROVIDER) {
        customer?.profile?.fullName?.takeIf { it.isNotBlank() }
            ?: job.customerName.ifBlank { stringResource(Res.string.jobs_customer) }
    } else provider?.displayName() ?: job.providerName?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.jobs_service_provider)
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(
            if (onProviderClick != null && job.providerId != null) Modifier.clickable(onClick = onProviderClick) else Modifier
        ).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (role == JobsRole.PROVIDER && customer != null) {
            CustomerAvatar(customer, name, 42.dp)
        } else {
            Surface(shape = CircleShape, color = tealTint, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    if (provider != null) ProviderAvatar(provider, Modifier.fillMaxSize())
                    else Icon(painterResource(Res.drawable.person_icon), null, Modifier.size(22.dp), tint = primary)
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, color = text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(if (role == JobsRole.PROVIDER) Res.string.jobs_customer else Res.string.jobs_card_invited_provider),
                color = secondaryText, fontSize = 12.sp
            )
        }
        if (onProviderClick != null && job.providerId != null) {
            Icon(painterResource(Res.drawable.arrow), stringResource(Res.string.jobs_view_profile),
                Modifier.size(16.dp), tint = primary)
        }
    }
}

@Composable
internal fun RequestMetadata(icon: DrawableResource, value: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = secondaryText)
        Text(value, color = text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun requestCategoryIcon(category: String): DrawableResource = when (category.trim().lowercase()) {
    "plumbing", "plumber" -> Res.drawable.plumbing_icon
    "electrical", "electrician" -> Res.drawable.electrician_icon
    "cleaning" -> Res.drawable.cleaning_icon
    "painting" -> Res.drawable.painting_icon
    "carpentry" -> Res.drawable.carpenting_icon
    else -> Res.drawable.job_icon
}

@Composable
internal fun requestStatus(job: JobRequest, role: JobsRole): String = stringResource(
    when {
        job.status in setOf("CANCELLED", "CANCELED") -> Res.string.marketplace_status_cancelled
        job.status == "COMPLETED" -> Res.string.provider_job_completed
        job.status.uppercase() in setOf("COMPLETION_PENDING", "UNDER_REVIEW") -> Res.string.jobs_waiting_for_confirmation
        job.bookingId != null && job.status == "CONFIRMED" -> Res.string.provider_job_confirmed
        job.bookingId != null && job.status == "IN_PROGRESS" -> Res.string.provider_job_in_progress
        job.bookingId != null -> Res.string.provider_jobs_active
        job.invitationStatus == "EXPIRED" || job.status == "EXPIRED" -> Res.string.provider_job_expired
        job.invitationStatus == "WITHDRAWN" || job.status == "WITHDRAWN" -> Res.string.provider_job_withdrawn
        job.status == "BOOKED" -> Res.string.marketplace_status_booked
        job.invitationStatus == "DECLINED" -> Res.string.marketplace_status_declined
        job.invitationStatus == "ACCEPTED" -> Res.string.marketplace_status_accepted
        job.status == "DRAFT" -> Res.string.marketplace_status_draft
        job.status == "AWAITING_POSTING_FEE" -> Res.string.marketplace_status_awaiting_fee
        job.kind == JobsTab.POSTED -> Res.string.jobs_list_open
        role == JobsRole.CUSTOMER -> Res.string.jobs_list_waiting
        else -> Res.string.jobs_list_received
    }
)

@Composable
internal fun requestBudget(job: JobRequest): String = when {
    job.bookingId != null && job.budgetMin.isNotBlank() -> stringResource(Res.string.provider_job_price, job.budgetMin)
    job.budgetMin.isNotBlank() && job.budgetMax.isNotBlank() -> stringResource(Res.string.jobs_list_budget_range, job.budgetMin, job.budgetMax)
    job.budgetMin.isNotBlank() -> stringResource(Res.string.jobs_list_budget_from, job.budgetMin)
    job.budgetMax.isNotBlank() -> stringResource(Res.string.jobs_list_budget_up_to, job.budgetMax)
    else -> stringResource(Res.string.jobs_list_not_specified)
}

@Composable
internal fun requestSchedule(job: JobRequest): String = listOf(
    job.preferredDate.takeIf { it.isNotBlank() }?.let { formatDisplayDate(it) },
    job.timeWindow.takeIf { it.isNotBlank() }?.let { formatPreferredTime(it) }
).filterNotNull().joinToString(" · ")
