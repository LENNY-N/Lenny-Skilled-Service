package org.lenny.project.setup.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.secondaryText

@Composable
fun Hint(message: String) {
    Text(
        message,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = secondaryText
    )
}
