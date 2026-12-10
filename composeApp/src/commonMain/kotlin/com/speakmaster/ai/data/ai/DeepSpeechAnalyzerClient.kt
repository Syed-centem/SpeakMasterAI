package com.speakmaster.ai.data.ai

import com.speakmaster.ai.data.audio.PcmUtils
import com.speakmaster.ai.domain.model.*
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.datetime.Clock
import kotlinx.serialization.json.*

data class DeepgramSttResult(
    val transcript: String,
    val averageConfidence: Float,
    val pronunciationScore: Int,
    val lowConfidenceWords: List<String>,
    val fillerWords: List<String>
)

class DeepSpeechAnalyzerClient(
    private val httpClient: HttpClient,
    private val geminiLiveClient: GeminiLiveClient
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val fillerDictionary = setOf("um", "uh", "like", "actually", "basically", "literally", "er", "ah")

    suspend fun transcribeWithDeepgramNova3(
        pcm16kBytes: ByteArray,
        deepgramApiKey: String
    ): DeepgramSttResult? {
        if (deepgramApiKey.isBlank() || pcm16kBytes.size < 3200) return null
        val wavBytes = PcmUtils.wrapPcm16AsWav(pcm16kBytes, sampleRate = 16000, channels = 1)

        return runCatching {
            val response = httpClient.post(
                "https://api.deepgram.com/v1/listen?model=nova-3&smart_format=true&filler_words=true&punctuate=true"
            ) {
                header(HttpHeaders.Authorization, "Token ${deepgramApiKey.trim()}")
                contentType(ContentType("audio", "wav"))
                setBody(wavBytes)
            }
            if (!response.status.isSuccess()) return null
            val body = response.bodyAsText()
            val root = json.parseToJsonElement(body).jsonObject
            val alt = root["results"]?.jsonObject
                ?.get("channels")?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("alternatives")?.jsonArray?.firstOrNull()?.jsonObject ?: return null

            val transcript = alt["transcript"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val words = alt["words"]?.jsonArray.orEmpty()

            val confidences = mutableListOf<Float>()
            val lowConfidence = mutableListOf<String>()
            val fillers = mutableListOf<String>()

            words.forEach { wElem ->
                val obj = wElem.jsonObject
                val wordStr = obj["word"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val conf = obj["confidence"]?.jsonPrimitive?.floatOrNull ?: 0.9f
                confidences.add(conf)
                val clean = wordStr.lowercase().trim(',', '.', '?', '!')
                if (clean in fillerDictionary) {
                    fillers.add(clean)
                }
                if (conf < 0.78f && clean.length > 2 && clean !in fillerDictionary) {
                    lowConfidence.add(wordStr)
                }
            }

            val avgConf = if (confidences.isNotEmpty()) confidences.average().toFloat() else (alt["confidence"]?.jsonPrimitive?.floatOrNull ?: 0.85f)
            val pronScore = (avgConf * 100f).toInt().coerceIn(45, 99)

            DeepgramSttResult(
                transcript = transcript,
                averageConfidence = avgConf,
                pronunciationScore = pronScore,
                lowConfidenceWords = lowConfidence.distinct(),
                fillerWords = fillers.distinct()
            )
        }.getOrNull()
    }

    suspend fun transcribePcmWithGeminiFallback(
        pcm16kBytes: ByteArray,
        geminiApiKey: String
    ): String? {
        if (geminiApiKey.isBlank() || pcm16kBytes.size < 3200) return null
        val wavB64 = PcmUtils.toBase64(PcmUtils.wrapPcm16AsWav(pcm16kBytes, sampleRate = 16000))
        val payload = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject {
                            put("text", "Transcribe the user's spoken English verbatim, preserving any grammar mistakes and filler words like um, uh, like, actually, basically. Return ONLY the plain transcript text.")
                        })
                        add(buildJsonObject {
                            put("inlineData", buildJsonObject {
                                put("mimeType", "audio/wav")
                                put("data", wavB64)
                            })
                        })
                    })
                })
            })
        }.toString()

        return callGeminiText(geminiApiKey, payload)?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun analyzeEnglishTurn(
        userTranscript: String,
        deepgramStt: DeepgramSttResult?,
        profile: UserProfile,
        geminiApiKey: String
    ): TeacherTurnEvaluation? {
        if (geminiApiKey.isBlank() || userTranscript.isBlank()) return null

        val localFillers = deepgramStt?.fillerWords ?: detectFillersLocally(userTranscript)
        val lowWords = deepgramStt?.lowConfidenceWords ?: emptyList()

        val prompt = PromptTemplates.buildTeacherJsonAnalysisPrompt(
            userTranscript = userTranscript,
            deepgramLowConfidenceWords = lowWords,
            fillerWords = localFillers,
            profile = profile
        )

        val rawJson = callGeminiJson(geminiApiKey, prompt) ?: return null
        return runCatching {
            val parsed = json.decodeFromString<TeacherTurnEvaluation>(extractJsonObject(rawJson))
            if (deepgramStt != null) {
                parsed.copy(
                    pronunciationScore = deepgramStt.pronunciationScore,
                    fillerWordsDetected = (parsed.fillerWordsDetected + localFillers).distinct()
                )
            } else {
                parsed
            }
        }.getOrNull()
    }

    suspend fun analyzeInterviewTurn(
        userTranscript: String,
        question: InterviewQuestion?,
        profile: UserProfile,
        geminiApiKey: String
    ): InterviewTurnEvaluation? {
        if (geminiApiKey.isBlank() || userTranscript.isBlank()) return null
        val prompt = PromptTemplates.buildInterviewJsonAnalysisPrompt(
            userTranscript = userTranscript,
            question = question,
            profile = profile
        )
        val rawJson = callGeminiJson(geminiApiKey, prompt) ?: return null
        return runCatching {
            json.decodeFromString<InterviewTurnEvaluation>(extractJsonObject(rawJson))
        }.getOrNull()
    }

    suspend fun generateDailyKnowledge(
        category: String,
        dateKey: String,
        geminiApiKey: String
    ): DailyKnowledgeItem? {
        if (geminiApiKey.isBlank()) return null
        val rawJson = callGeminiJson(geminiApiKey, PromptTemplates.buildDailyKnowledgeGeneratorPrompt(category)) ?: return null
        return runCatching {
            val obj = json.parseToJsonElement(extractJsonObject(rawJson)).jsonObject
            val vocab = obj["vocabItems"]?.jsonArray?.mapNotNull {
                runCatching { json.decodeFromJsonElement<VocabItem>(it) }.getOrNull()
            }.orEmpty()
            DailyKnowledgeItem(
                dateKey = dateKey,
                category = category,
                title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "Today's Discovery",
                storyText = obj["storyText"]?.jsonPrimitive?.contentOrNull ?: "",
                vocabItems = vocab,
                discussionPrompt = obj["discussionPrompt"]?.jsonPrimitive?.contentOrNull ?: ""
            )
        }.getOrNull()
    }

    suspend fun synthesizeSpeechPcm24k(
        text: String,
        config: ApiKeysConfig
    ): ByteArray? {
        if (text.isBlank()) return null

        if (config.elevenLabsApiKey.isNotBlank() && !config.preferDeepgramAuraTts) {
            val elevenBytes = synthesizeElevenLabsPcm24k(text, config.elevenLabsApiKey, config.elevenLabsVoiceId)
            if (elevenBytes != null) return elevenBytes
        }

        if (config.deepgramApiKey.isNotBlank()) {
            val auraBytes = synthesizeDeepgramAuraPcm24k(text, config.deepgramApiKey)
            if (auraBytes != null) return auraBytes
        }

        return null
    }

    private suspend fun synthesizeElevenLabsPcm24k(
        text: String,
        apiKey: String,
        voiceId: String
    ): ByteArray? = runCatching {
        val bodyJson = buildJsonObject {
            put("text", text)
            put("model_id", "eleven_turbo_v2_5")
            put("voice_settings", buildJsonObject {
                put("stability", 0.52)
                put("similarity_boost", 0.78)
            })
        }.toString()

        val resp = httpClient.post(
            "https://api.elevenlabs.io/v1/text-to-speech/${voiceId.trim()}?output_format=pcm_24000"
        ) {
            header("xi-api-key", apiKey.trim())
            contentType(ContentType.Application.Json)
            setBody(bodyJson)
        }
        if (resp.status.isSuccess()) resp.readRawBytes() else null
    }.getOrNull()

    private suspend fun synthesizeDeepgramAuraPcm24k(
        text: String,
        apiKey: String
    ): ByteArray? = runCatching {
        val bodyJson = buildJsonObject { put("text", text) }.toString()
        val resp = httpClient.post(
            "https://api.deepgram.com/v1/speak?model=aura-asteria-en&encoding=linear16&sample_rate=24000&container=none"
        ) {
            header(HttpHeaders.Authorization, "Token ${apiKey.trim()}")
            contentType(ContentType.Application.Json)
            setBody(bodyJson)
        }
        if (resp.status.isSuccess()) resp.readRawBytes() else null
    }.getOrNull()

    suspend fun testAllConnections(config: ApiKeysConfig): ConnectionTestResult {
        val geminiRestOk = if (config.geminiApiKey.isNotBlank()) {
            callGeminiText(
                config.geminiApiKey,
                buildJsonObject {
                    put("contents", buildJsonArray {
                        add(buildJsonObject {
                            put("parts", buildJsonArray {
                                add(buildJsonObject { put("text", "Reply with OK") })
                            })
                        })
                    })
                }.toString()
            ) != null
        } else false

        val geminiLiveOk = if (config.geminiApiKey.isNotBlank()) {
            geminiLiveClient.testHandshake(
                apiKey = config.geminiApiKey,
                voiceName = config.geminiVoiceName,
                primaryModelId = config.liveModelId,
                fallbackModelId = config.fallbackLiveModelId
            )
        } else false

        val deepgramOk = if (config.deepgramApiKey.isNotBlank()) {
            runCatching {
                val r = httpClient.get("https://api.deepgram.com/v1/projects") {
                    header(HttpHeaders.Authorization, "Token ${config.deepgramApiKey.trim()}")
                }
                r.status.isSuccess()
            }.getOrDefault(false)
        } else false

        val elevenOk = if (config.elevenLabsApiKey.isNotBlank()) {
            runCatching {
                val r = httpClient.get("https://api.elevenlabs.io/v1/user") {
                    header("xi-api-key", config.elevenLabsApiKey.trim())
                }
                r.status.isSuccess()
            }.getOrDefault(false)
        } else false

        val summary = buildString {
            append(if (geminiRestOk) "Gemini REST: Connected. " else "Gemini REST: Check key. ")
            append(if (geminiLiveOk) "Gemini Live WS (${config.liveModelId.substringAfterLast("/")} / fallback): Connected. " else "Gemini Live WS: Unavailable/Fallback active. ")
            if (config.deepgramApiKey.isNotBlank()) {
                append(if (deepgramOk) "Deepgram Nova-3: Connected. " else "Deepgram: Invalid key. ")
            }
            if (config.elevenLabsApiKey.isNotBlank()) {
                append(if (elevenOk) "ElevenLabs TTS: Connected." else "ElevenLabs: Invalid key.")
            }
        }

        return ConnectionTestResult(
            geminiLiveOk = geminiLiveOk,
            geminiRestOk = geminiRestOk,
            deepgramOk = deepgramOk,
            elevenLabsOk = elevenOk,
            message = summary.trim(),
            testedAtMs = Clock.System.now().toEpochMilliseconds()
        )
    }

    private suspend fun callGeminiJson(apiKey: String, prompt: String): String? {
        val payload = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", prompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("responseMimeType", "application/json")
                put("temperature", 0.35)
            })
        }.toString()
        return callGeminiText(apiKey, payload)
    }

    private suspend fun callGeminiText(apiKey: String, payloadJson: String): String? = runCatching {
        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}"
        val resp = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            setBody(payloadJson)
        }
        if (!resp.status.isSuccess()) return null
        val root = json.parseToJsonElement(resp.bodyAsText()).jsonObject
        root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("text")?.jsonPrimitive?.contentOrNull
    }.getOrNull()

    private fun detectFillersLocally(text: String): List<String> {
        val tokens = text.lowercase().split(Regex("[^a-z]+"))
        return tokens.filter { it in fillerDictionary }.distinct()
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) return trimmed
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
