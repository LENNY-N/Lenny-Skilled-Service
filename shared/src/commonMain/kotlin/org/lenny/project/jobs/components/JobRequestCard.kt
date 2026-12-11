package org.lenny.project.jobs.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.JobRequest
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.model.JobsTab
import org.lenny.project.jobs.domain.model.isClosedProviderApplication
import org.lenny.project.theme.*
import org.lenny.project.utils.formatDisplayDate
import org.lenny.project.utils.formatPreferredTime
import org.lenny.project.utils.localizedOptionLabel

@Composable
fun CustomerJobRequestCard(job: JobRequest, onClick: () -> Unit, modifier: Modifier = Modifier,
    provider: Provider? = null, onProviderClick: (() -> Unit)? = null, isBlocked: Boolean = false) {
    JobRequestCard(job, JobsRole.CUSTOMER, onClick, modifier, provider, onProviderClick, isBlocked = isBlocked)
}

@Composable
fun ProviderJobRequestCard(
    job: JobRequest,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customer: CustomerProfileUiState? = null,
    isBlocked: Boolean = false
) {
    JobRequestCard(job, JobsRole.PROVIDER, onClick, modifier, customer = customer, isBlocked = isBlocked)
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
    customer: CustomerProfileUiState? = null,
    isBlocked: Boolean = false
) {
    val (statusBgColor, statusTextColor) = requestStatusColors(job, isBlocked)
    val (monthLabel, dayLabel) = rememberDateBadgeParts(job.preferredDate)
    val formattedTime = job.timeWindow.takeIf { it.isNotBlank() }?.let { formatPreferredTime(it) }.orEmpty()

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top section: Date badge + Category/Status + Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .size(width = 50.dp, height = 54.dp)
                            .background(color = softSurface, shape = RoundedCornerShape(12.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (monthLabel != null && dayLabel != null) {
                            Text(
                                text = monthLabel.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = statusTextColor,
                                lineHeight = 13.sp
                            )
                            Text(
                                text = dayLabel,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = text,
                                lineHeight = 22.sp
                            )
                        } else {
                            Icon(
                                painter = painterResource(Res.drawable.calendar_icon),
                                contentDescription = null,
                                tint = secondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(requestCategoryIcon(job.category)),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = secondaryText
                                )
                                Text(
                                    text = localizedOptionLabel(job.category)
                                        .ifBlank { stringResource(Res.string.jobs_untitled_service) },
                                    color = secondaryText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = statusBgColor
                            ) {
                                Text(
                                    text = requestStatus(job, role, isBlocked),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    color = statusTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        Text(
                            text = job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                            color = text,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Identity row: Avatar + Name · Role
                RequestCardIdentityRow(
                    job = job,
                    role = role,
                    provider = provider,
                    onProviderClick = onProviderClick,
                    customer = customer
                )

                // Location & Time window
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequestCardMetaRow(
                        icon = Res.drawable.location_icon,
                        value = job.location.ifBlank { stringResource(Res.string.jobs_list_not_specified) }
                    )
                    RequestCardMetaRow(
                        icon = Res.drawable.time_icon,
                        value = formattedTime.ifBlank { stringResource(Res.string.jobs_list_not_specified) }
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = border)

            // Footer: Budget & View Details >
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).widthIn(min = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(when {
                            job.bookingId != null -> Res.string.provider_agreed_price
                            role == JobsRole.CUSTOMER -> Res.string.jobs_list_your_budget
                            else -> Res.string.jobs_list_customer_budget
                        }),
                        color = secondaryText,
                        fontSize = 11.sp
                    )
                    Text(
                        text = requestBudget(job),
                        color = text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.home_view_details),
                        color = primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        painter = painterResource(Res.drawable.dropdown_icon),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(270f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun requestStatusColors(job: JobRequest, isBlocked: Boolean = false): Pair<Color, Color> {
    if (isBlocked) return lightRed to errorRed
    val status = job.status.uppercase()
    val invitation = job.invitationStatus?.uppercase()
    return when {
        job.isClosedProviderApplication && job.myProposalStatus?.uppercase() == "WITHDRAWN" -> softSurface to secondaryText
        job.isClosedProviderApplication -> lightRed to errorRed
        status in setOf("CANCELLED", "CANCELED", "EXPIRED") ||
            invitation in setOf("DECLINED", "EXPIRED") -> lightRed to errorRed

        status in setOf("DRAFT", "WITHDRAWN") ||
            invitation == "WITHDRAWN" -> softSurface to secondaryText

        status in setOf("COMPLETION_PENDING", "UNDER_REVIEW", "AWAITING_POSTING_FEE") ->
            starYellow.copy(alpha = 0.16f) to brown

        status in setOf("OPEN", "BOOKED", "CONFIRMED", "IN_PROGRESS", "COMPLETED") ||
            invitation == "ACCEPTED" ||
            job.bookingId != null ||
            job.kind == JobsTab.POSTED -> tealTint to primary

        else -> starYellow.copy(alpha = 0.16f) to brown
    }
}

@Composable
private fun rememberDateBadgeParts(rawDate: String): Pair<String?, String?> {
    if (rawDate.isBlank()) return null to null
    val formatted = formatDisplayDate(rawDate)
    val match = Regex("^([A-Za-z]{3})\\s+(\\d{1,2})(?:,\\s*\\d{4})?$").matchEntire(formatted)
    return match?.groupValues?.get(1) to match?.groupValues?.get(2)?.padStart(2, '0')
}

@Composable
private fun RequestCardIdentityRow(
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
    val roleLabel = stringResource(
        if (role == JobsRole.PROVIDER) Res.string.jobs_customer else Res.string.jobs_card_invited_provider
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onProviderClick != null && job.providerId != null) Modifier.clickable(onClick = onProviderClick) else Modifier
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (role == JobsRole.PROVIDER && customer != null) {
            CustomerAvatar(customer, name, 34.dp)
        } else {
            Surface(shape = CircleShape, color = tealTint, modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    if (provider != null) ProviderAvatar(provider, Modifier.fillMaxSize())
                    else Icon(painterResource(Res.drawable.person_icon), null, Modifier.size(18.dp), tint = primary)
                }
            }
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = text, fontWeight = FontWeight.Medium)) {
                        append(name)
                    }
                    withStyle(SpanStyle(color = secondaryText, fontWeight = FontWeight.Normal)) {
                        append(" · $roleLabel")
                    }
                },
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RequestCardMetaRow(icon: DrawableResource, value: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), null, Modifier.size(16.dp), tint = secondaryText)
        Text(
            text = value,
            color = secondaryText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
        val negative = job.isClosedProviderApplication || job.status in setOf("CANCELLED", "CANCELED") || job.invitationStatus == "DECLINED"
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
//            Icon(painterResource(Res.drawable.arrow), stringResource(Res.string.jobs_view_profile),
//                Modifier.size(16.dp), tint = primary)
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

internal fun requestCategoryIcon(category: String): DrawableResource = when (category.trim().lowercase()) {
    "plumbing", "plumber" -> Res.drawable.plumbing_icon
    "electrical", "electrician" -> Res.drawable.electrician_icon
    "cleaning" -> Res.drawable.cleaning_icon
    "painting" -> Res.drawable.painting_icon
    "carpentry" -> Res.drawable.carpenting_icon
    else -> Res.drawable.job_icon
}

@Composable
internal fun requestStatus(job: JobRequest, role: JobsRole, isBlocked: Boolean = false): String = stringResource(
    when {
        isBlocked -> Res.string.messages_blocked_badge
        role == JobsRole.PROVIDER && job.isClosedProviderApplication -> when (job.myProposalStatus?.uppercase()) {
            "REJECTED" -> Res.string.provider_proposal_not_selected
            "WITHDRAWN" -> Res.string.provider_job_withdrawn
            else -> Res.string.provider_job_expired
        }
        job.status in setOf("CANCELLED", "CANCELED") -> Res.string.marketplace_status_cancelled
        job.status == "COMPLETED" -> Res.string.provider_job_completed
        job.status.uppercase() == "COMPLETION_PENDING" -> Res.string.jobs_waiting_for_confirmation
        job.status.uppercase() == "UNDER_REVIEW" -> Res.string.jobs_under_review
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
