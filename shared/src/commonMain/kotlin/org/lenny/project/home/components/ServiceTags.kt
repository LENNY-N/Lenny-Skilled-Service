package org.lenny.project.home.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_add_tag
import lenny.shared.generated.resources.home_enter_service_tag
import lenny.shared.generated.resources.provider_setup_add
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.*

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
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = tag,
                    fontSize = 11.sp,
                    color = text
                )

                Text(
                    text = "×",
                    fontSize = 13.sp,
                    color = secondaryText
                )
            }
        }

        if (!adding) {
            Text(
                text = stringResource(Res.string.home_add_tag),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(tealTint)
                    .clickable { adding = true }
                    .padding(horizontal = 9.dp, vertical = 7.dp),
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
                placeholder = stringResource(Res.string.home_enter_service_tag),
                modifier = Modifier.weight(1f)
            )

            TextButton(
                onClick = {
                    val tag = input.trim()
                    if (tag.isNotEmpty() && tags.none { it.equals(tag, ignoreCase = true) }) {
                        onAdd(tag)
                    }
                    input = ""
                    adding = false
                }
            ) {
                Text(stringResource(Res.string.provider_setup_add), color = primary)
            }
        }
    }
}
