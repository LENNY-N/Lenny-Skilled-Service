package org.lenny.project.jobs.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.ProviderJobsTab
import org.lenny.project.theme.*

@Composable
internal fun ProviderJobsTabRow(selected: ProviderJobsTab, onSelected: (ProviderJobsTab) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(softSurface)
        .selectableGroup().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ProviderJobsTab.entries.forEach { tab ->
            Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                .background(if (selected == tab) surface else Color.Transparent)
                .selectable(selected == tab, role = Role.Tab, onClick = { onSelected(tab) })
                .heightIn(min = 44.dp).padding(horizontal = 8.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(when (tab) {
                    ProviderJobsTab.ACTIVE -> Res.string.provider_jobs_active
                    ProviderJobsTab.PENDING -> Res.string.provider_jobs_pending
                    ProviderJobsTab.HISTORY -> Res.string.provider_jobs_history
                }), color = if (selected == tab) primary else secondaryText, fontSize = 13.sp,
                    fontWeight = if (selected == tab) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}
