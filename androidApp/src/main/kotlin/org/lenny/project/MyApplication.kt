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
            backendBaseUrl ="https://lenny-mbqd.onrender.com"
        )
//
//
//        )
//        Firebase.initialize(context = this)
    }
}