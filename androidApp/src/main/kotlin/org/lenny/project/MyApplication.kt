package org.lenny.project

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.lenny.project.auth.di.initializeKoin

class MyApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        initializeKoin(
            config = {
                androidContext(this@MyApplication)
            },
            backendBaseUrl ="http://localhost:8082"
        )
//
//
//        )
//        Firebase.initialize(context = this)
    }
}