package org.lenny.project.setup.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.setup.domain.model.normalizeProviderTime
import org.lenny.project.theme.darkerSurface
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.tealTint
import org.lenny.project.theme.text

@Composable
internal fun TimePicker(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val normalized = normalizeProviderTime(value)
    val hour = normalized?.substring(0, 2)?.toInt() ?: 0
    val minute = normalized?.substring(3, 5)?.toInt() ?: 0
    val displayHour = (hour + 11) % 12 + 1
    val am = stringResource(Res.string.provider_setup_time_am)
    val pm = stringResource(Res.string.provider_setup_time_pm)
    val displayTime = if (normalized == null) label else {
        stringResource(
            Res.string.provider_setup_time_display,
            displayHour.twoDigits(),
            minute.twoDigits(),
            if (hour < 12) am else pm
        )
    }
    var expanded by remember { mutableStateOf(false) }
    val foreground = if (enabled) text else secondaryText

    Box(modifier) {
        Box(
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = enabled, role = Role.Button) { expanded = true }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = darkerSurface
            ) {
                Row(
                    Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(painterResource(Res.drawable.time_icon), null, Modifier.size(12.dp), tint = secondaryText)
                    Text(
                        displayTime,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(painterResource(Res.drawable.dropdown_icon), null, Modifier.size(10.dp), tint = foreground)
                }
            }
        }

        if (expanded && enabled) {
            TimePickerMenu(
                displayHour = displayHour,
                minute = minute,
                period = hour / 12,
                seconds = normalized?.substring(6, 8) ?: "00",
                am = am,
                pm = pm,
                onDismiss = { expanded = false },
                onChange = {
                    onChange(it)
                    expanded = false
                }
            )
        }
    }
}

@Composable
private fun TimePickerMenu(
    displayHour: Int,
    minute: Int,
    period: Int,
    seconds: String,
    am: String,
    pm: String,
    onDismiss: () -> Unit,
    onChange: (String) -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(displayHour) }
    var selectedMinute by remember { mutableIntStateOf(minute) }
    var selectedPeriod by remember { mutableIntStateOf(period) }

    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        modifier = Modifier.width(224.dp),
        containerColor = surface
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimeOptionColumn(
                label = stringResource(Res.string.provider_setup_time_hour),
                options = 1..12,
                initial = displayHour,
                selected = selectedHour,
                optionLabel = { it.twoDigits() },
                onSelect = { selectedHour = it },
                modifier = Modifier.weight(1f)
            )
            TimeOptionColumn(
                label = stringResource(Res.string.provider_setup_time_minute),
                options = 0..59,
                initial = minute,
                selected = selectedMinute,
                optionLabel = { it.twoDigits() },
                onSelect = { selectedMinute = it },
                modifier = Modifier.weight(1f)
            )
            TimeOptionColumn(
                label = stringResource(Res.string.provider_setup_time_period),
                options = 0..1,
                initial = 0,
                selected = selectedPeriod,
                optionLabel = { if (it == 0) am else pm },
                onSelect = { selectedPeriod = it },
                modifier = Modifier.weight(1f)
            )
        }
        TextButton(
            onClick = {
                val hour = selectedHour % 12 + selectedPeriod * 12
                onChange("${hour.twoDigits()}:${selectedMinute.twoDigits()}:$seconds")
            },
            modifier = Modifier.align(Alignment.End).padding(end = 8.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = primary)
        ) {
            Text(stringResource(Res.string.provider_setup_time_apply))
        }
    }
}

@Composable
private fun TimeOptionColumn(
    label: String,
    options: IntRange,
    initial: Int,
    selected: Int,
    optionLabel: (Int) -> String,
    onSelect: (Int) -> Unit,
    modifier: Modifier
) {
    val rowHeight = 40.dp
    val initialOffset = with(LocalDensity.current) { (rowHeight * (initial - options.first)).roundToPx() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = secondaryText)
        Column(
            Modifier.height(128.dp)
                .verticalScroll(rememberScrollState(initialOffset))
                .selectableGroup()
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSelected) tealTint else surface
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(rowHeight).selectable(
                            selected = isSelected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            optionLabel(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) primary else text
                        )
                    }
                }
            }
        }
    }
}

private fun Int.twoDigits() = toString().padStart(2, '0')
