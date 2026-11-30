package org.lenny.project.home.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.MaterialTheme

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_write_icon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.edit_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.*

@Composable
fun ServiceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    multiline: Boolean = false,
    maxCharacters: Int? = null,
    numeric: Boolean = false,
    hasTrailingIcon: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { updated ->
            if (maxCharacters == null || updated.length <= maxCharacters) {
                onValueChange(updated)
            }
        },
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 12.sp,
                color = secondaryText
            )
        },
        singleLine = !multiline,
        minLines = if (multiline) 6 else 1,
        maxLines = if (multiline) 7 else 1,
        keyboardOptions = KeyboardOptions(
            capitalization = if (numeric) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text
        ),
        textStyle = TextStyle(
            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = text
        ),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = primary,
            unfocusedBorderColor = border,
            focusedContainerColor = softSurface,
            unfocusedContainerColor = softSurface,
            focusedTextColor = text,
            unfocusedTextColor = text,
            cursorColor = primary
        ),
        trailingIcon = {
            if (hasTrailingIcon) {
                Icon(
                    painter = painterResource(Res.drawable.edit_icon),
                    contentDescription = stringResource(Res.string.home_write_icon),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    )
}
