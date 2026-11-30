package org.lenny.project.setup.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.MaterialTheme

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.setup_person_icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.person_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.theme.text_black

@Composable
fun TextEntry(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    singleLine: Boolean = true,
    numeric: Boolean = false,
    isRequired: Boolean = false,
    has_leading_icon: Boolean = false,
    icon: DrawableResource? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    hasPrefix: Boolean=false,
    keyboardType: KeyboardType = if (numeric) KeyboardType.Decimal else if (hasPrefix) KeyboardType.Phone else KeyboardType.Text
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {

        if (label.isNotBlank()) {
            Row(
                modifier = Modifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )
                if (isRequired) {
                    Text(
                        "*",
                        fontSize = 12.sp,
                        color = errorRed
                    )
                }
            }
        }

        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            readOnly = readOnly,
            singleLine = singleLine,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                keyboardType = keyboardType
            ),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primary,
                unfocusedBorderColor = border,
                focusedContainerColor = surface,
                unfocusedContainerColor = surface
            ),
            leadingIcon = {
                if (has_leading_icon) {
                    Icon(
                        painter = painterResource(icon ?: Res.drawable.person_icon),
                        stringResource(Res.string.setup_person_icon),
                        tint = text_black
                    )
                }
            },
            textStyle = TextStyle(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily, fontSize = 12.sp),
            prefix = {
                if(hasPrefix){
                    Text(
                        "+251",
                        fontSize = 12.sp,
                        color = text_black
                    )
                }

            },
//            inputTransformation =transformation
        )
    }
}
