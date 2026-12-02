package org.lenny.project.auth.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.lenny.project.auth.data.repository.PasswordResetRepositoryImpl
import org.lenny.project.auth.domain.repository.PasswordResetRepository
import org.lenny.project.auth.domain.usecase.PasswordResetUseCases
import org.lenny.project.auth.domain.usecase.RequestPasswordResetCode
import org.lenny.project.auth.domain.usecase.ResetPassword
import org.lenny.project.auth.presentation.passwordreset.ForgotPasswordViewModel

val passwordResetModule = module {
    single<PasswordResetRepository> { PasswordResetRepositoryImpl(get()) }
    factory { PasswordResetUseCases(RequestPasswordResetCode(get()), ResetPassword(get())) }
    viewModelOf(::ForgotPasswordViewModel)
}
