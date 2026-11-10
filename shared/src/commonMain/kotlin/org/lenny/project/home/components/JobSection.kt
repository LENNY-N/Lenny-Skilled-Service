package org.lenny.project.home.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text

@Composable
fun JobSection(
    title: String,
    subtitle: String? = null,
    right: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (right != null) {
            Text(
                text = right,
                color = primary,
                fontSize = 11.sp
            )
        }
    }

    if (subtitle != null) {
        Text(
            text = subtitle,
            color = secondaryText,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}
