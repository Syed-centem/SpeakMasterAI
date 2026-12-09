package com.speakmaster.ai.di

import com.speakmaster.ai.data.ai.DeepSpeechAnalyzerClient
import com.speakmaster.ai.data.ai.GeminiLiveClient
import com.speakmaster.ai.data.ai.VoiceOrchestrator
import com.speakmaster.ai.data.repository.SpeakMasterRepositoryImpl
import com.speakmaster.ai.data.security.ApiKeyStore
import com.speakmaster.ai.data.security.SecureSettingsFactory
import com.speakmaster.ai.data.db.DatabaseDriverFactory
import com.speakmaster.ai.db.SpeakMasterDatabase
import com.speakmaster.ai.domain.repository.SpeakMasterRepository
import com.speakmaster.ai.presentation.state.*
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.websocket.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.dsl.module

expect fun platformModule(): Module

fun commonModule(): Module = module {
    single {
        HttpClient(OkHttp) {
            install(WebSockets) {
                pingIntervalMillis = 20_000L
            }
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
        }
    }

    single {
        val driver = get<DatabaseDriverFactory>().createDriver()
        SpeakMasterDatabase(driver)
    }

    single<SpeakMasterRepository> { SpeakMasterRepositoryImpl(get()) }

    single { get<SecureSettingsFactory>().create() }
    single { ApiKeyStore(get()) }

    single { GeminiLiveClient(get()) }
    single { DeepSpeechAnalyzerClient(get(), get()) }
    single { VoiceOrchestrator(get(), get(), get(), get(), get()) }

    single { AppNavigationState() }
    single { StudioViewModel(get(), get(), get()) }
    single { CallViewModel(get(), get()) }
    single { AcademyViewModel(get(), get(), get()) }
    single { InterviewViewModel(get(), get()) }
    single { ProgressScheduleViewModel(get(), get()) }
    single { ApiSetupViewModel(get(), get(), get()) }
}
