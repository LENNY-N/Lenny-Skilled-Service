package org.lenny.project.home.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.lenny.project.home.presentation.providerhome.ProviderHomeViewModel
import org.lenny.project.home.domain.repository.ProviderHomeRepository
import org.lenny.project.home.data.repository.ProviderHomeRepositoryImpl
import org.lenny.project.jobs.data.repository.SessionJobsRepository
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.JobsViewModel

val homeModule = module {
    single<ProviderHomeRepository> { ProviderHomeRepositoryImpl(get(), get(), get()) }
    viewModelOf(::ProviderHomeViewModel)
    factory<JobsRepository> { SessionJobsRepository() }
    viewModel { (repository: JobsRepository, role: JobsRole, accountId: String) ->
        JobsViewModel(repository, role, accountId)
    }
}
