package org.lenny.project.proposals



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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.right_main_icon
import lenny.shared.generated.resources.verified_inline_status
import lenny.shared.generated.resources.info_icon

import org.lenny.project.jobs.components.*
import org.lenny.project.theme.*

data class AcceptedProposalDetails(
    val providerName: String,
    val providerTrade: String,
    val providerRating: Float,
    val providerVerified: Boolean,
    val agreedRate: String,
    val schedule: String,
    val conditions: String
)

@Composable
fun ProposalAcceptedScreen(
    details: AcceptedProposalDetails,
    onContactProvider: () -> Unit,
    onViewJob: () -> Unit,
    modifier: Modifier = Modifier,
    providerPhoto: DrawableResource? = null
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
                    ConfirmationPrimaryButton(
                        title = "Contact Provider",
                        onClick = onContactProvider
                    )

                    ConfirmationSecondaryButton(
                        title = "View Job",
                        onClick = onViewJob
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
                        text = "NEXT STEPS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryText
                    )

                    ConfirmationStepList(
                        steps = listOf(
                            ConfirmationStep(
                                number = 1,
                                title = "Coordinate Arrival",
                                description = "Coordinate arrival with ${details.providerName} via in-app message."
                            ),
                            ConfirmationStep(
                                number = 2,
                                title = "Service Execution",
                                description = "Service is carried out on the agreed schedule."
                            ),
                            ConfirmationStep(
                                number = 3,
                                title = "Complete the Job",
                                description = "Confirm satisfactory completion and settle payment according to the agreed terms."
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
            text = "Proposal Accepted",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = text,
            textAlign = TextAlign.Center
        )

        Text(
            text = "You and the provider can now continue with the agreed service details.",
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
                text = "SELECTED PROVIDER",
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
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(tealTint),
                contentAlignment = Alignment.Center
            ) {
                if (photo != null) {
                    Image(
                        painter = painterResource(photo),
                        contentDescription = details.providerName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = details.providerName
                            .take(1)
                            .uppercase(),
                        fontSize = 22.sp,
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = details.providerName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                Text(
                    text = details.providerTrade,
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(softSurface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            ConfirmationInfoRow(
                label = "Agreed Rate",
                value = details.agreedRate
            )

            ConfirmationInfoRow(
                label = "Schedule",
                value = details.schedule
            )

            ConfirmationInfoRow(
                label = "Conditions",
                value = details.conditions
            )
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
            text = "Other proposals for this job are now closed. Only one provider can be active for an open request.",
            modifier = Modifier.weight(1f),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Color(0xFF6B4B22)
        )
    }
}
