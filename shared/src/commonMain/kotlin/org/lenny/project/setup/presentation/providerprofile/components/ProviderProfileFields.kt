package org.lenny.project.setup.presentation.providerprofile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.setup.components.Section
import org.lenny.project.setup.domain.model.ProviderSetupCategory
import org.lenny.project.theme.*

@Composable
internal fun ProviderProfileSection(title: String, icon: DrawableResource) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, tint = primary)
        Spacer(Modifier.width(5.dp))
        Section(title)
    }
}

@Composable
internal fun ProviderChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, enabled: Boolean) {
    FilterChip(
        selected = selected, onClick = onClick, enabled = enabled,
        label = { Text(label, fontSize = 12.sp) },
        shape = RoundedCornerShape(7.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = softSurface, labelColor = text,
            selectedContainerColor = primary, selectedLabelColor = Color.White
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProviderPrimarySkillDropdown(
    categories: List<ProviderSetupCategory>,
    selectedId: String?,
    onSelected: (String) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = categories.firstOrNull { it.id == selectedId }
    Section(stringResource(Res.string.provider_setup_primary_skill), stringResource(Res.string.provider_setup_primary_skill_hint))
    ExposedDropdownMenuBox(expanded = expanded && enabled, onExpandedChange = { if (enabled) expanded = it }) {
        OutlinedButton(
            onClick = { expanded = true }, enabled = enabled,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, text_gray)
        ) {
            Icon(painterResource(skillIcon(selected?.name)), contentDescription = null, modifier = Modifier.size(20.dp), tint = primary)
            Spacer(Modifier.width(8.dp))
            Text(selected?.name ?: stringResource(Res.string.provider_setup_select_skill), color = text, modifier = Modifier.weight(1f))
            Icon(painterResource(Res.drawable.dropdown_icon), contentDescription = null, tint = text_gray)
        }
        ExposedDropdownMenu(
            expanded = expanded && enabled, onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 240.dp).background(surface), scrollState = rememberScrollState()
        ) {
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.name, color = text) },
                    leadingIcon = { Icon(painterResource(skillIcon(category.name)), contentDescription = null, modifier = Modifier.size(20.dp), tint = primary) },
                    onClick = { onSelected(category.id); expanded = false }
                )
            }
        }
    }
}

private fun skillIcon(name: String?): DrawableResource = when (name?.substringBefore(" / ")?.trim()?.lowercase()) {
    "plumbing" -> Res.drawable.plumbing_icon
    "electrical" -> Res.drawable.electrician_icon
    "tutor", "tutoring" -> Res.drawable.tutor_icon
    "carpentry" -> Res.drawable.carpenting_icon
    "cleaning" -> Res.drawable.cleaning_icon
    "painting" -> Res.drawable.painting_icon
    else -> Res.drawable.category_icon
}
