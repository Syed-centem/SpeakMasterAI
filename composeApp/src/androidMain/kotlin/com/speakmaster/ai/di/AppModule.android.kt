package com.speakmaster.ai.di

import com.speakmaster.ai.data.audio.AudioEngine
import com.speakmaster.ai.data.db.DatabaseDriverFactory
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.data.security.SecureSettingsFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { DatabaseDriverFactory(androidContext()) }
    single { SecureSettingsFactory(androidContext()) }
    single { AudioEngine(androidContext()) }
    single { CallScheduler(androidContext()) }
}
