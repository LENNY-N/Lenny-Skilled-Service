package org.lenny.project.setup.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.text

@Composable
fun Section(title: String, description: String? = null, textSize: Int? = null,
            isRequired: Boolean = false ) {
    Row(
        modifier = Modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            title,
            fontSize = if (textSize != null) textSize.sp else 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = text
        )
        Spacer(modifier = Modifier.width(2.dp))
        if (isRequired) {
            Text(
                "*",
                fontSize = 12.sp,
                color = errorRed
            )
        }
    }

    if (description != null) Hint(description)
}
