package org.lenny.project.setup.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.lenny.project.auth.core.preferences.ProviderSetupPreferences
import org.lenny.project.auth.core.preferences.ProviderSetupPreferencesImpl
import org.lenny.project.setup.data.repository.ProviderSetupRepositoryImpl
import org.lenny.project.setup.data.repository.ProviderAttachmentRepositoryImpl
import org.lenny.project.setup.domain.repository.ProviderAttachmentRepository
import org.lenny.project.setup.domain.repository.ProviderSetupRepository
import org.lenny.project.setup.presentation.providerprofile.ProviderSetupViewModel

val providerSetupModule = module {
    single<ProviderSetupPreferences> { ProviderSetupPreferencesImpl(get(named("app_datastore"))) }
    single<ProviderSetupRepository> { ProviderSetupRepositoryImpl(get(), get(), get(), get(), getOrNull()) }
    single<ProviderAttachmentRepository> { ProviderAttachmentRepositoryImpl() }
    viewModel { ProviderSetupViewModel(get(), get(), get()) }
}
