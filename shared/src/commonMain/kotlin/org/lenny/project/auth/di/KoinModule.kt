package org.lenny.project.auth.di

import org.lenny.project.home.di.homeModule
import org.lenny.project.setup.di.providerSetupModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

//val sharedModule = module {
//    single<CustomerRepository> { CustomerRepositoryImpl() }
//    viewModelOf(::AuthViewModel)
//
//}


fun initializeKoin(
    config: (KoinApplication.() -> Unit)? = null,
    backendBaseUrl: String? = null
) {
    val baseUrl = backendBaseUrl?.trim()?.takeIf { it.isNotEmpty() }
    startKoin {
        config?.invoke(this)
        modules(
            platformModule(baseUrl ?: ""),
            providerSetupModule,
            homeModule,
        )
    }

}