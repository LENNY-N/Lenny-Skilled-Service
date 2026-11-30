package org.lenny.project.messaging.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.lenny.project.messaging.data.MessagingRepositoryImpl
import org.lenny.project.messaging.domain.MessagingRepository
import org.lenny.project.messaging.presentation.ChatLaunchArgs
import org.lenny.project.messaging.presentation.ChatViewModel
import org.lenny.project.messaging.presentation.ConversationsViewModel

val messagingModule = module {
    single<MessagingRepository> { MessagingRepositoryImpl(get(), get(), get(), get(), get()) }
    viewModel { ConversationsViewModel(get(), get(), getOrNull()) }
    viewModel { params -> ChatViewModel(params.get<ChatLaunchArgs>(), get(), get()) }
}
