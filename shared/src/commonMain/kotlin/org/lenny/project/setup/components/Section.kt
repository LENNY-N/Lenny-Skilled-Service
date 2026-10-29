package org.lenny.project.setup.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.text

@Composable
fun Section(title: String, description: String? = null, textSize: Int? = null) {
    Text(
        title,
        fontSize = if (textSize != null) textSize.sp else 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = text
    )

    if (description != null) Hint(description)
}
