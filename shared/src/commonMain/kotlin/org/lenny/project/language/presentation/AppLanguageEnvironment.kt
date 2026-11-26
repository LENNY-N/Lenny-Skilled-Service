package org.lenny.project.language.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lenny.project.language.domain.AppLanguage

// Static locals invalidate the resource-reading subtree while retaining its
// remember/saveable/navigation state. A locale key around the app would reset it.
internal val LocalResourceLocale = staticCompositionLocalOf { AppLanguage.ENGLISH }

@Composable
fun AppLanguageEnvironment(
    viewModel: AppLanguageViewModel = koinViewModel(),
    content: @Composable () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProvidePlatformLocale(state.language.code) {
        ResourceLocaleProvider(state.language, content)
    }
}

@Composable
internal fun ResourceLocaleProvider(language: AppLanguage, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalResourceLocale provides language, content = content)
}

@Composable
expect fun ProvidePlatformLocale(language: String, content: @Composable () -> Unit)
