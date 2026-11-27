package org.lenny.project.proposals

import lenny.shared.generated.resources.ui_proposal_count
import lenny.shared.generated.resources.ui_rating_with_reviews
import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_view_details
import lenny.shared.generated.resources.jobs_etb_value
import lenny.shared.generated.resources.jobs_verified_provider
import lenny.shared.generated.resources.jobs_view_profile
import lenny.shared.generated.resources.proposals_accept_proposal
import lenny.shared.generated.resources.proposals_additional_conditions
import lenny.shared.generated.resources.proposals_hide_details_2
import lenny.shared.generated.resources.proposals_provider_s_message
import lenny.shared.generated.resources.proposals_received_proposals
import lenny.shared.generated.resources.proposals_star_rating
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.dropdown_reversed_icon
import lenny.shared.generated.resources.right_main_icon
import lenny.shared.generated.resources.star_icon
import lenny.shared.generated.resources.time_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.home.Proposal
import org.lenny.project.home.Provider
import org.lenny.project.home.ProviderReview
import org.lenny.project.home.components.IconText
import org.lenny.project.home.components.IconTextRev
import org.lenny.project.proposals.components.JobProposalSummaryCard
import org.lenny.project.providers.components.ProviderAvatar
import org.lenny.project.theme.*
import org.lenny.project.utils.TopBar

val mockSampleProposals = listOf(
    Proposal(
        id = "prop_1",
        provider = Provider(
            id = "p1",
            name = "Abebe Alemayehu",
            trade = "Plumber",
            rating = 4.8f,
            reviewCount = 37,
            distanceKm = 1.2f,
            area = "Bole, Addis Ababa",
            hourlyRate = 450,
            isVerified = true,
            isAvailable = true,
            tags = listOf("Leak Repair", "Pipe Install", "Drainage"),
            bio = "Certified plumber with 6 years of experience in residential and commercial plumbing across Addis Ababa.",
            completedJobs = 127,
            responseTime = "< 30 min",
            reviews = listOf(
                ProviderReview(
                    "r1",
                    "Liya Kebede",
                    5f,
                    "Excellent work! Fixed the leak quickly and cleanly.",
                    "Oct 2024"
                )
            )
        ),
        jobTitle = "Kitchen Sink Leak Repair",
        jobCategory = "Plumbing - Leak Repair",
        jobLocation = "Bole, Addis Ababa",
        budget = "ETB 800–1,200",
        proposedPrice = 1000,
        expectedTimeline = "2–3 hours",
        providerMessage = "I can inspect and repair your leaking sink on the requested date. I have standard PVC and brass fittings on hand.",
        additionalConditions = "Replacement materials, if needed, are not included in the proposed price.",
        scopeDescription = "Price covers labor. Replacement materials, if required, will be discussed before purchase.",
        submittedTimeAgo = "2h ago",
        postedTimeAgo = "Posted 2 hours ago",
        isOpenForProposals = true,
        isExpanded = true
    ),
    Proposal(
        id = "prop_2",
        provider = Provider(
            id = "p2",
            name = "Dawit Tesfaye",
            trade = "Plumber",
            rating = 4.6f,
            reviewCount = 24,
            distanceKm = 2.4f,
            area = "Kirkos, Addis Ababa",
            hourlyRate = 400,
            isVerified = true,
            isAvailable = true,
            tags = listOf("Bathroom Fitting", "Water Heater"),
            bio = "Professional plumbing and drainage specialist with 5 years experience.",
            completedJobs = 84,
            responseTime = "< 1 hour",
            reviews = emptyList()
        ),
        jobTitle = "Kitchen Sink Leak Repair",
        jobCategory = "Plumbing - Leak Repair",
        jobLocation = "Bole, Addis Ababa",
        budget = "ETB 800–1,200",
        proposedPrice = 900,
        expectedTimeline = "3 hours",
        providerMessage = "Available tomorrow afternoon. I have replacement gaskets and tools ready.",
        additionalConditions = "Materials purchased will include official receipts.",
        scopeDescription = "Labor cost only. Any needed parts will be billed at retail store cost.",
        submittedTimeAgo = "3h ago",
        postedTimeAgo = "Posted 2 hours ago",
        isOpenForProposals = true,
        isExpanded = false
    ),
    Proposal(
        id = "prop_3",
        provider = Provider(
            id = "p3",
            name = "Henok Bekele",
            trade = "Plumber",
            rating = 4.9f,
            reviewCount = 52,
            distanceKm = 3.1f,
            area = "Bole, Addis Ababa",
            hourlyRate = 500,
            isVerified = true,
            isAvailable = true,
            tags = listOf("Leak Detection", "Pipe Fitting"),
            bio = "Master plumber specializing in high-rise and villa piping solutions.",
            completedJobs = 190,
            responseTime = "< 15 min",
            reviews = emptyList()
        ),
        jobTitle = "Kitchen Sink Leak Repair",
        jobCategory = "Plumbing - Leak Repair",
        jobLocation = "Bole, Addis Ababa",
        budget = "ETB 800–1,200",
        proposedPrice = 1200,
        expectedTimeline = "2 hours",
        providerMessage = "Top rated master plumber. Guaranteed fast inspection and same-day repair.",
        additionalConditions = "1-month warranty on workmanship included.",
        scopeDescription = "Comprehensive diagnosis, fixture repair and post-service water pressure test.",
        submittedTimeAgo = "4h ago",
        postedTimeAgo = "Posted 2 hours ago",
        isOpenForProposals = true,
        isExpanded = false
    )
)

