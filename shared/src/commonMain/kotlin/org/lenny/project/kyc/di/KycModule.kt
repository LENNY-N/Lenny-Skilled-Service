package org.lenny.project.kyc.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.lenny.project.kyc.data.repository.KycRepositoryImpl
import org.lenny.project.kyc.domain.repository.KycRepository
import org.lenny.project.kyc.presentation.KycViewModel

val kycModule = module {
    single<KycRepository> { KycRepositoryImpl(get()) }
    viewModel { KycViewModel(get(), get()) }
}
