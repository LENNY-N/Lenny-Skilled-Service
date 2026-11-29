package org.lenny.project.theme.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.profile_close
import lenny.shared.generated.resources.profile_retry
import lenny.shared.generated.resources.theme_dark
import lenny.shared.generated.resources.theme_dark_desc
import lenny.shared.generated.resources.theme_light_alt
import lenny.shared.generated.resources.theme_light_alt_desc
import lenny.shared.generated.resources.theme_light_main
import lenny.shared.generated.resources.theme_light_main_desc
import lenny.shared.generated.resources.theme_load_failed
import lenny.shared.generated.resources.theme_loading
import lenny.shared.generated.resources.theme_save_failed
import lenny.shared.generated.resources.theme_saving
import lenny.shared.generated.resources.theme_select_description
import lenny.shared.generated.resources.theme_select_title
import lenny.shared.generated.resources.theme_system
import lenny.shared.generated.resources.theme_system_desc
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.theme.LennyTheme
import org.lenny.project.theme.border
import org.lenny.project.theme.domain.AppTheme
import org.lenny.project.theme.domain.ThemeError
import org.lenny.project.theme.paletteFor
import org.lenny.project.theme.primary
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

fun AppTheme.labelResource(): StringResource = when (this) {
    AppTheme.SYSTEM -> Res.string.theme_system
    AppTheme.LIGHT_MAIN -> Res.string.theme_light_main
    AppTheme.LIGHT_ALT -> Res.string.theme_light_alt
    AppTheme.DARK -> Res.string.theme_dark
}

private fun AppTheme.descriptionResource(): StringResource = when (this) {
    AppTheme.SYSTEM -> Res.string.theme_system_desc
    AppTheme.LIGHT_MAIN -> Res.string.theme_light_main_desc
    AppTheme.LIGHT_ALT -> Res.string.theme_light_alt_desc
    AppTheme.DARK -> Res.string.theme_dark_desc
}

@Composable
fun ThemeSelectorDialog(
    state: ThemeSelectorUiState,
    onEvent: (ThemeSelectorUiEvent) -> Unit
) {
    if (!state.isOpen) return
    val busy = state.themeState.isLoading || state.themeState.isSaving
    val systemDark = isSystemInDarkTheme()
    AlertDialog(
        onDismissRequest = { onEvent(ThemeSelectorUiEvent.Dismiss) },
        title = { Text(stringResource(Res.string.theme_select_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.theme_select_description))
                AppTheme.entries.forEach { option ->
                    val previewPalette = paletteFor(option, systemDark)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = state.themeState.theme == option,
                                enabled = !busy,
                                role = Role.RadioButton,
                                onClick = { onEvent(ThemeSelectorUiEvent.Select(option)) }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.themeState.theme == option,
                            onClick = null,
                            enabled = !busy,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = primary,
                                unselectedColor = text,
                                disabledSelectedColor = primary,
                                disabledUnselectedColor = surface
                            )
                            ,
                            modifier = Modifier.size(40.dp)



                        )

                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(option.labelResource()),
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                            Text(
                                text = stringResource(option.descriptionResource()),
                                fontSize = 12.sp,
                                color = LennyTheme.colors.secondaryText
                            )
                        }
                        ThemeSwatchPreview(
                            primaryColor = previewPalette.primary,
                            backgroundColor = previewPalette.background,
                            borderColor = previewPalette.border
                        )
                    }
                }
                if (busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(
                        stringResource(
                            if (state.themeState.isSaving) Res.string.theme_saving else Res.string.theme_loading
                        )
                    )
                }
                state.themeState.error?.let { error ->
                    Text(
                        stringResource(
                            when (error) {
                                ThemeError.LOAD -> Res.string.theme_load_failed
                                ThemeError.SAVE -> Res.string.theme_save_failed
                            }
                        ),
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(
                        onClick = { onEvent(ThemeSelectorUiEvent.Retry) },
                        enabled = !busy
                    ) {
                        Text(stringResource(Res.string.profile_retry))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(ThemeSelectorUiEvent.Dismiss) },
                enabled = !state.themeState.isSaving
            ) {
                Text(stringResource(Res.string.profile_close))
            }
        }
    )
}

@Composable
private fun ThemeSwatchPreview(
    primaryColor: Color,
    backgroundColor: Color,
    borderColor: Color
) {
    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(backgroundColor)
                .border(1.dp, borderColor, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(primaryColor)
                .border(1.dp, borderColor, CircleShape)
        )
    }


}
