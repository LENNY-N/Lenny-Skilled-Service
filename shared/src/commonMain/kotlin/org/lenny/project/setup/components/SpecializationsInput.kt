package org.lenny.project.setup.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.setup_add_specialization_e_g_sanitary_fixtures_pvc_welding
import lenny.shared.generated.resources.setup_professional_specializations
import lenny.shared.generated.resources.setup_remove_value
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.add_icon
import lenny.shared.generated.resources.close_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpecializationsInput(
    specializations: List<String>,
    onSpecializationsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(Res.string.setup_professional_specializations),
            style = MaterialTheme.typography.titleSmall,
            color = text,
            fontWeight = FontWeight.SemiBold
        )

        if (specializations.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                specializations.forEach { specialization ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(softSurface)
                            .padding(
                                start = 14.dp,
                                end = 10.dp,
                                top = 9.dp,
                                bottom = 9.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = specialization,
                            style = MaterialTheme.typography.bodyMedium,
                            color = text,
                            maxLines = 1
                        )

                        Icon(
                            painter = painterResource(Res.drawable.close_icon),
                            contentDescription = stringResource(Res.string.setup_remove_value, specialization),
                            tint = secondaryText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    onSpecializationsChange(
                                        specializations - specialization
                                    )
                                }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = stringResource(Res.string.setup_add_specialization_e_g_sanitary_fixtures_pvc_welding),
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.add_icon),
                    contentDescription = null,
                    tint = secondaryText
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = surface,
                unfocusedContainerColor = surface,
                focusedBorderColor = primary,
                unfocusedBorderColor = border,
                cursorColor = primary,
                focusedTextColor = text,
                unfocusedTextColor = text
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    val value = input.trim()

                    if (value.isNotEmpty() &&
                        specializations.none {
                            it.equals(value, ignoreCase = true)
                        }
                    ) {
                        onSpecializationsChange(
                            specializations + value
                        )
                    }
                    input = ""
                }
            )
        )
    }
}
