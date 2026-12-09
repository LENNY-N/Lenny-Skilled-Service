package org.lenny.project.jobs.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.jobs_report_category_fraud
import lenny.shared.generated.resources.jobs_report_category_harassment
import lenny.shared.generated.resources.jobs_report_category_inappropriate
import lenny.shared.generated.resources.jobs_report_category_label
import lenny.shared.generated.resources.jobs_report_category_late_arrival
import lenny.shared.generated.resources.jobs_report_category_no_show
import lenny.shared.generated.resources.jobs_report_category_other
import lenny.shared.generated.resources.jobs_report_category_safety
import lenny.shared.generated.resources.jobs_report_category_spam
import lenny.shared.generated.resources.jobs_report_description_label
import lenny.shared.generated.resources.jobs_report_description_placeholder
import lenny.shared.generated.resources.jobs_report_description_required
import lenny.shared.generated.resources.jobs_report_ok
import lenny.shared.generated.resources.jobs_report_submit
import lenny.shared.generated.resources.jobs_report_submit_failed
import lenny.shared.generated.resources.jobs_report_submitted_message
import lenny.shared.generated.resources.jobs_report_submitted_title
import lenny.shared.generated.resources.jobs_report_submitting
import lenny.shared.generated.resources.jobs_report_subtitle
import lenny.shared.generated.resources.jobs_report_title
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.ReportCategory
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.TextScale

const val MAX_REPORT_DESCRIPTION_LENGTH = 2000

enum class ReportErrorReason {
    VALIDATION,
    GENERIC
}

data class BookingReportUiState(
    val isSheetOpen: Boolean = false,
    val selectedCategory: ReportCategory = ReportCategory.OTHER,
    val description: String = "",
    val isSubmitting: Boolean = false,
    val errorReason: ReportErrorReason? = null,
    val showSubmittedConfirmation: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportIssueSheet(
    state: BookingReportUiState,
    onCategorySelected: (ReportCategory) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    onDismissConfirmation: () -> Unit
) {
    if (state.showSubmittedConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissConfirmation,
            title = { Text(stringResource(Res.string.jobs_report_submitted_title)) },
            text = { Text(stringResource(Res.string.jobs_report_submitted_message)) },
            confirmButton = {
                TextButton(onClick = onDismissConfirmation) {
                    Text(stringResource(Res.string.jobs_report_ok))
                }
            }
        )
    }

    if (!state.isSheetOpen) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trimmedLength = state.description.trim().length
    val isDescriptionValid = trimmedLength in 1..MAX_REPORT_DESCRIPTION_LENGTH

    ModalBottomSheet(
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = surface
    ) {
        TextScale {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.jobs_report_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                    Text(
                        text = stringResource(Res.string.jobs_report_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.jobs_report_category_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = text
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ReportCategory.entries.forEach { category ->
                            val selected = category == state.selectedCategory
                            FilterChip(
                                selected = selected,
                                onClick = { if (!state.isSubmitting) onCategorySelected(category) },
                                enabled = !state.isSubmitting,
                                label = { Text(category.label()) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tealTint,
                                    selectedLabelColor = primary
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    value = state.description,
                    onValueChange = { next ->
                        if (next.length <= MAX_REPORT_DESCRIPTION_LENGTH) {
                            onDescriptionChanged(next)
                        }
                    },
                    enabled = !state.isSubmitting,
                    label = { Text(stringResource(Res.string.jobs_report_description_label)) },
                    placeholder = { Text(stringResource(Res.string.jobs_report_description_placeholder)) },
                    supportingText = {
                        Text("${state.description.length}/$MAX_REPORT_DESCRIPTION_LENGTH")
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                state.errorReason?.let { reason ->
                    val message = when (reason) {
                        ReportErrorReason.VALIDATION -> stringResource(Res.string.jobs_report_description_required)
                        ReportErrorReason.GENERIC -> stringResource(Res.string.jobs_report_submit_failed)
                    }
                    Text(
                        text = message,
                        color = errorRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = onSubmit,
                    enabled = isDescriptionValid && !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = errorRed,
                        contentColor = Color.White
                    )
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(Res.string.jobs_report_submitting),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.jobs_report_submit),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportCategory.label(): String = when (this) {
    ReportCategory.HARASSMENT -> stringResource(Res.string.jobs_report_category_harassment)
    ReportCategory.SAFETY -> stringResource(Res.string.jobs_report_category_safety)
    ReportCategory.SPAM -> stringResource(Res.string.jobs_report_category_spam)
    ReportCategory.FRAUD -> stringResource(Res.string.jobs_report_category_fraud)
    ReportCategory.INAPPROPRIATE_CONTENT -> stringResource(Res.string.jobs_report_category_inappropriate)
    ReportCategory.NO_SHOW -> stringResource(Res.string.jobs_report_category_no_show)
    ReportCategory.LATE_ARRIVAL -> stringResource(Res.string.jobs_report_category_late_arrival)
    ReportCategory.OTHER -> stringResource(Res.string.jobs_report_category_other)
}
