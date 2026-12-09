package com.speakmaster.ai.data.ai

import com.speakmaster.ai.data.audio.PcmUtils
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*

class GeminiLiveClient(
    private val httpClient: HttpClient
) {
    private val json = Json { ignoreUnknownKeys = true }

    sealed class LiveEvent {
        data object Connected : LiveEvent()
        data class AudioOutput24k(val pcmBytes: ByteArray) : LiveEvent()
        data class InputTranscript(val text: String) : LiveEvent()
        data class OutputTranscript(val text: String) : LiveEvent()
        data object Interrupted : LiveEvent()
        data object TurnCompleted : LiveEvent()
        data class Error(val message: String) : LiveEvent()
        data object Disconnected : LiveEvent()
    }

    private val _events = MutableSharedFlow<LiveEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<LiveEvent> = _events.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var sessionJob: Job? = null
    private var activeSession: DefaultClientWebSocketSession? = null

    suspend fun connect(
        apiKey: String,
        systemInstruction: String,
        voiceName: String = "Aoede",
        modelId: String = "models/gemini-2.5-flash",
        scope: CoroutineScope
    ) {
        disconnect()
        if (apiKey.isBlank()) {
            _events.emit(LiveEvent.Error("Gemini API key is missing."))
            return
        }

        val wsUrl =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=${apiKey.trim()}"

        sessionJob = scope.launch(Dispatchers.IO) {
            try {
                httpClient.webSocket(urlString = wsUrl) {
                    activeSession = this
                    val setupJson = buildJsonObject {
                        put("setup", buildJsonObject {
                            put("model", modelId)
                            put("generationConfig", buildJsonObject {
                                put("responseModalities", buildJsonArray { add("AUDIO") })
                                put("speechConfig", buildJsonObject {
                                    put("voiceConfig", buildJsonObject {
                                        put("prebuiltVoiceConfig", buildJsonObject {
                                            put("voiceName", voiceName)
                                        })
                                    })
                                })
                            })
                            put("inputAudioTranscription", buildJsonObject {})
                            put("outputAudioTranscription", buildJsonObject {})
                            put("systemInstruction", buildJsonObject {
                                put("parts", buildJsonArray {
                                    add(buildJsonObject { put("text", systemInstruction) })
                                })
                            })
                        })
                    }.toString()

                    send(Frame.Text(setupJson))

                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            handleServerMessage(frame.readText())
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(LiveEvent.Error(e.message ?: "Gemini Live WebSocket connection failed"))
            } finally {
                activeSession = null
                _isConnected.value = false
                _events.emit(LiveEvent.Disconnected)
            }
        }
    }

    private suspend fun handleServerMessage(raw: String) {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return

        if (root.containsKey("setupComplete")) {
            _isConnected.value = true
            _events.emit(LiveEvent.Connected)
            return
        }

        val serverContent = root["serverContent"]?.jsonObject ?: return

        if (serverContent["interrupted"]?.jsonPrimitive?.booleanOrNull == true) {
            _events.emit(LiveEvent.Interrupted)
        }

        serverContent["inputTranscription"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull?.let {
            if (it.isNotBlank()) _events.emit(LiveEvent.InputTranscript(it))
        }

        serverContent["outputTranscription"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull?.let {
            if (it.isNotBlank()) _events.emit(LiveEvent.OutputTranscript(it))
        }

        val parts = serverContent["modelTurn"]?.jsonObject?.get("parts")?.jsonArray
        parts?.forEach { partElem ->
            val part = partElem.jsonObject
            part["text"]?.jsonPrimitive?.contentOrNull?.let { txt ->
                if (txt.isNotBlank()) _events.emit(LiveEvent.OutputTranscript(txt))
            }
            val inlineData = part["inlineData"]?.jsonObject
            val mimeType = inlineData?.get("mimeType")?.jsonPrimitive?.contentOrNull.orEmpty()
            val b64 = inlineData?.get("data")?.jsonPrimitive?.contentOrNull
            if (b64 != null && mimeType.startsWith("audio/pcm")) {
                runCatching { PcmUtils.fromBase64(b64) }.getOrNull()?.let { pcm ->
                    _events.emit(LiveEvent.AudioOutput24k(pcm))
                }
            }
        }

        if (serverContent["turnComplete"]?.jsonPrimitive?.booleanOrNull == true) {
            _events.emit(LiveEvent.TurnCompleted)
        }
    }

    suspend fun sendPcm16kChunk(pcm16k: ByteArray) {
        val session = activeSession ?: return
        if (!_isConnected.value) return
        val payload = buildJsonObject {
            put("realtimeInput", buildJsonObject {
                put("mediaChunks", buildJsonArray {
                    add(buildJsonObject {
                        put("mimeType", "audio/pcm;rate=16000")
                        put("data", PcmUtils.toBase64(pcm16k))
                    })
                })
            })
        }.toString()
        runCatching { session.send(Frame.Text(payload)) }
    }

    suspend fun sendUserTextTurn(text: String) {
        val session = activeSession ?: return
        if (!_isConnected.value) return
        val payload = buildJsonObject {
            put("clientContent", buildJsonObject {
                put("turns", buildJsonArray {
                    add(buildJsonObject {
                        put("role", "user")
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", text) })
                        })
                    })
                })
                put("turnComplete", true)
            })
        }.toString()
        runCatching { session.send(Frame.Text(payload)) }
    }

    suspend fun testHandshake(apiKey: String, voiceName: String = "Aoede"): Boolean {
        if (apiKey.isBlank()) return false
        val wsUrl =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=${apiKey.trim()}"
        return runCatching {
            withTimeout(8_000L) {
                var ok = false
                httpClient.webSocket(urlString = wsUrl) {
                    val setup = buildJsonObject {
                        put("setup", buildJsonObject {
                            put("model", "models/gemini-2.5-flash")
                            put("generationConfig", buildJsonObject {
                                put("responseModalities", buildJsonArray { add("AUDIO") })
                                put("speechConfig", buildJsonObject {
                                    put("voiceConfig", buildJsonObject {
                                        put("prebuiltVoiceConfig", buildJsonObject {
                                            put("voiceName", voiceName)
                                        })
                                    })
                                })
                            })
                        })
                    }.toString()
                    send(Frame.Text(setup))
                    for (frame in incoming) {
                        if (frame is Frame.Text && frame.readText().contains("setupComplete")) {
                            ok = true
                            break
                        }
                    }
                    close()
                }
                ok
            }
        }.getOrDefault(false)
    }

    fun disconnect() {
        val oldSession = activeSession
        activeSession = null
        _isConnected.value = false
        sessionJob?.cancel()
        sessionJob = null
        if (oldSession != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { oldSession.close() }
            }
        }
    }
}
