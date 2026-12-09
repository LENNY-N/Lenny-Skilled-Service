package org.lenny.project.jobs.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.jobs_add_anything_you_d_like_the_provider_to_know_before_responding
import lenny.shared.generated.resources.jobs_e_g_please_bring_standard_1_5_inch_p_trap_fittings
import lenny.shared.generated.resources.jobs_message_to_provider_optional
import lenny.shared.generated.resources.Res
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lenny.project.theme.*

@Composable
fun InvitationMessageCard(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxCharacters: Int = 500
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = surface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.jobs_message_to_provider_optional),
                    modifier = Modifier.weight(1f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text
                )

                Text(
                    text = "${value.length}/$maxCharacters",
                    fontSize = 10.sp,
                    color = secondaryText
                )
            }

            OutlinedTextField(
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                value = value,
                onValueChange = { updated ->
                    if (updated.length <= maxCharacters) {
                        onValueChange(updated)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 95.dp),
                minLines = 4,
                maxLines = 6,
                placeholder = {
                    Text(
                        text = stringResource(Res.string.jobs_add_anything_you_d_like_the_provider_to_know_before_responding),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = secondaryText
                    )
                },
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
                    cursorColor = primary
                )
            )

//            Text(
//                text = stringResource(Res.string.jobs_e_g_please_bring_standard_1_5_inch_p_trap_fittings),
//                fontSize = 10.sp,
//                color = secondaryText
//            )
        }
    }
}
