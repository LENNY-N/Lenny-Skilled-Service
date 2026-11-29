package org.lenny.project.setup.components

import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.setup_choose_the_addis_ababa_area_closest_to_you
import lenny.shared.generated.resources.setup_general_location_area
import lenny.shared.generated.resources.setup_primary_operating_district
import lenny.shared.generated.resources.setup_select_district
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.location_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.auth.core.preferences.ServiceArea
import org.lenny.project.theme.surface
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray


// Customer district picker
@Composable
fun DistrictPicker(
    serviceArea: ServiceArea?,
    options: List<ServiceArea>,
    onChange: (ServiceArea) -> Unit,
    enabled: Boolean = true
) {
    DistrictPickerContent(
        district = serviceArea?.name.orEmpty(),
        options = options,
        optionLabel = { it.name },
        onChange = onChange,
        provider = false,
        enabled = enabled
    )
}


// Existing provider district picker
@Composable
fun DistrictPicker(
    district: String,
    onChange: (String) -> Unit,
    provider: Boolean = false,
    enabled: Boolean = true
) {
    val options = remember {
        listOf(
            "Bole / Megenagna",
            "Bole",
            "Kirkos",
            "Yeka",
            "Nifas Silk",
            "Arada",
            "Lideta",
            "Kolfe Keranio",
            "Akaki Kality"
        )
    }

    DistrictPickerContent(
        district = district,
        options = options,
        optionLabel = { localizedOptionLabel(it) },
        selectedLabel = localizedOptionLabel(district),
        onChange = onChange,
        provider = provider,
        enabled = enabled
    )
}


// Shared district picker UI
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> DistrictPickerContent(
    district: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onChange: (T) -> Unit,
    provider: Boolean = false,
    enabled: Boolean = true,
    selectedLabel: String = district
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    val canExpand = enabled && options.isNotEmpty()

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Section(
            title = if (provider) {
                stringResource(Res.string.setup_primary_operating_district)
            } else {
                stringResource(Res.string.setup_general_location_area)
            },
            description = stringResource(Res.string.setup_choose_the_addis_ababa_area_closest_to_you),
            isRequired = true
        )

        ExposedDropdownMenuBox(
            expanded = expanded && canExpand,
            onExpandedChange = {
                expanded = it && canExpand
            }
        ) {
            OutlinedButton(
                onClick = {
                    expanded = true
                },
                enabled = canExpand,
                modifier = Modifier
                    .menuAnchor(
                        MenuAnchorType.PrimaryNotEditable,
                        enabled = canExpand
                    )
                    .fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent
                ),
                border = BorderStroke(1.dp, text_gray)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(
                            Res.drawable.location_icon
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = text
                    )

                    Spacer(Modifier.width(5.dp))

                    Text(
                        text = selectedLabel.ifEmpty {
                            stringResource(Res.string.setup_select_district)
                        },
                        color = text,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start
                    )

                    Icon(
                        painter = painterResource(
                            Res.drawable.dropdown_icon
                        ),
                        contentDescription = null,
                        tint = text_gray
                    )
                }
            }

            ExposedDropdownMenu(
                expanded = expanded && canExpand,
                onDismissRequest = {
                    expanded = false
                },
                modifier = Modifier
                    .heightIn(max = 240.dp)
                    .background(surface),
                scrollState = rememberScrollState()
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = optionLabel(option),
                                color = text
                            )
                        },
                        onClick = {
                            expanded = false

                            if (canExpand) {
                                onChange(option)
                            }
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = text,
                            leadingIconColor = text_gray
                        )
                    )
                }
            }
        }
    }
}