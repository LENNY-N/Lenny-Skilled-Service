package org.lenny.project.jobs.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.lenny.project.theme.border
import org.lenny.project.theme.surface
import org.lenny.project.utils.components.ShimmerBox
import org.lenny.project.utils.components.ShimmerLine

/** Shimmer placeholder matching [CustomerJobRequestCard] and [ProviderJobRequestCard]. */
@Composable
fun JobRequestCardSkeleton(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                ShimmerBox(Modifier.width(100.dp).height(20.dp), RoundedCornerShape(4.dp))
                ShimmerBox(Modifier.width(76.dp).height(24.dp), RoundedCornerShape(50))
            }
            ShimmerLine(0.72f, 18.dp)
            ShimmerLine(0.52f, 12.dp)
            ShimmerLine(0.45f, 12.dp)
            ShimmerLine(0.4f, 12.dp)
            HorizontalDivider(color = border)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShimmerLine(0.4f, 11.dp)
                    ShimmerLine(0.65f, 16.dp)
                }
                ShimmerBox(Modifier.width(92.dp).height(18.dp), RoundedCornerShape(4.dp))
            }
        }
    }
}
