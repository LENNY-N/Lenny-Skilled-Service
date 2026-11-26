package org.lenny.project.providers.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.lenny.project.theme.surface
import org.lenny.project.utils.components.ShimmerLine
import org.lenny.project.utils.components.shimmer

@Composable
internal fun ProviderProfileSkeleton(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = surface, shadowElevation = 1.dp) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(100.dp).clip(CircleShape).shimmer())
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ShimmerLine(0.75f, 18.dp)
                            ShimmerLine(0.46f, 12.dp)
                            ShimmerLine(0.57f, 14.dp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(2) {
                            Box(Modifier.weight(1f).height(53.dp).clip(RoundedCornerShape(11.dp)).shimmer())
                        }
                    }
                }
            }
        }
        items(3) { index ->
            Surface(shape = RoundedCornerShape(12.dp), color = surface, shadowElevation = 1.dp) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShimmerLine(0.45f, 18.dp)
                    ShimmerLine(0.93f, 14.dp)
                    if (index != 1) ShimmerLine(0.68f, 14.dp)
                }
            }
        }
    }
}
