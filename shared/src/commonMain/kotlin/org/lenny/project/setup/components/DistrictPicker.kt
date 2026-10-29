package org.lenny.project.setup.components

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
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistrictPicker(
    district: String,
    onChange: (String) -> Unit,
    provider: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        "Bole / Megenagna", "Bole", "Kirkos", "Yeka",
        "Nifas Silk", "Arada", "Lideta", "Kolfe Keranio", "Akaki Kality"
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Section(
            if (provider) "Primary Operating District" else "General Location / Area",
            "Choose the Addis Ababa area closest to you."
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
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
                        painter = painterResource(Res.drawable.location_icon),
                        contentDescription = "location icon",
                        modifier = Modifier.size(20.dp),
                        tint = text // Explicit color tint
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = district.ifEmpty { "Select District" },
                        color = text,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start
                    )
                    Icon(
                        painter = painterResource(Res.drawable.dropdown_icon),
                        contentDescription = "drop down icon",
                        tint = text_gray
                    )
                }
            }

            // 3. The actual dropdown menu anchored cleanly to the button layout
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    // Forces the list to scroll inside a max height of 240dp instead of expanding
                    .heightIn(max = 240.dp)
                    .background(Color.White), // Custom menu background color
                scrollState = rememberScrollState()
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                color = text // Custom selection text color
                            )
                        },
                        onClick = {
                            onChange(option)
                            expanded = false
                        },
                        colors = MenuDefaults.itemColors(
                            // Customize item click ripple and state colors here
                            textColor = text,
                            leadingIconColor = text_gray
                        )
                    )
                }
            }
        }
    }
}
