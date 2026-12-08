package org.lenny.project.auth.di

import org.lenny.project.home.domain.repository.CustomerHomeRepository
import org.lenny.project.home.data.repository.CustomerHomeRepositoryImpl
import org.lenny.project.home.presentation.customerhome.CustomerHomeViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import org.lenny.project.auth.core.preferences.AppPreferences
import org.lenny.project.auth.core.preferences.AppPreferencesImpl
import org.lenny.project.auth.core.preferences.CustomerSetupPreferences
import org.lenny.project.auth.core.preferences.CustomerSetupPreferencesImpl
import org.lenny.project.auth.core.session.AndroidTokenCipher
import org.lenny.project.auth.core.session.SecureTokenStorage
import org.lenny.project.auth.core.session.SecureTokenStorageImpl
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.core.session.SessionManagerImpl
import org.lenny.project.auth.core.session.TokenCipher
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.remote.createAuthHttpClient
import org.lenny.project.auth.data.repository.AuthRepositoryImpl
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.presentation.login.LoginViewModel
import org.lenny.project.auth.presentation.signup.SignUpViewModel
import org.lenny.project.core.datastore.createAppDataStore
import org.lenny.project.core.datastore.createSessionDataStore
import org.lenny.project.core.db.LennyDatabase
import org.lenny.project.core.db.buildLennyDatabase
import org.lenny.project.navigation.appNavigation.AppNavigationViewModel
import org.lenny.project.setup.data.repository.CustomerSetupRepository
import org.lenny.project.setup.domain.repository.CustomerSetupRepositoryImpl
import org.lenny.project.setup.presentation.customerprofile.CustomerProfileSetupViewModel

private val signUpClient = named("signUpClient")
actual fun platformModule(baseUrl: String): Module = module {
    single(signUpClient) {
        createAuthHttpClient(baseUrl)
    } onClose { client ->
        client?.close()
    }

//    single { Service(get(), get()) }
    single { Service(get(signUpClient), get()) }
    single<AuthRepository> {
        AuthRepositoryImpl(get(), sessionManager = get())

    }

    viewModelOf(::SignUpViewModel)
    viewModelOf(::LoginViewModel)



    single<CustomerSetupRepository> {
        CustomerSetupRepositoryImpl(get(), getOrNull())
    }
    single(named("session_datastore")) {
        createSessionDataStore(get())
    }

    single(named("app_datastore")) {
        createAppDataStore(get())
    }
    single<CustomerHomeRepository> { CustomerHomeRepositoryImpl(get(), get(), get(), get(), getOrNull(), getOrNull()) }
    viewModel { CustomerHomeViewModel(get(), get(), getOrNull(), getOrNull()) }
    viewModel { CustomerProfileSetupViewModel(get(), get(), get(), get()) }

    single<LennyDatabase> { buildLennyDatabase(androidContext()) }

    single<TokenCipher> {
        AndroidTokenCipher()
    }

    single<SecureTokenStorage> {
        SecureTokenStorageImpl(
            get(named("session_datastore")),
            get()
        )
    }

    single<SessionManager> {
        SessionManagerImpl(get())
    }

    single<CustomerSetupPreferences> {
        CustomerSetupPreferencesImpl(
            get(named("app_datastore"))
        )
    }

    single<AppPreferences> {
        AppPreferencesImpl(
            get(named("app_datastore"))
        )
    }
    viewModelOf(::AppNavigationViewModel)
}