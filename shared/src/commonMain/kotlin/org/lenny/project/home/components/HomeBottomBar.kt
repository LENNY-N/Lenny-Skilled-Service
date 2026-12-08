package org.lenny.project.home.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Text
// import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.home_icon
import lenny.shared.generated.resources.home_tab_home
import lenny.shared.generated.resources.home_tab_jobs
import lenny.shared.generated.resources.home_tab_profile
import lenny.shared.generated.resources.job_icon
import lenny.shared.generated.resources.person_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.softTextGray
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
            HomeBottomBarItem(
                selected = selectedTab == tab,
                icon = icon,
                title = title,
                onClick = {
                    when (tab) {
                        HomeTab.HOME -> onHomeClick()
                        HomeTab.PROFILE -> onProfileClick()
                        HomeTab.JOBS -> onJobsClick()
                    }
                }
            )
        }
    }
}

@Composable
private fun RowScope.HomeBottomBarItem(
    selected: Boolean,
    icon: DrawableResource,
    title: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )
    val iconScale = remember { Animatable(if (selected) 0.80f else 1f) }
    val indicatorWidth = remember { Animatable(if (selected) 28f else 0f) }
    val indicatorAlpha = remember { Animatable(0f) }
    // val rippleScale = remember { Animatable(0.6f) }
    // val rippleAlpha = remember { Animatable(0f) }

    LaunchedEffect(selected) {
        if (selected) {
            launch {
                iconScale.animateTo(
                    targetValue = 1.22f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                iconScale.animateTo(
                    targetValue = 1.05f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                indicatorWidth.animateTo(
                    targetValue = 64f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                indicatorAlpha.animateTo(1f, tween(durationMillis = 200))
            }
            /*
            launch {
                rippleScale.snapTo(0.6f)
                rippleAlpha.snapTo(0.24f)
                launch {
                    rippleScale.animateTo(
                        targetValue = 1.7f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    rippleAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    )
                }
            }
            */
        } else {
            launch { iconScale.animateTo(1f, tween(durationMillis = 150)) }
            launch { indicatorWidth.animateTo(0f, tween(durationMillis = 150)) }
            launch { indicatorAlpha.animateTo(0f, tween(durationMillis = 150)) }
            // launch { rippleAlpha.snapTo(0f) }
        }
    }

    val contentColor by animateColorAsState(
        targetValue = if (selected) primary else softTextGray,
        animationSpec = tween(durationMillis = 200)
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .height(80.dp)
            .clickable(
                interactionSource = interactionSource,
                // indication = ripple(
                //     bounded = false,
                //     radius = 40.dp,
                //     color = primary
                // ),
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.height(32.dp),
            contentAlignment = Alignment.Center
        ) {
            /*
            if (rippleAlpha.value > 0f) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = rippleScale.value
                            scaleY = rippleScale.value
                            alpha = rippleAlpha.value
                        }
                        .clip(CircleShape)
                        .background(primary)
                )
            }
            */
//            Box(
//                modifier = Modifier
//                    .width(indicatorWidth.value.dp)
//                    .height(32.dp)
//                    .graphicsLayer { alpha = indicatorAlpha.value }
//                    .clip(CircleShape)
//                    .background(tealTint)
//            )
            JobIcon(
                resource = icon,
                size = 21,
                color = contentColor,
                modifier = Modifier.graphicsLayer {
                    val combinedScale = iconScale.value * pressScale
                    scaleX = combinedScale
                    scaleY = combinedScale
                }
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor
        )
    }
}
