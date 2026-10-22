package org.lenny.project

import android.app.Application
import org.koin.android.ext.koin.androidContext

class MyApplication: Application() {
    override fun onCreate() {
        super.onCreate()
//        initializeKoin(
//            config = {
//                androidContext(this@MyApplication)
//            },
//
//
//        )
//        Firebase.initialize(context = this)
    }
}