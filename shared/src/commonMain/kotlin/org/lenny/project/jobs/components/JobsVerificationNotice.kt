package org.lenny.project.jobs.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.JobsVerificationRequirement

@Composable
fun JobsVerificationNotice(
    requirement: JobsVerificationRequirement,
    onVerificationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val underReview = requirement == JobsVerificationRequirement.UNDER_REVIEW
    val required = requirement == JobsVerificationRequirement.REQUIRED
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(when {
                underReview -> Res.string.jobs_verification_review_title
                required -> Res.string.jobs_verification_required_title
                else -> Res.string.jobs_verification_status_title
            }), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(when {
                underReview -> Res.string.jobs_verification_review_message
                required -> Res.string.jobs_verification_required_message
                else -> Res.string.jobs_verification_status_message
            }), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onVerificationClick) {
                Text(stringResource(if (required) Res.string.jobs_verification_complete
                    else Res.string.jobs_verification_view_status))
            }
        }
    }
}
