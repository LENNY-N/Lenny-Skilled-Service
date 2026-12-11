package org.lenny.project.profile.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.profile.data.*
import org.lenny.project.profile.domain.*
import org.lenny.project.profile.presentation.*

val profileModule = module {
    single<CustomerProfileRepository> { CustomerProfileRepositoryImpl(get(), get(), get(), getOrNull()) }
    single<ProviderProfileRepository> { ProviderProfileRepositoryImpl(get(), get(), get(), getOrNull()) }
    single<ProfileAccountRepository> {
        ProfileAccountRepositoryImpl(
            service = get(),
            session = get(),
            languagePreferences = get(),
            appPreferences = getOrNull(),
            customerPreferences = getOrNull()
        ) {
            getKoin().getOrNull<MainSessionStore>()?.recordLocalPreferenceWrite()
        }
    }
    viewModel { CustomerProfileViewModel(get(), get(), get(), get(), get()) }
    viewModel { ProviderProfileViewModel(get(), get(), get(), get(), get(), getOrNull()) }
    viewModel { SettingsViewModel(get(), get(), getOrNull(), getOrNull(), getOrNull(), getOrNull()) }
}
