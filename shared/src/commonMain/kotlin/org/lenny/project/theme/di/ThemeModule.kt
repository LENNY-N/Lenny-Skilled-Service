package org.lenny.project.theme.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.lenny.project.theme.data.AppThemePreferencesImpl
import org.lenny.project.theme.data.AppThemeRepositoryImpl
import org.lenny.project.theme.domain.AppThemePreferences
import org.lenny.project.theme.domain.AppThemeRepository
import org.lenny.project.theme.presentation.AppThemeViewModel
import org.lenny.project.theme.presentation.ThemeSelectorViewModel

val themeModule = module {
    single<AppThemePreferences> { AppThemePreferencesImpl(get(named("app_datastore"))) }
    single<AppThemeRepository> { AppThemeRepositoryImpl(get()) }
    viewModel { AppThemeViewModel(get()) }
    viewModelOf(::ThemeSelectorViewModel)
}
