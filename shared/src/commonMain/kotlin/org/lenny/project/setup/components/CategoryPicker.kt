package org.lenny.project.setup.components

import org.lenny.project.utils.localizedOptionLabel
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.provider_setup_primary_skill
import lenny.shared.generated.resources.provider_setup_select_skill
import lenny.shared.generated.resources.setup_category_icon
import lenny.shared.generated.resources.setup_drop_down_icon
import lenny.shared.generated.resources.setup_select_the_category_that_best_matches_the_job
import lenny.shared.generated.resources.setup_service_needed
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
import lenny.shared.generated.resources.carpenting_icon
import lenny.shared.generated.resources.category_icon
import lenny.shared.generated.resources.cleaning_icon
import lenny.shared.generated.resources.dropdown_icon
import lenny.shared.generated.resources.electrician_icon
import lenny.shared.generated.resources.painting_icon
import lenny.shared.generated.resources.plumbing_icon
import lenny.shared.generated.resources.tutor_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.primary
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray

data class Category(
    val name: String,
    val iconRes: DrawableResource
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPicker(
    selectedCategoryName: String,
    onChange: (String) -> Unit,
    provider: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    // 2. Define your list of categories with their corresponding icons
    val categories = remember {
        listOf(
            Category("Plumbing", Res.drawable.plumbing_icon),
            Category("Electrical", Res.drawable.electrician_icon),
            Category("Tutor", Res.drawable.tutor_icon),
            Category("Carpentry", Res.drawable.carpenting_icon),
            Category("Cleaning", Res.drawable.cleaning_icon),
            Category("Painting", Res.drawable.painting_icon)
        )
    }

    // Find the currently selected category object to grab its icon
    val currentCategory = categories.find { it.name == selectedCategoryName }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Section(
            if (provider) stringResource(Res.string.provider_setup_primary_skill) else stringResource(Res.string.setup_service_needed),
            stringResource(Res.string.setup_select_the_category_that_best_matches_the_job)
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
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, text_gray)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 3. Dynamic Left Icon: Shows the specific job icon if selected, otherwise a default category icon
                    Icon(
                        painter = painterResource(
                            currentCategory?.iconRes ?: Res.drawable.category_icon
                        ),
                        contentDescription = stringResource(Res.string.setup_category_icon),
                        modifier = Modifier.size(20.dp),
                        tint = primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = localizedOptionLabel(selectedCategoryName).ifEmpty { stringResource(Res.string.provider_setup_select_skill) },
                        color = text,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start
                    )
                    Icon(
                        painter = painterResource(Res.drawable.dropdown_icon),
                        contentDescription = stringResource(Res.string.setup_drop_down_icon),
                        tint = text_gray
                    )
                }
            }

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .heightIn(max = 240.dp) // Caps the height and forces scrolling inside the menu
                    .background(Color.White),
                scrollState = rememberScrollState()
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = localizedOptionLabel(category.name),
                                color = text
                            )
                        },
                        // 4. Show the matching icon next to the text inside the dropdown list options
                        leadingIcon = {
                            Icon(
                                painter = painterResource(category.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = text_gray
                            )
                        },
                        onClick = {
                            onChange(category.name)
                            expanded = false
                        },
                        colors = MenuDefaults.itemColors(textColor = text)
                    )
                }
            }
        }
    }
}
