package org.lenny.project.auth.di

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import org.lenny.project.auth.data.remote.Service
import org.lenny.project.auth.data.remote.createAuthHttpClient
import org.lenny.project.auth.data.repository.AuthRepositoryImpl
import org.lenny.project.auth.domain.repository.AuthRepository
import org.lenny.project.auth.presentation.login.LoginViewModel
import org.lenny.project.auth.presentation.signup.SignUpViewModel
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

    single { Service(get(), get()) }

    single<AuthRepository> {
        AuthRepositoryImpl(get(), sessionManager = get())

    }

    viewModelOf(::SignUpViewModel)
    viewModelOf(::LoginViewModel)



    single<CustomerSetupRepository> {
        CustomerSetupRepositoryImpl(get())
    }

    viewModelOf(::CustomerProfileSetupViewModel)
}