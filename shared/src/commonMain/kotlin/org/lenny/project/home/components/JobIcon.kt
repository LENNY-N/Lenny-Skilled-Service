package org.lenny.project.home.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.primary

@Composable
fun JobIcon(
    resource: DrawableResource,
    modifier: Modifier = Modifier,
    size: Int = 18,
    color: Color=primary
) {
    Icon(
        painter = painterResource(resource),
        contentDescription = null,
        tint = color,
        modifier = modifier.size(size.dp)
    )
}
