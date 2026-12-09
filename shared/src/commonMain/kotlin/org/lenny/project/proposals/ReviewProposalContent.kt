package org.lenny.project.proposals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.JobsLoadError
import org.lenny.project.jobs.components.ProposalFormSkeleton
import org.lenny.project.jobs.components.requestBudget
import org.lenny.project.jobs.domain.model.JobProposal
import org.lenny.project.jobs.domain.model.acceptsProposals
import org.lenny.project.proposals.presentation.*
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.rememberRelativeTimeText
import kotlin.math.roundToLong

@Composable
internal fun ReviewProposalContent(
    state: JobProposalsUiState,
    onEvent: (JobProposalsUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val job = state.job
    val proposal = state.submittedProposal
    val canWithdraw = !state.isLoading && !state.loadFailed &&
        job?.acceptsProposals == true && proposal != null && proposal.status in setOf("PENDING", "SUBMITTED")
    var confirmWithdraw by remember(proposal?.id) { mutableStateOf(false) }

    if (confirmWithdraw) {
        AlertDialog(
            onDismissRequest = { confirmWithdraw = false },
            title = { Text(stringResource(Res.string.marketplace_withdraw_proposal_title)) },
            text = { Text(stringResource(Res.string.marketplace_withdraw_proposal_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmWithdraw = false
                        onEvent(JobProposalsUiEvent.Withdraw)
                    }
                ) {
                    Text(stringResource(Res.string.marketplace_withdraw_proposal), color = errorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWithdraw = false }) {
                    Text(stringResource(Res.string.marketplace_keep_proposal))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.statusBarsPadding().imePadding(),
        containerColor = background,
        topBar = { TopBar(stringResource(Res.string.marketplace_review_proposal_title), onBack) },
        bottomBar = {
            if (canWithdraw) {
                Surface(color = background) {
                    OutlinedButton(
                        onClick = { confirmWithdraw = true },
                        enabled = !state.isSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, errorRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = errorRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .heightIn(min = 52.dp)
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = errorRed
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            stringResource(
                                if (state.isSubmitting) Res.string.marketplace_withdrawing_proposal
                                else Res.string.marketplace_withdraw_proposal
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        when {
            state.isLoading -> Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                ProposalFormSkeleton()
            }
            state.loadFailed -> JobsLoadError(
                { onEvent(JobProposalsUiEvent.Refresh) },
                Modifier.fillMaxSize().padding(padding)
            )
            proposal == null && state.submittedWithoutLocalDetails -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                job?.let {
                    ProposalSection {
                        Text(
                            it.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                            color = text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                ProposalSection {
                    ProposalHint(stringResource(Res.string.marketplace_proposal_unavailable_locally))
                }
            }
            proposal == null -> Column(Modifier.padding(padding).padding(24.dp)) {
                Text(stringResource(Res.string.marketplace_request_unavailable), color = secondaryText)
            }
            else -> SubmittedProposalDetailsBody(
                proposal = proposal,
                jobTitle = job?.title.orEmpty(),
                customerBudget = job?.let { requestBudget(it) },
                state = state,
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        }
    }
}

@Composable
private fun SubmittedProposalDetailsBody(
    proposal: JobProposal,
    jobTitle: String,
    customerBudget: String?,
    state: JobProposalsUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ProposalSection {
            Text(
                jobTitle.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                color = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProposalStatusBadge(proposal.status)
                val submittedText = rememberRelativeTimeText(proposal.createdAt)
                if (submittedText.isNotBlank()) {
                    Text(
                        stringResource(Res.string.marketplace_proposal_submitted_at, submittedText),
                        color = secondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (proposal.weeklyOccurrences > 1 || state.isWeeklyEligible) {
            ProposalSection {
                ProposalLabel(stringResource(Res.string.weekly_sessions_label))
                ReadOnlyProposalField(
                    value = stringResource(
                        if (proposal.weeklyOccurrences == 1) Res.string.weekly_session_count_one
                        else Res.string.weekly_session_count_many,
                        proposal.weeklyOccurrences
                    )
                )
            }
        }

        ProposalSection {
            ProposalLabel(
                if (proposal.weeklyOccurrences > 1 || state.isWeeklyEligible) {
                    stringResource(Res.string.weekly_series_total_price_label, proposal.weeklyOccurrences)
                } else {
                    stringResource(Res.string.provider_proposed_price)
                }
            )
            ReadOnlyProposalField(
                value = proposal.proposedPrice.roundToLong().toString(),
                prefix = stringResource(Res.string.provider_currency)
            )
            if (!customerBudget.isNullOrBlank()) {
                ProposalHint(stringResource(Res.string.provider_customer_budget_hint, customerBudget))
            }
        }

        ProposalSection {
            ProposalLabel(stringResource(Res.string.provider_expected_duration))
            ReadOnlyProposalField(value = proposal.expectedTimeline)
        }

        ProposalSection {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ProposalLabel(stringResource(Res.string.provider_message_to_customer))
                Text(
                    stringResource(Res.string.provider_visible_on_review),
                    color = secondaryText,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            ReadOnlyProposalField(
                value = proposal.providerMessage,
                minHeight = 112.dp
            )
            ProposalHint(stringResource(Res.string.provider_message_hint))
        }

        if (!proposal.conditions.isNullOrBlank()) {
            ProposalSection {
                ProposalLabel(stringResource(Res.string.marketplace_proposal_conditions))
                ReadOnlyProposalField(value = proposal.conditions)
            }
        }

        ProposalFeedback(state)
    }
}

@Composable
private fun ReadOnlyProposalField(
    value: String,
    prefix: String? = null,
    minHeight: androidx.compose.ui.unit.Dp = 52.dp
) {
    Surface(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = minHeight),
        shape = RoundedCornerShape(10.dp),
        color = surface,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = if (minHeight > 52.dp) Alignment.Top else Alignment.CenterVertically
        ) {
            if (!prefix.isNullOrBlank()) {
                Text(prefix, color = secondaryText, style = MaterialTheme.typography.bodyLarge)
            }
            Text(value, color = text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ProposalStatusBadge(status: String) {
    val isNegative = status in setOf("REJECTED", "WITHDRAWN", "EXPIRED")
    val isPositive = status in setOf("PENDING", "SUBMITTED", "ACCEPTED")
    val label = when (status) {
        "ACCEPTED" -> Res.string.marketplace_proposal_status_accepted
        "REJECTED" -> Res.string.provider_proposal_not_selected
        "WITHDRAWN" -> Res.string.marketplace_proposal_status_withdrawn
        "EXPIRED" -> Res.string.marketplace_proposal_status_expired
        else -> Res.string.marketplace_proposal_status_pending
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = when {
            isNegative -> lightRed
            isPositive -> tealTint
            else -> softSurface
        }
    ) {
        Text(
            text = stringResource(label),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = when {
                isNegative -> errorRed
                isPositive -> primary
                else -> secondaryText
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}
