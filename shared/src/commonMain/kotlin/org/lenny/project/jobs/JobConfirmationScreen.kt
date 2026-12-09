package org.lenny.project.jobs

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_browse_more_providers
import lenny.shared.generated.resources.jobs_done
import lenny.shared.generated.resources.home_tab_home
import lenny.shared.generated.resources.jobs_invitation_sent
import lenny.shared.generated.resources.jobs_job_begins_and_you_release_payment_on_completion
import lenny.shared.generated.resources.jobs_job_posted
import lenny.shared.generated.resources.jobs_post_another_job
import lenny.shared.generated.resources.jobs_provider_accepts_and_confirms_the_appointment
import lenny.shared.generated.resources.jobs_provider_reviews_your_invitation_and_service_details
import lenny.shared.generated.resources.jobs_providers_see_your_job_posting_and_submit_proposals
import lenny.shared.generated.resources.jobs_review_proposals_and_select_your_preferred_provider
import lenny.shared.generated.resources.jobs_track_job_status
import lenny.shared.generated.resources.jobs_what_happens_next
import lenny.shared.generated.resources.jobs_your_invitation_has_been_sent_to_the_provider_you_ll_be_notified_when_they
import lenny.shared.generated.resources.jobs_your_job_has_been_posted_matching_providers_will_reach_out_with_proposals
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_icon_2
import lenny.shared.generated.resources.right_main_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.components.JobPrimaryButton
import org.lenny.project.theme.*

@Composable
fun JobConfirmationScreen(
    jobTitle: String,
    isInvitation: Boolean = true,
    onTrackJob: () -> Unit,
    onPostAnother: () -> Unit,
    onHome: (() -> Unit)? = null
) {
    val heading = if (isInvitation) stringResource(Res.string.jobs_invitation_sent) else stringResource(Res.string.jobs_job_posted)
    val subHeading = if (isInvitation)
        stringResource(Res.string.jobs_your_invitation_has_been_sent_to_the_provider_you_ll_be_notified_when_they)
    else
        stringResource(Res.string.jobs_your_job_has_been_posted_matching_providers_will_reach_out_with_proposals)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        onHome?.let { navigateHome ->
            TextButton(
                onClick = navigateHome,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = stringResource(Res.string.home_tab_home),
                    color = primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Success icon
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.right_main_icon),
                stringResource(Res.string.jobs_done),
                tint = primary,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = heading,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = text,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = subHeading,
            fontSize = 14.sp,
            color = secondaryText,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(10.dp))

        // Job title badge
        Surface(
            color = softSurface,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = jobTitle,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
        }

        Spacer(Modifier.weight(1f))

        // What happens next section
        Surface(
            color = surface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    stringResource(Res.string.jobs_what_happens_next),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                val steps = if (isInvitation) {
                    listOf(
                        "1" to stringResource(Res.string.jobs_provider_reviews_your_invitation_and_service_details),
                        "2" to stringResource(Res.string.jobs_provider_accepts_and_confirms_the_appointment),
                        "3" to stringResource(Res.string.jobs_job_begins_and_you_release_payment_on_completion)
                    )
                } else {
                    listOf(
                        "1" to stringResource(Res.string.jobs_providers_see_your_job_posting_and_submit_proposals),
                        "2" to stringResource(Res.string.jobs_review_proposals_and_select_your_preferred_provider),
                        "3" to stringResource(Res.string.jobs_job_begins_and_you_release_payment_on_completion)
                    )
                }

                steps.forEach { (step, description) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = step,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = description,
                            fontSize = 13.sp,
                            color = secondaryText,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Action buttons
        JobPrimaryButton(
            title = stringResource(Res.string.jobs_track_job_status),
            onClick = onTrackJob
        )

        Spacer(Modifier.height(10.dp))

        TextButton(
            onClick = onPostAnother,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isInvitation) stringResource(Res.string.jobs_browse_more_providers) else stringResource(Res.string.jobs_post_another_job),
                fontSize = 14.sp,
                color = primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
