package org.lenny.project

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.lenny.project.push.AndroidPush
import org.lenny.project.auth.di.initializeKoin

class MyApplication: Application() {
    internal lateinit var push: AndroidPush
        private set
    override fun onCreate() {
        super.onCreate()
        initializeKoin(
            config = {
                androidContext(this@MyApplication)
            },
            backendBaseUrl = BuildConfig.LENNY_API_BASE_URL.ifBlank { "https://lenny.tera.et/" }
        )
        val koin = GlobalContext.get()
        push = AndroidPush(this, koin.get(), koin.get())
    }
}