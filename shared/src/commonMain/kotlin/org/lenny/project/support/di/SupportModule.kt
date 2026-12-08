package org.lenny.project.support.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.lenny.project.support.data.SupportRepositoryImpl
import org.lenny.project.support.domain.SupportRepository
import org.lenny.project.support.presentation.CreateSupportRequestViewModel
import org.lenny.project.support.presentation.SupportCenterViewModel
import org.lenny.project.support.presentation.SupportRequestDetailViewModel

val supportModule = module {
    single<SupportRepository> { SupportRepositoryImpl(get(), get(), get()) }
    viewModel { SupportCenterViewModel(get()) }
    viewModel { params -> CreateSupportRequestViewModel(params.getOrNull<String>(), get()) }
    viewModel { params -> SupportRequestDetailViewModel(params.get<String>(), get()) }
}
