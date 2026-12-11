package org.lenny.project.home.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.lenny.project.home.presentation.describeissue.DescribeIssueViewModel
import org.koin.dsl.module
import org.lenny.project.home.presentation.providerhome.ProviderHomeViewModel
import org.lenny.project.home.presentation.servicedetails.ServiceDetailsViewModel
import org.lenny.project.home.domain.repository.ProviderHomeRepository
import org.lenny.project.home.data.repository.ProviderHomeRepositoryImpl
import org.lenny.project.jobs.data.repository.DataStoreSubmittedFeedbackStore
import org.lenny.project.jobs.data.repository.DataStoreSubmittedProposalsStore
import org.lenny.project.jobs.data.repository.JobsRepositoryImpl
import org.lenny.project.jobs.data.repository.SubmittedFeedbackStore
import org.lenny.project.jobs.data.repository.SubmittedProposalsStore
import org.lenny.project.jobs.domain.model.JobsRole
import org.lenny.project.jobs.domain.repository.JobsRepository
import org.lenny.project.jobs.presentation.CustomerBookingDetailsViewModel
import org.lenny.project.jobs.presentation.JobsViewModel
import org.lenny.project.jobs.presentation.JobsDetailTarget
import org.lenny.project.jobs.presentation.ReviewInvitationViewModel
import org.lenny.project.providers.data.repository.ProvidersRepositoryImpl
import org.lenny.project.providers.domain.repository.ProvidersRepository
import org.lenny.project.providers.presentation.MatchingProvidersViewModel
import org.lenny.project.providers.presentation.ProviderDetailsViewModel
import org.lenny.project.jobs.presentation.PostingViewModel
import org.lenny.project.proposals.presentation.JobProposalsViewModel

val homeModule = module {
    single<org.lenny.project.home.domain.repository.CategorySuggestionRepository> {
        org.lenny.project.home.data.repository.CategorySuggestionRepositoryImpl(get(), get(), get())
    }
    viewModelOf(::DescribeIssueViewModel)
    viewModel { params ->
        org.lenny.project.notifications.presentation.NotificationsViewModel(
            org.lenny.project.notifications.data.NotificationsRepositoryImpl(get(), get(), params.get<String>())
        )
    }
    single<org.lenny.project.customers.domain.ProviderCustomersRepository> {
        org.lenny.project.customers.data.ProviderCustomersRepositoryImpl(get())
    }
    viewModel { org.lenny.project.customers.presentation.ProviderCustomerViewModel(get()) }
    single<ProviderHomeRepository> { ProviderHomeRepositoryImpl(get(), get(), get()) }
    viewModelOf(::ProviderHomeViewModel)
    single<ProvidersRepository> { ProvidersRepositoryImpl(get(), getOrNull()) }
    viewModelOf(::MatchingProvidersViewModel)
    viewModelOf(::ProviderDetailsViewModel)
    viewModelOf(::PostingViewModel)
    viewModelOf(::JobProposalsViewModel)
    viewModelOf(::ServiceDetailsViewModel)
    single<SubmittedProposalsStore> { DataStoreSubmittedProposalsStore(get(named("app_datastore"))) }
    single<SubmittedFeedbackStore> { DataStoreSubmittedFeedbackStore(get(named("app_datastore"))) }
    single<JobsRepository> { JobsRepositoryImpl(get(), get(), getOrNull(), get(), get()) }
    viewModelOf(::ReviewInvitationViewModel)
    viewModel { CustomerBookingDetailsViewModel(get(), get(), getOrNull()) }
    viewModel { params ->
        JobsViewModel(get(), params.get<JobsRole>(), params.get<String>(), params.getOrNull<JobsDetailTarget>(), get(), getOrNull(), getOrNull())
    }
}
