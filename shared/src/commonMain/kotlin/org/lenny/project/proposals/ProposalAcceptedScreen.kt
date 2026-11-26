package org.lenny.project.proposals

import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_verified_provider
import lenny.shared.generated.resources.jobs_view_job
import lenny.shared.generated.resources.proposals_agreed_rate
import lenny.shared.generated.resources.proposals_back_to_home
import lenny.shared.generated.resources.proposals_complete_the_job
import lenny.shared.generated.resources.proposals_conditions
import lenny.shared.generated.resources.proposals_confirm_satisfactory_completion_and_settle_payment_according_to_the_agreed
import lenny.shared.generated.resources.proposals_contact_provider
import lenny.shared.generated.resources.proposals_coordinate_arrival
import lenny.shared.generated.resources.proposals_coordinate_arrival_direct
import lenny.shared.generated.resources.proposals_coordinate_arrival_with_value_via_in_app_message
import lenny.shared.generated.resources.proposals_job_label
import lenny.shared.generated.resources.proposals_next_steps
import lenny.shared.generated.resources.proposals_other_proposals_for_this_job_are_now_closed_only_one_provider_can_be_active
import lenny.shared.generated.resources.proposals_proposal_accepted
import lenny.shared.generated.resources.proposals_schedule
import lenny.shared.generated.resources.proposals_selected_provider
import lenny.shared.generated.resources.proposals_service_execution
import lenny.shared.generated.resources.proposals_service_is_carried_out_on_the_agreed_schedule
import lenny.shared.generated.resources.proposals_you_and_the_provider_can_now_continue_with_the_agreed_service_details
import lenny.shared.generated.resources.star_icon
import lenny.shared.generated.resources.ui_rating_reviews_experience

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_main_icon
import lenny.shared.generated.resources.info_icon
import org.lenny.project.home.Provider
import org.lenny.project.jobs.components.*
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.theme.*

data class AcceptedProposalDetails(
    val providerName: String,
    val providerTrade: String,
    val providerRating: Float,
    val providerVerified: Boolean,
    val agreedRate: String,
    val schedule: String,
    val conditions: String,
    val jobTitle: String = "",
    val providerId: String = "",
    val providerPhotoUrl: String? = null,
    val providerPhotoPath: String? = null
)

