package org.lenny.project.jobs.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text

@Composable
fun InvitationSectionLabel(title: String) {
    Text(
        text = title,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = secondaryText,
        letterSpacing = 0.4.sp
    )
}

@Composable
fun InvitationTag(label: String) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = border
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            fontSize = 10.sp,
            color = text
        )
    }
}

@Composable
fun InvitationValueBox(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(softSurface)
            .padding(11.dp),
        content = content
    )
}

@Composable
fun InvitationDetailLine(
    icon: DrawableResource,
    label: String,
    value: String,
    detail: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = secondaryText,
            modifier = Modifier
                .padding(top = 10.dp)
                .size(16.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 10.sp,
                color = secondaryText
            )

            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )

            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }
        }
    }
}
