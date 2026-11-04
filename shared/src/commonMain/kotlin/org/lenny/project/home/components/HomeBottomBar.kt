package org.lenny.project.home.components

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.home_icon
import lenny.shared.generated.resources.job_icon
import lenny.shared.generated.resources.person_icon
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint

@Composable
 fun HomeBottomBar() {
    NavigationBar(
        containerColor = surface,
        tonalElevation = 2.dp
    ) {
        listOf(
            Triple("Home", Res.drawable.home_icon, true),
            Triple("Jobs", Res.drawable.job_icon, false),
            Triple("Profile", Res.drawable.person_icon, false)
        ).forEach { (title, icon, selected) ->
            NavigationBarItem(
                selected = selected,
                onClick = {},
                icon = {
                    JobIcon(icon, size = 21)
                },
                label = {
                    Text(title, fontSize = 10.sp)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = primary,
                    selectedTextColor = primary,
                    indicatorColor = tealTint
                )
            )
        }
    }
}
