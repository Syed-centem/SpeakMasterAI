package com.speakmaster.ai.data.security

import com.russhwolf.settings.Settings
import com.speakmaster.ai.domain.model.ApiKeysConfig
import com.speakmaster.ai.domain.model.GeminiLiveModel
import com.speakmaster.ai.domain.model.ThinkingLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ApiKeyStore(
    private val settings: Settings
) {
    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<ApiKeysConfig> = _config.asStateFlow()

    fun current(): ApiKeysConfig = _config.value

    fun save(updated: ApiKeysConfig) {
        settings.putString(KEY_GEMINI, updated.geminiApiKey.trim())
        settings.putString(KEY_DEEPGRAM, updated.deepgramApiKey.trim())
        settings.putString(KEY_ELEVENLABS, updated.elevenLabsApiKey.trim())
        settings.putString(KEY_ELEVENLABS_VOICE, updated.elevenLabsVoiceId.trim().ifBlank { DEFAULT_ELEVENLABS_VOICE })
        settings.putString(KEY_GEMINI_VOICE, updated.geminiVoiceName.trim().ifBlank { DEFAULT_GEMINI_VOICE })
        settings.putBoolean(KEY_PREFER_AURA, updated.preferDeepgramAuraTts)
        settings.putString(KEY_LIVE_MODEL, updated.liveModelId.ifBlank { GeminiLiveModel.GEMINI_4_LIVE.modelId })
        settings.putString(KEY_FALLBACK_LIVE_MODEL, updated.fallbackLiveModelId.ifBlank { GeminiLiveModel.GEMINI_3_8_LIVE.modelId })
        settings.putString(KEY_ENGLISH_THINKING, updated.englishThinkingLevel.name)
        settings.putString(KEY_INTERVIEW_THINKING, updated.interviewThinkingLevel.name)
        _config.value = readConfig()
    }

    fun clearAll() {
        settings.remove(KEY_GEMINI)
        settings.remove(KEY_DEEPGRAM)
        settings.remove(KEY_ELEVENLABS)
        _config.value = readConfig()
    }

    private fun readConfig(): ApiKeysConfig = ApiKeysConfig(
        geminiApiKey = settings.getString(KEY_GEMINI, ""),
        deepgramApiKey = settings.getString(KEY_DEEPGRAM, ""),
        elevenLabsApiKey = settings.getString(KEY_ELEVENLABS, ""),
        elevenLabsVoiceId = settings.getString(KEY_ELEVENLABS_VOICE, DEFAULT_ELEVENLABS_VOICE),
        geminiVoiceName = settings.getString(KEY_GEMINI_VOICE, DEFAULT_GEMINI_VOICE),
        preferDeepgramAuraTts = settings.getBoolean(KEY_PREFER_AURA, false),
        liveModelId = settings.getString(KEY_LIVE_MODEL, GeminiLiveModel.GEMINI_4_LIVE.modelId),
        fallbackLiveModelId = settings.getString(KEY_FALLBACK_LIVE_MODEL, GeminiLiveModel.GEMINI_3_8_LIVE.modelId),
        englishThinkingLevel = runCatching {
            ThinkingLevel.valueOf(settings.getString(KEY_ENGLISH_THINKING, ThinkingLevel.LOW.name))
        }.getOrDefault(ThinkingLevel.LOW),
        interviewThinkingLevel = runCatching {
            ThinkingLevel.valueOf(settings.getString(KEY_INTERVIEW_THINKING, ThinkingLevel.HIGH.name))
        }.getOrDefault(ThinkingLevel.HIGH)
    )

    companion object {
        private const val KEY_GEMINI = "api_gemini_key"
        private const val KEY_DEEPGRAM = "api_deepgram_key"
        private const val KEY_ELEVENLABS = "api_elevenlabs_key"
        private const val KEY_ELEVENLABS_VOICE = "api_elevenlabs_voice"
        private const val KEY_GEMINI_VOICE = "api_gemini_voice"
        private const val KEY_PREFER_AURA = "pref_deepgram_aura_tts"
        private const val KEY_LIVE_MODEL = "api_gemini_live_model"
        private const val KEY_FALLBACK_LIVE_MODEL = "api_gemini_fallback_live_model"
        private const val KEY_ENGLISH_THINKING = "pref_english_thinking"
        private const val KEY_INTERVIEW_THINKING = "pref_interview_thinking"
        const val DEFAULT_ELEVENLABS_VOICE = "21m00Tcm4TlvDq8ikWAM"
        const val DEFAULT_GEMINI_VOICE = "Aoede"
    }
}
