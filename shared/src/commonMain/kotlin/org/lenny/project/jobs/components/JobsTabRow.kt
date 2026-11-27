package org.lenny.project.jobs.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.jobs.domain.model.CustomerJobsTab
import org.lenny.project.theme.*

@Composable
fun JobsTabRow(
    selectedTab: CustomerJobsTab,
    counts: Map<CustomerJobsTab, Int>,
    onTabSelected: (CustomerJobsTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = surface) {
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CustomerJobsTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val label = stringResource(
                    when (tab) {
                        CustomerJobsTab.ACTIVE -> Res.string.provider_jobs_active
                        CustomerJobsTab.INVITED -> Res.string.jobs_list_invited
                        CustomerJobsTab.POSTED -> Res.string.jobs_list_posted
                        CustomerJobsTab.HISTORY -> Res.string.provider_jobs_history
                    }
                )
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(if (selected) primary else Color.Transparent)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onTabSelected(tab) })
                        .heightIn(min = 44.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(Res.string.jobs_list_tab_count, label, counts[tab] ?: 0),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) Color.White else secondaryText
                    )
                }
            }
        }
    }
}
