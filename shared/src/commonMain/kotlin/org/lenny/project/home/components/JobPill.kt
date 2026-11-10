package org.lenny.project.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text

@Composable
fun JobPill(label: String) {
    Text(
        text = label,
        modifier = Modifier
            .clip(RoundedCornerShape(13.dp))
            .background(softSurface)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        fontSize = 10.sp,
        color = text
    )
}
