package org.lenny.project.profile.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.secondaryText as profileSecondary

@Composable
internal fun SmallLabel(text: String) {
    Text(text, color = profileSecondary, fontWeight = FontWeight.SemiBold,
        fontSize = 9.sp, letterSpacing = 0.3.sp)
}