@Composable
fun ProposalAcceptedScreen(
    details: AcceptedProposalDetails,
    onContactProvider: () -> Unit,
    onViewJob: () -> Unit,
    modifier: Modifier = Modifier,
    providerPhoto: DrawableResource? = null,
    showContact: Boolean = true,
    onBackToHome: (() -> Unit)? = null
) {
    Scaffold(
        modifier = modifier.statusBarsPadding(),
        containerColor = background,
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showContact) {
                        ConfirmationPrimaryButton(
                            title = stringResource(Res.string.proposals_contact_provider),
                            onClick = onContactProvider
                        )

                        ConfirmationSecondaryButton(
                            title = stringResource(Res.string.jobs_view_job),
                            onClick = onViewJob
                        )
                    } else {
                        ConfirmationPrimaryButton(
                            title = stringResource(Res.string.jobs_view_job),
                            onClick = onViewJob
                        )

                        onBackToHome?.let { goHome ->
                            ConfirmationSecondaryButton(
                                title = stringResource(Res.string.proposals_back_to_home),
                                onClick = goHome
                            )
                        }
                    }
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
                vertical = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Success banner
            item {
                ProposalAcceptedSuccessCard()
            }

            // Selected provider and agreement
            item {
                AcceptedProviderCard(
                    details = details,
                    photo = providerPhoto
                )
            }

            // Notice
            item {
                ProposalClosedNotice()
            }

            // Next steps
            item {
                ConfirmationCard {
                    Text(
                        text = stringResource(Res.string.proposals_next_steps),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryText
                    )

                    ConfirmationStepList(
                        steps = listOf(
                            ConfirmationStep(
                                number = 1,
                                title = stringResource(Res.string.proposals_coordinate_arrival),
                                description = stringResource(
                                    if (showContact) Res.string.proposals_coordinate_arrival_with_value_via_in_app_message
                                    else Res.string.proposals_coordinate_arrival_direct,
                                    details.providerName
                                ),
                                isActive = true
                            ),
                            ConfirmationStep(
                                number = 2,
                                title = stringResource(Res.string.proposals_service_execution),
                                description = stringResource(Res.string.proposals_service_is_carried_out_on_the_agreed_schedule)
                            ),
                            ConfirmationStep(
                                number = 3,
                                title = stringResource(Res.string.proposals_complete_the_job),
                                description = stringResource(Res.string.proposals_confirm_satisfactory_completion_and_settle_payment_according_to_the_agreed)
                            )
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ProposalAcceptedSuccessCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tealTint)
            .padding(
                horizontal = 22.dp,
                vertical = 28.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        ConfirmationSuccessIcon(
            icon = Res.drawable.right_main_icon,
            size = 58
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = stringResource(Res.string.proposals_proposal_accepted),
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = text,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(Res.string.proposals_you_and_the_provider_can_now_continue_with_the_agreed_service_details),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = secondaryText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AcceptedProviderCard(
    details: AcceptedProposalDetails,
    photo: DrawableResource?
) {
    ConfirmationCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.proposals_selected_provider),
                modifier = Modifier.weight(1f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryText
            )

        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(softSurface)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(50.dp)) {
                val avatarProvider = Provider(
                    id = details.providerId,
                    name = details.providerName,
                    hasPublicName = details.providerName.isNotBlank(),
                    trade = details.providerTrade,
                    rating = details.providerRating,
                    reviewCount = 0,
                    distanceKm = Float.NaN,
                    area = "",
                    hourlyRate = 0,
                    isVerified = details.providerVerified,
                    profilePhotoUrl = details.providerPhotoUrl,
                    profilePhotoPath = details.providerPhotoPath
                )
                ProviderAvatar(
                    provider = avatarProvider,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(tealTint),
                    samplePhoto = photo,
                    showInitial = true,
                    initialSize = 22.sp
                )

                if (details.providerVerified) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.right_main_icon),
                            contentDescription = stringResource(Res.string.jobs_verified_provider),
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = details.providerName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (details.providerTrade.isNotBlank()) {
                    Text(
                        text = details.providerTrade,
                        fontSize = 11.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (details.providerRating > 0f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.star_icon),
                            contentDescription = null,
                            tint = starYellow,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = pluralStringResource(
                                Res.plurals.ui_rating_reviews_experience,
                                0,
                                details.providerRating,
                                0
                            ).substringBefore(" ("),
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(softSurface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (details.jobTitle.isNotBlank()) {
                ConfirmationInfoRow(
                    label = stringResource(Res.string.proposals_job_label),
                    value = details.jobTitle
                )
            }

            ConfirmationInfoRow(
                label = stringResource(Res.string.proposals_agreed_rate),
                value = details.agreedRate
            )

            if (details.schedule.isNotBlank()) {
                ConfirmationInfoRow(
                    label = stringResource(Res.string.proposals_schedule),
                    value = details.schedule
                )
            }

            if (details.conditions.isNotBlank()) {
                ConfirmationInfoRow(
                    label = stringResource(Res.string.proposals_conditions),
                    value = details.conditions
                )
            }
        }
    }
}

@Composable
private fun ProposalClosedNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFFFFF3E1))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color(0xFFF2E0C0)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    Res.drawable.info_icon
                ),
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = Color(0xFF8B621D)
            )
        }

        Text(
            text = stringResource(Res.string.proposals_other_proposals_for_this_job_are_now_closed_only_one_provider_can_be_active),
            modifier = Modifier.weight(1f),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Color(0xFF6B4B22)
        )
    }
}
