package org.lenny.project.jobs

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_back_to_home
import lenny.shared.generated.resources.jobs_compare_ratings_chat_securely_and_accept_the_provider_of_your_choice
import lenny.shared.generated.resources.jobs_estimated_client_budget
import lenny.shared.generated.resources.jobs_job_posted_2
import lenny.shared.generated.resources.jobs_nearby_verified_providers_can_review_your_scope_and_requirements
import lenny.shared.generated.resources.jobs_next_steps
import lenny.shared.generated.resources.jobs_open_for_proposals
import lenny.shared.generated.resources.jobs_photo
import lenny.shared.generated.resources.jobs_posted_request_summary
import lenny.shared.generated.resources.jobs_providers_review_job
import lenny.shared.generated.resources.jobs_providers_send_their_proposed_price_timeline_and_conditions
import lenny.shared.generated.resources.jobs_receive_proposals
import lenny.shared.generated.resources.jobs_review_choose_provider
import lenny.shared.generated.resources.jobs_view_job
import lenny.shared.generated.resources.jobs_your_request_has_been_published_verified_providers_are_being_notified



import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_icon
import lenny.shared.generated.resources.right_main_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.jobs.components.ConfirmationCard
import org.lenny.project.jobs.components.ConfirmationPrimaryButton
import org.lenny.project.jobs.components.ConfirmationSecondaryButton
import org.lenny.project.jobs.components.ConfirmationStep
import org.lenny.project.jobs.components.ConfirmationStepList
import org.lenny.project.jobs.components.ConfirmationSuccessIcon
import org.lenny.project.theme.background
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text
import org.lenny.project.utils.TopBar

@Composable
fun JobPostedScreen(
    jobTitle: String,
    category: String,
    service: String,
    location: String,
    budget: String,
    onBack: () -> Unit,
    onViewJob: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier,
    jobPhoto: DrawableResource? = null
) {
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
        topBar = {
            TopBar(
                title = "",
                onBack = onBack
            )
        },
        bottomBar = {
            Surface(color = background) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ConfirmationPrimaryButton(
                        title = stringResource(Res.string.jobs_view_job),
                        onClick = onViewJob
                    )

                    ConfirmationSecondaryButton(
                        title = stringResource(Res.string.jobs_back_to_home),
                        onClick = onBackHome
                    )
                }
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Success card
            item {
                JobPostedSuccessCard(
                    onCheckIcon = Res.drawable.right_icon,
                    location = location
                )
            }

            // Posted job summary
            item {
                PostedRequestSummaryCard(
                    title = jobTitle,
                    category = category,
                    service = service,
                    location = location,
                    budget = budget,
                    photo = jobPhoto
                )
            }

            // Next steps
            item {
                ConfirmationCard {
                    Text(
                        text = stringResource(Res.string.jobs_next_steps),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )

                    ConfirmationStepList(
                        steps = listOf(
                            ConfirmationStep(
                                number = 1,
                                title = stringResource(Res.string.jobs_providers_review_job),
                                description = stringResource(Res.string.jobs_nearby_verified_providers_can_review_your_scope_and_requirements),
                                isActive = true
                            ),
                            ConfirmationStep(
                                number = 2,
                                title = stringResource(Res.string.jobs_receive_proposals),
                                description = stringResource(Res.string.jobs_providers_send_their_proposed_price_timeline_and_conditions)
                            ),
                            ConfirmationStep(
                                number = 3,
                                title = stringResource(Res.string.jobs_review_choose_provider),
                                description = stringResource(Res.string.jobs_compare_ratings_chat_securely_and_accept_the_provider_of_your_choice)
                            )
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun JobPostedSuccessCard(
    onCheckIcon: DrawableResource,
    location: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(softSurface)
    ) {
        // Decorative top-right circle
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 24.dp, y = (-24).dp)
                .size(105.dp)
                .clip(CircleShape)
                .background(tealTint)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 22.dp,
                    vertical = 22.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ConfirmationSuccessIcon(
                icon = onCheckIcon,
                size = 56
            )

            Surface(
                color = tealTint,
                shape = CircleShape
            ) {
                Text(
                    text = stringResource(Res.string.jobs_open_for_proposals),
                    modifier = Modifier.padding(
                        horizontal = 11.dp,
                        vertical = 5.dp
                    ),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
            }

            Text(
                text = stringResource(Res.string.jobs_job_posted_2),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

            Text(
                text = stringResource(Res.string.jobs_your_request_has_been_published_verified_providers_are_being_notified),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = secondaryText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PostedRequestSummaryCard(
    title: String,
    category: String,
    service: String,
    location: String,
    budget: String,
    modifier: Modifier = Modifier,
    photo: DrawableResource? = null
) {
    ConfirmationCard(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.jobs_posted_request_summary),
                modifier = Modifier.weight(1f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryText
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    text = location,
                    modifier = Modifier.padding(
                        horizontal = 7.dp,
                        vertical = 4.dp
                    ),
                    fontSize = 10.sp,
                    color = secondaryText,
                    maxLines = 1
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(softSurface),
                contentAlignment = Alignment.Center
            ) {
                if (photo != null) {
                    Image(
                        painter = painterResource(photo),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.jobs_photo),
                        color = secondaryText,
                        fontSize = 11.sp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "$category · $service",
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(softSurface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(Res.string.jobs_estimated_client_budget),
                fontSize = 9.sp,
                color = secondaryText
            )

            Text(
                text = budget,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )
        }
    }
}