@Composable
fun ReceivedProposalsScreen(
    proposals: List<Proposal> = mockSampleProposals,
    onBack: () -> Unit = {},
    onSelectProposal: (Proposal) -> Unit = {},
    onViewProfile: (Provider) -> Unit = {},
    onAcceptProposal: (Proposal) -> Unit = {},
    job: org.lenny.project.jobs.domain.model.JobRequest? = null
) {
    var sortFilter by remember { mutableStateOf("Most Recent") }
    var proposalList by remember(proposals) { mutableStateOf(proposals) }

    val sortedList = remember(proposalList, sortFilter) {
        when (sortFilter) {
            "Lowest Price" -> proposalList.sortedBy { it.priceText.toDoubleOrNull() ?: it.proposedPrice.toDouble() }
            "Highest Rated" -> proposalList.sortedByDescending { it.provider.rating }
            else -> proposalList
        }
    }

    val firstProposal = proposalList.firstOrNull()

    Scaffold(
        containerColor = background,
        topBar = {
            TopBar(
                title = stringResource(Res.string.proposals_received_proposals),
                onBack = onBack
            )
        },
        modifier = Modifier.statusBarsPadding()
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (firstProposal != null || job != null) item {
                JobProposalSummaryCard(
                    category = firstProposal?.jobCategory ?: job?.category.orEmpty(),
                    title = firstProposal?.jobTitle ?: job?.title.orEmpty(),
                    budget = firstProposal?.budget ?: job?.let {
                        org.lenny.project.jobs.components.requestBudget(it)
                    }.orEmpty(),
                    postedTime = firstProposal?.postedTimeAgo.orEmpty()
                )
            }
            if (sortedList.isEmpty()) item {
                Text(stringResource(Res.string.marketplace_no_proposals))
            }

            // ─── Section Header & Sort Pills ───
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = pluralStringResource(Res.plurals.ui_proposal_count, sortedList.size, sortedList.size),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = text
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("Most Recent", "Lowest Price", "Highest Rated").forEach { option ->
                            val isSelected = sortFilter == option
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) black1 else softSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { sortFilter = option }
                            ) {
                                Text(
                                    text = localizedOptionLabel(option),
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 7.dp
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    color = if (isSelected) Color.White else secondaryText
                                )
                            }
                        }
                    }
                }
            }

            // ─── Accordion Proposal Cards ───
            items(sortedList) { proposal ->
                ProposalAccordionCard(
                    proposal = proposal,
                    onToggleExpand = {
                        proposalList = proposalList.map {
                            if (it.id == proposal.id) it.copy(isExpanded = !it.isExpanded) else it
                        }
                    },
                    onOpenDetails = { onSelectProposal(proposal) },
                    onViewProfile = { onViewProfile(proposal.provider) },
                    onAcceptProposal = { onAcceptProposal(proposal) }
                )
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ProposalAccordionCard(
    proposal: Proposal,
    onToggleExpand: () -> Unit,
    onOpenDetails: () -> Unit,
    onViewProfile: () -> Unit,
    onAcceptProposal: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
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
                Box(
                    modifier = Modifier.size(46.dp)
                ) {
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
                            Icon(
                                painter = painterResource(Res.drawable.right_main_icon),
                                contentDescription = stringResource(Res.string.jobs_verified_provider),
                                tint = surface,
                                modifier = Modifier.size(10.dp)
                            )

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
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = proposal.provider.trade,
                            fontSize = 8.sp,
                            color = secondaryText
                        )
                        Text(
                            text = "•",
                            fontSize = 8.sp,
                            color = secondaryText
                        )
                        Icon(
                            painterResource(Res.drawable.star_icon),
                            contentDescription = stringResource(Res.string.proposals_star_rating),
                            tint = starYellow,
                            modifier = Modifier.size(10.dp)
                        )

                        Text(
                            text = pluralStringResource(Res.plurals.ui_rating_with_reviews, proposal.provider.reviewCount, proposal.provider.rating, proposal.provider.reviewCount),
                            fontSize = 8.sp,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Price + Expected Timeline + Toggle Link
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(Res.string.jobs_etb_value, proposal.priceText),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = text
                    )

                    Spacer(Modifier.height(2.dp))

                    IconText(
                        icon = Res.drawable.time_icon,
                        text = proposal.expectedTimeline,
                        tint = secondaryText,
                        textColor = secondaryText,
                        fontSize = 11
                    )

                    Spacer(Modifier.height(4.dp))
                    IconTextRev(
                        text = if (proposal.isExpanded) stringResource(Res.string.proposals_hide_details_2) else stringResource(Res.string.home_view_details),
                        icon = if (proposal.isExpanded) Res.drawable.dropdown_reversed_icon else Res.drawable.dropdown_icon,
                        tint = secondaryText,
                        textColor = secondaryText,
                        fontSize = 11,

                        )

                }
            }

            // ─── Expanded Sub-Sections ───
            if (proposal.isExpanded) {
                HorizontalDivider(color = border)

                // Sub-card 1: Provider's Message
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = surface,
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.proposals_provider_s_message),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = softTextGray,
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
                        color = surface,
                        modifier = Modifier.fillMaxWidth(),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.proposals_additional_conditions),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = softTextGray,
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
                        Text(stringResource(Res.string.proposal_detail_view), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    if (proposal.canAccept) Button(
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
    }
}
