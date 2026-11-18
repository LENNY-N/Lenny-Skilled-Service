package org.lenny.project.home.components

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.home_icon
import lenny.shared.generated.resources.home_tab_home
import lenny.shared.generated.resources.home_tab_jobs
import lenny.shared.generated.resources.home_tab_profile
import lenny.shared.generated.resources.job_icon
import lenny.shared.generated.resources.person_icon
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint

@Composable
fun HomeBottomBar(
    selectedTab: HomeTab,
    onHomeClick: () -> Unit,
    onProfileClick: () -> Unit,
    onJobsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = surface,
        tonalElevation = 2.dp
    ) {
        listOf(
            Triple(HomeTab.HOME, Res.drawable.home_icon, stringResource(Res.string.home_tab_home)),
            Triple(HomeTab.JOBS, Res.drawable.job_icon, stringResource(Res.string.home_tab_jobs)),
            Triple(HomeTab.PROFILE, Res.drawable.person_icon, stringResource(Res.string.home_tab_profile))
        ).forEach { (tab, icon, title) ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = {
                    when (tab) {
                        HomeTab.HOME -> onHomeClick()
                        HomeTab.PROFILE -> onProfileClick()
                        HomeTab.JOBS -> onJobsClick()
                    }
                },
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
