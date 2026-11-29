package org.lenny.project.profile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.dropdown_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.errorRed as profileError
import org.lenny.project.theme.secondaryText as profileSecondary
import org.lenny.project.theme.softSurface as profileSoftSurface
import org.lenny.project.theme.text as profileText

@Composable
internal fun SettingsRow(
    title: String,
    subtitle: String,
    trailing: String,
    onClick: () -> Unit,
    destructive: Boolean = false
) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (destructive) profileError else profileText,
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = profileSecondary, fontSize = 9.sp)
        }
        Icon(
            painter = painterResource(Res.drawable.dropdown_icon),"go icon",
            modifier = Modifier.rotate(270f),
            tint = if (destructive) profileError else profileSecondary,

        )
//        Text(trailing, color = if (destructive) profileError else profileSecondary, fontSize = 10.sp,
//            modifier = if (trailing.length > 2) Modifier.background(profileSoftSurface, RoundedCornerShape(8.dp))
//                .padding(horizontal = 7.dp, vertical = 5.dp) else Modifier)
    }
}
