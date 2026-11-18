package org.lenny.project.language.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.lenny.project.language.data.AppLanguagePreferencesImpl
import org.lenny.project.language.data.AppLanguageRepositoryImpl
import org.lenny.project.language.domain.AppLanguagePreferences
import org.lenny.project.language.domain.AppLanguageRepository
import org.lenny.project.language.presentation.AppLanguageViewModel
import org.lenny.project.language.presentation.LanguageSelectorViewModel
import org.lenny.project.navigation.session.MainSessionStore

val languageModule = module {
    single<AppLanguagePreferences> { AppLanguagePreferencesImpl(get(named("app_datastore"))) }
    single<AppLanguageRepository> {
        AppLanguageRepositoryImpl(get(), get(), get()) {
            getKoin().getOrNull<MainSessionStore>()?.recordLocalPreferenceWrite()
        }
    }
    viewModel { AppLanguageViewModel(get(), get(), get()) }
    viewModelOf(::LanguageSelectorViewModel)
}
