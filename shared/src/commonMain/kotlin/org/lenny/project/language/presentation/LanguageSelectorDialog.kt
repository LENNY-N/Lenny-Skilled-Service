package org.lenny.project.language.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import lenny.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.lenny.project.language.domain.AppLanguage
import org.lenny.project.language.domain.LanguageError

@Composable
fun LanguageSelectorDialog(state: LanguageSelectorUiState, onEvent: (LanguageSelectorUiEvent) -> Unit) {
    if (!state.isOpen) return
    val busy = state.language.isLoading || state.language.isSaving
    AlertDialog(
        onDismissRequest = { onEvent(LanguageSelectorUiEvent.Dismiss) },
        title = { Text(stringResource(Res.string.language_select_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.language_select_description))
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .selectable(
                                selected = state.language.language == language,
                                enabled = !busy,
                                role = Role.RadioButton,
                                onClick = { onEvent(LanguageSelectorUiEvent.Select(language)) }
                            ).padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = state.language.language == language, onClick = null, enabled = !busy)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(when (language) {
                            AppLanguage.ENGLISH -> Res.string.language_english_native
                            AppLanguage.AMHARIC -> Res.string.setup_language_amharic_native
                        }))
                    }
                }
                if (busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(if (state.language.isSaving) Res.string.language_saving else Res.string.language_loading))
                }
                state.language.error?.let { error ->
                    Text(
                        stringResource(when (error) {
                            LanguageError.LOAD -> Res.string.language_load_failed
                            LanguageError.SAVE -> Res.string.language_save_failed
                            LanguageError.CACHE -> Res.string.language_cache_failed
                        }),
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = { onEvent(LanguageSelectorUiEvent.Retry) }, enabled = !busy) {
                        Text(stringResource(Res.string.profile_retry))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(LanguageSelectorUiEvent.Dismiss) }, enabled = !state.language.isSaving) {
                Text(stringResource(Res.string.profile_close))
            }
        }
    )
}
