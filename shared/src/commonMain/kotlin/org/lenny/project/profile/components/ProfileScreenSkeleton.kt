package org.lenny.project.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** Shimmer placeholder matching [org.lenny.project.profile.presentation.CustomerEditProfileScreen] and [org.lenny.project.profile.presentation.ProviderEditProfileScreen]. */
@Composable
internal fun ProfileScreenSkeleton(modifier: Modifier = Modifier) {
    ProfilePage(modifier) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = surface,
            border = BorderStroke(1.dp, border)
        ) {
            Column(
                Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerCircle(130.dp)
                ShimmerLine(0.45f, 15.dp)
                ShimmerBox(Modifier.fillMaxWidth().height(46.dp), RoundedCornerShape(7.dp))
            }
        }
        repeat(2) { sectionIndex ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = surface,
                border = BorderStroke(1.dp, border)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShimmerLine(0.5f, 14.dp)
                    repeat(if (sectionIndex == 0) 4 else 3) {
                        ShimmerBox(Modifier.fillMaxWidth().height(44.dp), RoundedCornerShape(8.dp))
                    }
                }
            }
        }
    }
}
