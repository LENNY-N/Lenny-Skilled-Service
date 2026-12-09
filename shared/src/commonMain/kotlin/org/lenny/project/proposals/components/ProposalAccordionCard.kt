package org.lenny.project.proposals.components

import lenny.shared.generated.resources.ui_rating_with_reviews
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_etb_value
import lenny.shared.generated.resources.jobs_view_profile
import lenny.shared.generated.resources.proposals_accept_proposal
import lenny.shared.generated.resources.proposals_additional_conditions
import lenny.shared.generated.resources.proposals_hide_details
import lenny.shared.generated.resources.proposals_provider_s_message
import lenny.shared.generated.resources.proposals_view_details
import lenny.shared.generated.resources.weekly_session_count_many
import lenny.shared.generated.resources.weekly_total_price_value
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.home.Proposal
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.theme.*

@Composable
fun ProposalAccordionCard(
    proposal: Proposal,
    onToggleExpand: () -> Unit,
    onOpenDetails: () -> Unit,
    onViewProfile: () -> Unit,
    onAcceptProposal: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row (Avatar, Details, Price, Toggle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Avatar with verified badge
                Box(modifier = Modifier.size(46.dp)) {
                    ProviderAvatar(
                        provider = proposal.provider,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(tealTint),
                        showInitial = true,
                        initialSize = 18.sp
                    )

                    if (proposal.provider.isVerified) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Provider Name, Trade & Star Rating
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = proposal.provider.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = text
                    )

                    Spacer(Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = proposal.provider.trade,
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                        Text(
                            text = "★",
                            fontSize = 11.sp,
                            color = Color(0xFFF59E0B)
                        )
                        Text(
                            text = pluralStringResource(Res.plurals.ui_rating_with_reviews, proposal.provider.reviewCount, proposal.provider.rating, proposal.provider.reviewCount),
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    }
                }

                // Price + Expected Timeline + Toggle Link
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (proposal.weeklyOccurrences > 1) {
                            stringResource(Res.string.weekly_total_price_value, proposal.proposedPrice)
                        } else {
                            stringResource(Res.string.jobs_etb_value, proposal.proposedPrice)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = text
                    )

                    if (proposal.weeklyOccurrences > 1) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                Res.string.weekly_session_count_many,
                                proposal.weeklyOccurrences
                            ),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primary
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = "🕒 ${proposal.expectedTimeline}",
                        fontSize = 11.sp,
                        color = secondaryText
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = if (proposal.isExpanded) stringResource(Res.string.proposals_hide_details) else stringResource(Res.string.proposals_view_details),
                        fontSize = 11.sp,
                        color = secondaryText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // ─── Expanded Sub-Sections ───
            if (proposal.isExpanded) {
                HorizontalDivider(color = border)

                // Sub-card 1: Provider's Message
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = softSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.proposals_provider_s_message),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = secondaryText,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "“${proposal.providerMessage}”",
                            fontSize = 12.sp,
                            color = text,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Sub-card 2: Additional Conditions
                if (proposal.additionalConditions.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = softSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.proposals_additional_conditions),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = secondaryText,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "“${proposal.additionalConditions}”",
                                fontSize = 12.sp,
                                color = text,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDetails,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = text),
                        border = BorderStroke(1.dp, border),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(stringResource(Res.string.jobs_view_profile), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = onAcceptProposal,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(42.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("✓", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(Res.string.proposals_accept_proposal), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
