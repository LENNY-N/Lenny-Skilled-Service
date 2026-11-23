package org.lenny.project.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.primary as profilePrimary
import org.lenny.project.theme.surface as profileSurface
import org.lenny.project.theme.text as profileText

@Composable
internal fun DocumentDetailRow(
    label: String,
    value: String,
    action: String?,
    onAction: (() -> Unit)?,
    onView: (() -> Unit)? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            Modifier.weight(1f).let { if (onView != null) it.clickable(onClick = onView) else it },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SmallLabel(label)
            Text(value, color = profileText, fontSize = 10.sp)
        }
        if (action != null) {
            if (onAction != null) {
                Surface(onClick = onAction, shape = RoundedCornerShape(6.dp),
                    color = profileSurface, border = BorderStroke(1.dp, profilePrimary.copy(alpha = .35f))) {
                    Text(action, color = profilePrimary, fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                }
            } else {
                Text(action, color = profilePrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
