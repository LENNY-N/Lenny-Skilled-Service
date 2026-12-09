package org.lenny.project.proposals

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.JobsLoadError
import org.lenny.project.jobs.components.ProposalFormSkeleton
import org.lenny.project.jobs.components.requestBudget
import org.lenny.project.jobs.domain.model.MAX_WEEKLY_OCCURRENCES
import org.lenny.project.jobs.domain.model.MIN_WEEKLY_OCCURRENCES
import org.lenny.project.jobs.domain.model.acceptsProposals
import org.lenny.project.proposals.presentation.*
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

@Composable
internal fun ProposalSubmissionContent(
    state: JobProposalsUiState,
    onEvent: (JobProposalsUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val job = state.job
    val canSubmit = !state.isLoading && !state.loadFailed &&
            job?.acceptsProposals == true &&
            state.submittedProposal == null &&
            !state.submittedWithoutLocalDetails
    Scaffold(
        modifier = modifier.statusBarsPadding().imePadding(), containerColor = background,
        topBar = { TopBar(stringResource(Res.string.marketplace_submit_proposal), onBack) },
        bottomBar = {
            if (canSubmit) Surface(color = background) {
                Button(
                    onClick = { onEvent(JobProposalsUiEvent.Submit) },
                    enabled = !state.isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)
                        .heightIn(min = 52.dp)
                ) {
                    if (state.isSubmitting) CircularProgressIndicator(
                        Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    else Icon(painterResource(Res.drawable.invite_icon), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(if (state.isSubmitting) Res.string.provider_proposal_sending else Res.string.provider_send_proposal))
                }
            }
        }
    ) { padding ->
        when {
            state.isLoading -> Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp)
            ) { ProposalFormSkeleton() }

            state.loadFailed -> JobsLoadError(
                { onEvent(JobProposalsUiEvent.Refresh) },
                Modifier.fillMaxSize().padding(padding)
            )

            job == null || !job.acceptsProposals || state.submittedProposal != null || state.submittedWithoutLocalDetails ->
                Column(Modifier.padding(padding).padding(24.dp)) {
                    Text(
                        stringResource(Res.string.marketplace_request_unavailable),
                        color = secondaryText
                    )
                }

            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ProposalSection {
                    Text(
                        job.title.ifBlank { stringResource(Res.string.jobs_untitled_service) },
                        color = text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (state.isWeeklyEligible) {
                    ProposalSection {
                        ProposalLabel(
                            stringResource(Res.string.weekly_sessions_label),
                            isRequired = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onEvent(
                                        JobProposalsUiEvent.WeeklyOccurrencesChanged(
                                            state.weeklyOccurrences - 1
                                        )
                                    )
                                },
                                enabled = !state.isSubmitting && state.weeklyOccurrences > MIN_WEEKLY_OCCURRENCES,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier.size(44.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("−", style = MaterialTheme.typography.titleMedium, color = text)
                            }
                            Text(
                                text = stringResource(
                                    if (state.weeklyOccurrences == 1) Res.string.weekly_session_count_one
                                    else Res.string.weekly_session_count_many,
                                    state.weeklyOccurrences
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = text
                            )
                            OutlinedButton(
                                onClick = {
                                    onEvent(
                                        JobProposalsUiEvent.WeeklyOccurrencesChanged(
                                            state.weeklyOccurrences + 1
                                        )
                                    )
                                },
                                enabled = !state.isSubmitting && state.weeklyOccurrences < MAX_WEEKLY_OCCURRENCES,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier.size(44.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("+", style = MaterialTheme.typography.titleMedium, color = text)
                            }
                        }
                        ProposalHint(stringResource(Res.string.weekly_sessions_range_hint))
                    }
                }
                ProposalSection {
                    ProposalLabel(
                        if (state.isWeeklyEligible) {
                            stringResource(Res.string.weekly_series_total_price_label, state.weeklyOccurrences)
                        } else {
                            stringResource(Res.string.provider_proposed_price)
                        },
                        isRequired = true
                    )
                    OutlinedTextField(
                        value = state.price,
                        onValueChange = { onEvent(JobProposalsUiEvent.PriceChanged(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSubmitting,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        prefix = {
                            Text(
                                stringResource(Res.string.provider_currency),
                                color = secondaryText
                            )
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    ProposalHint(
                        if (state.isWeeklyEligible) {
                            stringResource(
                                Res.string.weekly_series_total_price_hint,
                                state.weeklyOccurrences,
                                requestBudget(job)
                            )
                        } else {
                            stringResource(
                                Res.string.provider_customer_budget_hint,
                                requestBudget(job)
                            )
                        }
                    )
                }
                ProposalSection {
                    ProposalLabel(
                        stringResource(Res.string.provider_expected_duration),
                        isRequired = true
                    )
                    OutlinedTextField(
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        value = state.timeline,
                        onValueChange = { onEvent(JobProposalsUiEvent.TimelineChanged(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSubmitting,
                        singleLine = true,
                        placeholder = {
                            Text(
                                stringResource(Res.string.provider_duration_hint),
                                color = secondaryText
                            )
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
                ProposalSection {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProposalLabel(
                            stringResource(Res.string.provider_message_to_customer),
                            true
                        )
                        Text(
                            stringResource(Res.string.provider_visible_on_review),
                            color = secondaryText,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedTextField(
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        value = state.message,
                        onValueChange = { onEvent(JobProposalsUiEvent.MessageChanged(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSubmitting,
                        minLines = 4,
                        shape = RoundedCornerShape(10.dp)
                    )
                    ProposalHint(stringResource(Res.string.provider_message_hint))
                }
                ProposalFeedback(state)
            }
        }
    }
}

@Composable
internal fun ProposalSection(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = surface, shape = RoundedCornerShape(16.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun ProposalLabel(label: String, isRequired: Boolean? = null) {
    Row(modifier = Modifier) {

        Text(
            label,
            color = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        if (isRequired == true) {
            Text(
                "*",
                color = errorRed,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

}

@Composable
internal fun ProposalHint(label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(Res.drawable.info_icon),
            null,
            Modifier.size(15.dp),
            tint = secondaryText
        )
        Text(label, color = secondaryText, style = MaterialTheme.typography.bodySmall)
    }
}
