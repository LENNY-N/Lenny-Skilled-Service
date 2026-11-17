package org.lenny.project.home.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.lenny.project.home.presentation.providerhome.ProviderHomeViewModel

val homeModule = module {
    viewModelOf(::ProviderHomeViewModel)
}
