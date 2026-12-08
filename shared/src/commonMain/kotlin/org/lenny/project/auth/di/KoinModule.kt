package org.lenny.project.auth.di

import org.lenny.project.core.db.LennyDatabase
import org.lenny.project.home.di.homeModule
import org.lenny.project.kyc.di.kycModule
import org.lenny.project.language.di.languageModule
import org.lenny.project.messaging.di.messagingModule
import org.lenny.project.support.di.supportModule
import org.lenny.project.theme.di.themeModule
import org.lenny.project.navigation.session.MainActivityViewModel
import org.lenny.project.navigation.session.MainSessionStore
import org.lenny.project.profile.di.profileModule
import org.lenny.project.setup.di.providerSetupModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

private val databaseModule = module {
    single { get<LennyDatabase>().categoryDao() }
    single { get<LennyDatabase>().districtDao() }
}

private val sessionStoreModule = module {
    single { MainSessionStore(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModelOf(::MainActivityViewModel)
}

fun initializeKoin(
    config: (KoinApplication.() -> Unit)? = null,
    backendBaseUrl: String? = null
) {
    val baseUrl = backendBaseUrl?.trim()?.takeIf { it.isNotEmpty() }
    startKoin {
        config?.invoke(this)
        modules(
            platformModule(baseUrl ?: ""),
            passwordResetModule,
            databaseModule,
            providerSetupModule,
            homeModule,
            profileModule,
            kycModule,
            languageModule,
            themeModule,
            messagingModule,
            supportModule,
            sessionStoreModule,
        )
    }

}
