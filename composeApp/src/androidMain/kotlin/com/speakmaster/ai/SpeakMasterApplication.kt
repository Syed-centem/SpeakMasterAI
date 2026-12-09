package com.speakmaster.ai

import android.app.Application
import com.speakmaster.ai.di.commonModule
import com.speakmaster.ai.di.platformModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class SpeakMasterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SpeakMasterApplication)
            modules(commonModule(), platformModule())
        }
    }
}
