package org.lenny.project.proposals

import lenny.shared.generated.resources.ui_rating_reviews_experience
import lenny.shared.generated.resources.proposals_provider
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_etb
import lenny.shared.generated.resources.jobs_verified_provider
import lenny.shared.generated.resources.proposals_accept_proposal
import lenny.shared.generated.resources.proposals_address_remain_private_until_booking_is_confirmed
import lenny.shared.generated.resources.proposals_clarify_scope_timing_or_materials_directly
import lenny.shared.generated.resources.proposals_conditions_scope
import lenny.shared.generated.resources.proposals_decline
import lenny.shared.generated.resources.proposals_details
import lenny.shared.generated.resources.proposals_expected_timeline
import lenny.shared.generated.resources.proposals_for_posted_job
import lenny.shared.generated.resources.proposals_have_questions_about_this_quote
import lenny.shared.generated.resources.proposals_message_value
import lenny.shared.generated.resources.proposals_price_covers_labor_replacement_materials_if_required_will_be_discussed_befo
import lenny.shared.generated.resources.proposals_proposal_details
import lenny.shared.generated.resources.proposals_proposal_overview
import lenny.shared.generated.resources.proposals_proposed_price
import lenny.shared.generated.resources.proposals_provider_message
import lenny.shared.generated.resources.proposals_submitted_value
import lenny.shared.generated.resources.proposals_transparent_pricing_material_costs_are_confirmed_on_site_if_required
import lenny.shared.generated.resources.proposals_verified_provider
import lenny.shared.generated.resources.proposals_view_full_profile
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.document_icon
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.filter_icon
import lenny.shared.generated.resources.info_icon
import lenny.shared.generated.resources.main_location_icon
import lenny.shared.generated.resources.message_icon
import lenny.shared.generated.resources.password_icon
import lenny.shared.generated.resources.right_main_icon
import lenny.shared.generated.resources.star_icon
import lenny.shared.generated.resources.time_icon
import lenny.shared.generated.resources.verified_icon_2
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.Proposal
import org.lenny.project.home.Provider
import org.lenny.project.home.components.IconText
import org.lenny.project.home.components.IconTextRev
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar
import org.lenny.project.utils.rememberRelativeTimeText

