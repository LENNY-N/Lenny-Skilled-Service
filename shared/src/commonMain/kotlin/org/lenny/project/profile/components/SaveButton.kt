package org.lenny.project.profile.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_save_changes
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.primary as profilePrimary
import org.lenny.project.theme.surface as profileSurface

@Composable
internal fun SaveButton(isSaving: Boolean, enabled: Boolean, onSave: () -> Unit) {
    Button(
        onClick = onSave, enabled = enabled && !isSaving,
        colors = ButtonDefaults.buttonColors(
            containerColor = profilePrimary,
            disabledContainerColor = profilePrimary.copy(alpha = .55f)
        ),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.fillMaxWidth().height(38.dp),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        if (isSaving) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = profileSurface)
        else Text(stringResource(Res.string.edit_profile_save_changes), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
