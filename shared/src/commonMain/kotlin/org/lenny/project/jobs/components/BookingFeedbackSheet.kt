package org.lenny.project.jobs.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.empty_star
import lenny.shared.generated.resources.jobs_review_already_submitted
import lenny.shared.generated.resources.jobs_review_comment_label
import lenny.shared.generated.resources.jobs_review_comment_placeholder
import lenny.shared.generated.resources.jobs_review_not_completed
import lenny.shared.generated.resources.jobs_review_submit_failed
import lenny.shared.generated.resources.jobs_review_submitted
import lenny.shared.generated.resources.jobs_select_rating
import lenny.shared.generated.resources.jobs_submit_review
import lenny.shared.generated.resources.jobs_submitting_review
import lenny.shared.generated.resources.right_main_icon
import lenny.shared.generated.resources.star_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.MarketplaceApiException
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.starYellow
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.TextScale

enum class FeedbackErrorReason {
    ALREADY_SUBMITTED,
    NOT_COMPLETED,
    GENERIC
}

data class BookingFeedbackUiState(
    val isSheetOpen: Boolean = false,
    val rating: Int = 0,
    val comment: String = "",
    val isSubmitting: Boolean = false,
    val errorReason: FeedbackErrorReason? = null,
    val isSubmitted: Boolean = false
)

internal fun Throwable.toFeedbackErrorReason(): FeedbackErrorReason = when ((this as? MarketplaceApiException)?.status) {
    409 -> FeedbackErrorReason.ALREADY_SUBMITTED
    400 -> FeedbackErrorReason.NOT_COMPLETED
    else -> FeedbackErrorReason.GENERIC
}

@Composable
fun BookingFeedbackActionBar(
    actionLabel: String,
    isSubmitted: Boolean,
    onOpenFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = surface,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (isSubmitted) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = tealTint
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.right_main_icon),
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.jobs_review_submitted),
                            color = primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Button(
                    onClick = onOpenFeedback,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.star_icon),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingFeedbackSheet(
    title: String,
    subtitle: String,
    state: BookingFeedbackUiState,
    onRatingSelected: (Int) -> Unit,
    onCommentChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!state.isSheetOpen) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.jobs_select_rating),
                        style = MaterialTheme.typography.labelLarge,
                        color = text
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            12.dp,
                            Alignment.CenterHorizontally
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (star in 1..5) {
                            val selected = star <= state.rating
                            Icon(
                                painter = painterResource(if (selected) Res.drawable.star_icon else Res.drawable.empty_star),
                                contentDescription = "$star",
                                tint = if (selected) starYellow else border,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable(
                                        enabled = !state.isSubmitting,
                                        role = Role.RadioButton
                                    ) { onRatingSelected(star) }
                                    .padding(4.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    value = state.comment,
                    onValueChange = onCommentChanged,
                    enabled = !state.isSubmitting,
                    label = { Text(stringResource(Res.string.jobs_review_comment_label)) },
                    placeholder = { Text(stringResource(Res.string.jobs_review_comment_placeholder)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                state.errorReason?.let { reason ->
                    val message = when (reason) {
                        FeedbackErrorReason.ALREADY_SUBMITTED -> stringResource(Res.string.jobs_review_already_submitted)
                        FeedbackErrorReason.NOT_COMPLETED -> stringResource(Res.string.jobs_review_not_completed)
                        FeedbackErrorReason.GENERIC -> stringResource(Res.string.jobs_review_submit_failed)
                    }
                    Text(
                        text = message,
                        color = errorRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = onSubmit,
                    enabled = state.rating in 1..5 && !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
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
                            text = stringResource(Res.string.jobs_submitting_review),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.jobs_submit_review),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