@Composable
fun ProposalDetailsScreen(
    proposal: Proposal = mockSampleProposals.first(),
    onBack: () -> Unit = {},
    onViewFullProfile: (Provider) -> Unit = {},
    onViewJobDetails: () -> Unit = {},
    onMessageProvider: (Provider) -> Unit = {},
    onDecline: () -> Unit = {},
    onAcceptProposal: (Proposal) -> Unit = {},
    showDecline: Boolean = true,
    showMessage: Boolean = true
) {
    Scaffold(
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.proposals_proposal_details),
                onBack = onBack
            )
        },
        modifier = Modifier.statusBarsPadding(),
        bottomBar = {
            Surface(
                color = surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showDecline) OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = text),
                        border = BorderStroke(1.dp, border)
                    ) {
                        Text(
                            text = stringResource(Res.string.proposals_decline),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (proposal.canAccept) Button(
                        onClick = { onAcceptProposal(proposal) },
                        modifier = Modifier
                            .weight(2f)
                            .height(46.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = Color.White
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconText(
                                Res.drawable.right_main_icon,
                                tint = surface,
                                textColor = surface,
                                text = stringResource(Res.string.proposals_accept_proposal),
                                fontSize = 12,
                                fontWeight = FontWeight.SemiBold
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ─── 1. Provider Hero Card ───
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surface,
                    border = BorderStroke(1.dp, border),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Avatar with verified badge
                            Box(modifier = Modifier.size(54.dp)) {
                                ProviderAvatar(
                                    provider = proposal.provider,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(tealTint),
                                    showInitial = true,
                                    initialSize = 22.sp
                                )

                                if (proposal.provider.isVerified) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.right_main_icon),
                                            contentDescription = stringResource(Res.string.jobs_verified_provider),
                                            tint = surface,
                                            modifier = Modifier.size(12.dp)
                                        )

                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = proposal.provider.name,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = text
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = proposal.provider.trade,
                                        fontSize = 12.sp,
                                        color = secondaryText
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = softSurface
                                    ) {

                                        IconText(
                                            icon = Res.drawable.verified_icon_2,
                                            text = stringResource(Res.string.proposals_verified_provider),
                                            fontSize = 10,
                                            fontWeight = FontWeight.Medium,
                                            textColor = primary,
                                            tint = primary

                                        )
                                    }
                                }

                                IconText(
                                    icon = Res.drawable.star_icon,
                                    tint = starYellow,
                                    text = pluralStringResource(Res.plurals.ui_rating_reviews_experience, proposal.provider.reviewCount, proposal.provider.rating, proposal.provider.reviewCount),
                                    fontSize = 11,
                                    textColor = secondaryText
                                )

                            }
                        }

                        // View Full Profile Button
                        OutlinedButton(
                            onClick = { onViewFullProfile(proposal.provider) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = softSurface,
                                contentColor = text
                            ),
                            border = BorderStroke(1.dp, border)
                        ) {
                            IconTextRev(
                                text = stringResource(Res.string.proposals_view_full_profile),
                                fontSize = 12,
                                fontWeight = FontWeight.SemiBold,
                                icon = Res.drawable.dropdown_icon,
                                tint = primary,
                                textColor = primary,
                                iconModifier = Modifier.rotate(270f)
                            )

                        }
                    }
                }
            }

            // ─── 2. For Posted Job Card ───
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surface,
                    border = BorderStroke(1.dp, border),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.proposals_for_posted_job),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = secondaryText,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = proposal.jobTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = text
                            )

                            Text(
                                text = stringResource(Res.string.proposals_details),
                                fontSize = 12.sp,
                                color = primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onViewJobDetails() }
                                    .padding(vertical = 2.dp)
                            )
                        }

                        IconText(
                            icon = Res.drawable.main_location_icon,
                            tint = secondaryText,
                            text = "${proposal.jobCategory} • ${proposal.jobLocation}",
                            fontSize = 11,
                            textColor = secondaryText
                        )

                    }
                }
            }

            // ─── 3. Proposal Overview Main Section ───
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surface,
                    border = BorderStroke(1.dp, border),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Title + Submitted Time
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(Res.string.proposals_proposal_overview),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = text
                            )

                            val submittedText = rememberRelativeTimeText(proposal.submittedTimeAgo)
                            if (submittedText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = softSurface,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = stringResource(Res.string.proposals_submitted_value, submittedText),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        color = secondaryText
                                    )
                                }
                            }
                        }

                        // 2-Column Price & Expected Timeline Box
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = softSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Price
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(Res.string.proposals_proposed_price),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = secondaryText,
                                        letterSpacing = 0.5.sp
                                    )
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = proposal.priceText,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primary
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(Res.string.home_etb),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primary,
                                            modifier = Modifier.align(
                                                Alignment.Bottom
                                            )
                                        )
                                    }
                                }

                                // Timeline
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(Res.string.proposals_expected_timeline),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = secondaryText,
                                        letterSpacing = 0.5.sp
                                    )
                                    IconText(
                                        text = proposal.expectedTimeline,
                                        icon = Res.drawable.time_icon,
                                        tint = text_gray,
                                        fontSize = 14,
                                        fontWeight = FontWeight.Bold,
                                        textColor = text,
                                    )

                                }
                            }
                        }

                        // Provider Message
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {

                            IconText(
                                icon = Res.drawable.document_icon,
                                text = stringResource(Res.string.proposals_provider_message),
                                fontSize = 10,
                                fontWeight = FontWeight.Bold,
                                textColor = secondaryText,
                                tint = secondaryText
                            )
                            Surface (  shape = RoundedCornerShape(8.dp),
                                color = softSurface,
                                modifier = Modifier.fillMaxWidth()
                            ){

                                Text(
                                    text = "“${proposal.providerMessage}”",
                                    fontSize = 12.sp,
                                    color = text,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                                )
                            }

                        }

                        // Conditions & Scope
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {


                            IconText(
                                icon = Res.drawable.filter_icon,
                                text = stringResource(Res.string.proposals_conditions_scope),
                                fontSize = 10,
                                fontWeight = FontWeight.Bold,
                                textColor = secondaryText,
                                tint = secondaryText
                            )

                            Text(
                                text = proposal.scopeDescription.ifBlank {
                                    stringResource(Res.string.proposals_price_covers_labor_replacement_materials_if_required_will_be_discussed_befo)
                                },
                                fontSize = 12.sp,
                                color = text,
                                lineHeight = 17.sp
                            )

                            Spacer(Modifier.height(4.dp))

                            // Transparent Pricing Banner
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = softSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconText(
                                    icon = Res.drawable.info_icon,
                                    text = stringResource(Res.string.proposals_transparent_pricing_material_costs_are_confirmed_on_site_if_required),
                                    fontSize = 11,
                                    textColor = primary,
                                    tint = primary,
                                    maxLines = 3
                                )

                            }
                        }
                    }
                }
            }

            // ─── 4. Clarification / Message Card ───
            if (showMessage) item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surface,
                    border = BorderStroke(1.dp, border),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.message_icon),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(Res.string.proposals_have_questions_about_this_quote),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = text
                                )
                                Text(
                                    text = stringResource(Res.string.proposals_clarify_scope_timing_or_materials_directly),
                                    fontSize = 11.sp,
                                    color = secondaryText
                                )
                            }
                        }

                        // Message Provider Button
                        Button(
                            onClick = { onMessageProvider(proposal.provider) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = softSurface,
                                contentColor = text
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.message_icon),
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(Res.string.proposals_message_value,
                                        proposal.provider.name.split(" ")
                                            .firstOrNull() ?: stringResource(Res.string.proposals_provider)
                                    ),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        IconText(
                            icon = Res.drawable.password_icon,
                            text = stringResource(Res.string.proposals_address_remain_private_until_booking_is_confirmed),
                            fontSize = 10,
                            textColor = secondaryText,
                            tint = secondaryText,
                        )

                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}
