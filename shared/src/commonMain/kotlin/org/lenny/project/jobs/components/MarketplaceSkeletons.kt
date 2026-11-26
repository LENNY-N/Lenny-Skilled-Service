package org.lenny.project.jobs.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.lenny.project.theme.border
import org.lenny.project.theme.surface
import org.lenny.project.utils.components.ShimmerBox
import org.lenny.project.utils.components.ShimmerCircle
import org.lenny.project.utils.components.ShimmerLine

/** Shimmer placeholder matching [org.lenny.project.jobs.JobRequestDetailsContent]. */
@Composable
fun JobRequestDetailsSkeleton(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(shape = MaterialTheme.shapes.medium, color = surface) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ShimmerLine(0.28f, 12.dp)
                    ShimmerLine(0.75f, 22.dp)
                    ShimmerLine(0.42f, 14.dp)
                    HorizontalDivider(color = border)
                    repeat(4) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShimmerLine(0.32f, 11.dp)
                            ShimmerLine(0.62f, 15.dp)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerLine(0.3f, 12.dp)
                ShimmerLine(0.95f, 14.dp)
                ShimmerLine(0.75f, 14.dp)
            }
        }
        item {
            ShimmerBox(Modifier.fillMaxWidth().height(44.dp), RoundedCornerShape(8.dp))
        }
    }
}

/** Default shimmer placeholder for [org.lenny.project.jobs.MarketplaceLoadState]. */
@Composable
fun DefaultMarketplaceSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) {
            JobRequestCardSkeleton()
        }
    }
}

/** Shimmer placeholder matching [org.lenny.project.proposals.ReceivedProposalsScreen]. */
@Composable
fun ReceivedProposalsSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerLine(0.35f, 11.dp)
                ShimmerLine(0.7f, 16.dp)
                ShimmerLine(0.45f, 13.dp)
            }
        }
        ShimmerLine(0.38f, 16.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                ShimmerBox(Modifier.width(88.dp).height(28.dp), RoundedCornerShape(20.dp))
            }
        }
        repeat(2) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = surface,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ShimmerCircle(46.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShimmerLine(0.65f, 14.dp)
                            ShimmerLine(0.45f, 10.dp)
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerBox(Modifier.width(64.dp).height(14.dp), RoundedCornerShape(4.dp))
                            ShimmerBox(Modifier.width(52.dp).height(11.dp), RoundedCornerShape(4.dp))
                        }
                    }
                    HorizontalDivider(color = border)
                    ShimmerLine(0.92f, 12.dp)
                    ShimmerLine(0.7f, 12.dp)
                }
            }
        }
    }
}

/** Shimmer placeholder matching [org.lenny.project.proposals.ProposalSubmissionScreen]. */
@Composable
fun ProposalFormSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShimmerLine(0.68f, 22.dp)
        repeat(3) { index ->
            ShimmerBox(
                modifier = Modifier.fillMaxWidth().height(if (index == 2) 96.dp else 56.dp),
                shape = RoundedCornerShape(8.dp)
            )
        }
        ShimmerBox(Modifier.width(160.dp).height(42.dp), RoundedCornerShape(20.dp))
    }
}

/** Shimmer placeholder matching [org.lenny.project.proposals.BookingScheduleScreen]. */
@Composable
fun BookingScheduleSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerLine(0.38f, 11.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShimmerCircle(50.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerLine(0.65f, 15.dp)
                        ShimmerLine(0.45f, 12.dp)
                    }
                    ShimmerBox(Modifier.width(72.dp).height(28.dp), RoundedCornerShape(8.dp))
                }
                ShimmerBox(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(10.dp))
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerLine(0.42f, 11.dp)
                ShimmerLine(0.75f, 14.dp)
                ShimmerLine(0.6f, 13.dp)
            }
        }
        ShimmerBox(Modifier.fillMaxWidth().height(52.dp), RoundedCornerShape(12.dp))
    }
}

/* Previous 3-card scheduling skeleton preserved for future use:
@Composable
fun BookingScheduleSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerLine(0.38f, 11.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShimmerCircle(50.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShimmerLine(0.65f, 15.dp)
                        ShimmerLine(0.45f, 12.dp)
                    }
                    ShimmerBox(Modifier.width(72.dp).height(28.dp), RoundedCornerShape(8.dp))
                }
                ShimmerBox(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(10.dp))
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ShimmerLine(0.45f, 14.dp)
                    ShimmerBox(Modifier.width(110.dp).height(20.dp), RoundedCornerShape(6.dp))
                }
                repeat(2) {
                    ShimmerBox(Modifier.fillMaxWidth().height(42.dp), RoundedCornerShape(10.dp))
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerLine(0.42f, 11.dp)
                ShimmerBox(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShimmerBox(Modifier.weight(1f).height(48.dp), RoundedCornerShape(8.dp))
                    ShimmerBox(Modifier.weight(1f).height(48.dp), RoundedCornerShape(8.dp))
                }
            }
        }
    }
}
*/
