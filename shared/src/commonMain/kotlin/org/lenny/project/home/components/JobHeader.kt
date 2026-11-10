package org.lenny.project.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.border
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
fun JobHeader(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(surface)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "‹",
            modifier = Modifier
                .clickable(onClick = onBack)
                .padding(end = 18.dp),
            fontSize = 29.sp,
            color = text
        )

        Text(
            text = title,
            color = text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }

    HorizontalDivider(color = border)
}
