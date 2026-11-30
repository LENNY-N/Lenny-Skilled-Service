package org.lenny.project.profile.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_profile_enter_field
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.border as profileBorder
import org.lenny.project.theme.primary as profilePrimary
import org.lenny.project.theme.softSurface as profileSoftSurface
import org.lenny.project.theme.softTextGray as profileSoftText
import org.lenny.project.theme.surface as profileSurface
import org.lenny.project.theme.text as profileText

@Composable
internal fun EditField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    editable: Boolean = true,
    minLines: Int = 1
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SmallLabel(label)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            enabled = editable,
            textStyle = TextStyle(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily, fontSize = 11.sp, lineHeight = 15.sp, color = if (editable) profileText else profileSoftText),
            keyboardOptions = KeyboardOptions(
                capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                keyboardType = keyboardType
            ),
            singleLine = minLines == 1,
            minLines = minLines,
            cursorBrush = androidx.compose.ui.graphics.SolidColor(profilePrimary),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().border(1.dp, profileBorder, RoundedCornerShape(6.dp))
                        .background(if (editable) profileSurface else profileSoftSurface, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) Text(stringResource(Res.string.edit_profile_enter_field, label.lowercase()), color = profileSoftText, fontSize = 11.sp)
                    inner()
                }
            }
        )
    }
}
