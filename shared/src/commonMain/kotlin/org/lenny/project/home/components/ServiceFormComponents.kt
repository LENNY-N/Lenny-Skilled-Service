package org.lenny.project.home.components



import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.*

@Composable
fun ServiceFormCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun ServiceFormLabel(
    title: String,
    subtitle: String? = null,
    trailing: String? = null
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = text
            )

            if (trailing != null) {
                Text(
                    text = trailing,
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }
        }

        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = secondaryText
            )
        }
    }
}

@Composable
fun ServiceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    multiline: Boolean = false,
    maxCharacters: Int? = null,
    numeric: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = { updated ->
            if (maxCharacters == null ||
                updated.length <= maxCharacters
            ) {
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
        minLines = if (multiline) 4 else 1,
        maxLines = if (multiline) 7 else 1,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric)
                KeyboardType.Number
            else KeyboardType.Text
        ),
        textStyle = TextStyle(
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
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDropdown(
    value: String,
    options: List<String>,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    ExposedDropdownMenuAnchorType.PrimaryNotEditable
                ),
            singleLine = true,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(
                    expanded = expanded
                )
            },
            textStyle = TextStyle(
                fontSize = 12.sp,
                color = text
            ),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = primary,
                unfocusedBorderColor = border,
                focusedContainerColor = softSurface,
                unfocusedContainerColor = softSurface,
                focusedTextColor = text,
                unfocusedTextColor = text
            )
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 250.dp),
            containerColor = surface
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontSize = 12.sp,
                            color = if (option == value)
                                primary else text
                        )
                    },
                    onClick = {
                        onChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun ServiceChoiceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) primary else softSurface
            )
            .clickable(onClick = onClick)
            .padding(
                horizontal = 10.dp,
                vertical = 11.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (selected) Color.White else text,
            fontWeight = if (selected)
                FontWeight.SemiBold
            else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceTags(
    tags: List<String>,
    onRemove: (String) -> Unit,
    onAdd: (String) -> Unit
) {
    var adding by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        tags.forEach { tag ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(softSurface)
                    .clickable { onRemove(tag) }
                    .padding(
                        horizontal = 9.dp,
                        vertical = 7.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    tag,
                    fontSize = 11.sp,
                    color = text
                )

                Text(
                    "×",
                    fontSize = 13.sp,
                    color = secondaryText
                )
            }
        }

        if (!adding) {
            Text(
                "+ Add Tag",
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(tealTint)
                    .clickable { adding = true }
                    .padding(
                        horizontal = 9.dp,
                        vertical = 7.dp
                    ),
                fontSize = 11.sp,
                color = primary,
                fontWeight = FontWeight.Medium
            )
        }
    }

    if (adding) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ServiceTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = "Enter service tag",
                modifier = Modifier.weight(1f)
            )

            TextButton(
                onClick = {
                    val tag = input.trim()
                    if (tag.isNotEmpty() &&
                        tags.none {
                            it.equals(tag, ignoreCase = true)
                        }
                    ) {
                        onAdd(tag)
                    }
                    input = ""
                    adding = false
                }
            ) {
                Text("Add", color = primary)
            }
        }
    }
}
