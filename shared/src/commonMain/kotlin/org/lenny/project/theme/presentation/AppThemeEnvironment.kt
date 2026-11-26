package org.lenny.project.theme.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.theme.LennyTheme

@Composable
fun AppThemeEnvironment(
    viewModel: AppThemeViewModel = koinViewModel(),
    content: @Composable () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LennyTheme(
        theme = state.theme,
        content = content
    )
}
