package org.lenny.project.profile.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.errorRed as profileError

@Composable
internal fun ErrorText(message: String) {
    Text(message, fontSize = 11.sp, color = profileError,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp))
}
