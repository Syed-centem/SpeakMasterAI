package com.speakmaster.ai.data.ai

import com.speakmaster.ai.data.audio.AudioEngine
import com.speakmaster.ai.data.audio.PcmUtils
import com.speakmaster.ai.data.audio.VoiceActivityDetector
import com.speakmaster.ai.data.security.ApiKeyStore
import com.speakmaster.ai.domain.model.*
import com.speakmaster.ai.domain.repository.SpeakMasterRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.datetime.Clock
import kotlin.math.roundToInt

class VoiceOrchestrator(
    private val audioEngine: AudioEngine,
    private val geminiLiveClient: GeminiLiveClient,
    private val deepAnalyzer: DeepSpeechAnalyzerClient,
    private val apiKeyStore: ApiKeyStore,
    private val repository: SpeakMasterRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val vad = VoiceActivityDetector(naturalPauseThresholdMs = 1_500L)

    data class State(
        val isCallActive: Boolean = false,
        val isConnecting: Boolean = false,
        val isMuted: Boolean = false,
        val isAiSpeaking: Boolean = false,
        val isUserSpeaking: Boolean = false,
        val isAnalyzing: Boolean = false,
        val audioLevel: Float = 0f,
        val playbackSpeed: Float = 1.0f,
        val persona: PersonaMode = PersonaMode.ENGLISH_PROFESSOR,
        val subMode: SessionSubMode = SessionSubMode.FREE_CONVERSATION,
        val thinkingLevel: ThinkingLevel = ThinkingLevel.LOW,
        val pipelineLabel: String = "Standby",
        val statusBanner: String? = null,
        val messages: List<ConversationMessage> = emptyList(),
        val latestTeacherEval: TeacherTurnEvaluation? = null,
        val latestInterviewEval: InterviewTurnEvaluation? = null,
        val activeInterviewQuestion: InterviewQuestion? = null,
        val activeRoleplay: RoleplayScenario? = null,
        val activeKnowledge: DailyKnowledgeItem? = null,
        val sessionElapsedSec: Int = 0,
        val sessionFillerCount: Int = 0,
        val liveInputTranscript: String = "",
        val liveOutputTranscript: String = ""
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var liveCollectorJob: Job? = null
    private var timerJob: Job? = null
    private var vadAudioJob: Job? = null
    private val aiTurnAudioChunks = ArrayList<ByteArray>(64)
    private var messageCounter = 0L

    fun setPlaybackSpeed(speed: Float) {
        _state.update { it.copy(playbackSpeed = speed.coerceIn(0.75f, 1.25f)) }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        _state.update { it.copy(isMuted = nextMuted) }
        if (nextMuted) vad.reset()
    }

    suspend fun startSession(
        persona: PersonaMode,
        subMode: SessionSubMode = SessionSubMode.FREE_CONVERSATION,
        interviewQuestion: InterviewQuestion? = null,
        roleplay: RoleplayScenario? = null,
        knowledge: DailyKnowledgeItem? = null,
        initialGreetingCue: String? = null
    ) {
        endSession(saveAnalytics = false)

        val config = apiKeyStore.current()
        if (config.geminiApiKey.isBlank()) {
            _state.update {
                it.copy(
                    statusBanner = "Add your Gemini API key in API Setup to start real-time voice coaching.",
                    persona = persona,
                    subMode = subMode
                )
            }
            return
        }

        val profile = repository.getUserProfile()
        val samplePhrases = if (subMode == SessionSubMode.PHRASE_DRILL) {
            repository.observeAllPhrases().first().filter { !it.mastered }.take(3)
        } else emptyList()

        val thinking = if (persona == PersonaMode.ENGLISH_PROFESSOR) {
            config.englishThinkingLevel
        } else {
            config.interviewThinkingLevel
        }

        _state.value = State(
            isCallActive = true,
            isConnecting = true,
            persona = persona,
            subMode = subMode,
            thinkingLevel = thinking,
            activeInterviewQuestion = interviewQuestion,
            activeRoleplay = roleplay,
            activeKnowledge = knowledge,
            pipelineLabel = "Connecting ${config.liveModelId.substringAfterLast("/")}...",
            messages = emptyList()
        )

        val systemInstruction = PromptTemplates.buildLiveSystemInstruction(
            persona = persona,
            subMode = subMode,
            profile = profile,
            roleplay = roleplay,
            knowledge = knowledge,
            interviewQuestion = interviewQuestion,
            targetPhrases = samplePhrases
        )

        startTimer()
        observeVadLevel()
        observeGeminiLiveEvents()

        geminiLiveClient.connect(
            apiKey = config.geminiApiKey,
            systemInstruction = systemInstruction,
            voiceName = config.geminiVoiceName,
            primaryModelId = config.liveModelId,
            fallbackModelId = config.fallbackLiveModelId,
            thinkingLevel = thinking,
            scope = scope
        )

        // Start microphone capture if permitted
        if (audioEngine.hasMicrophonePermission()) {
            audioEngine.startCapture { pcm16kChunk ->
                handleMicChunk(pcm16kChunk)
            }
        } else {
            _state.update { it.copy(statusBanner = "Microphone permission needed for voice capture. You can still type or grant permission.") }
        }

        // Trigger immediate warm greeting once connected
        scope.launch {
            delay(1_200L)
            if (_state.value.isCallActive && geminiLiveClient.isConnected.value) {
                val cue = initialGreetingCue ?: buildGreetingCue(persona, subMode, profile, interviewQuestion, roleplay, knowledge)
                geminiLiveClient.sendUserTextTurn(cue)
            } else if (_state.value.isCallActive) {
                // Fallback to Pipeline B if Live WebSocket is unavailable
                _state.update {
                    it.copy(
                        isConnecting = false,
                        pipelineLabel = "Deepgram Nova-3 + Gemini 2.5 Flash Pipeline"
                    )
                }
                val fallbackGreeting = buildGreetingCue(persona, subMode, profile, interviewQuestion, roleplay, knowledge, fallbackTextOnly = true)
                emitAiFallbackMessage(fallbackGreeting)
            }
        }
    }

    private fun observeVadLevel() {
        vadAudioJob?.cancel()
        vadAudioJob = scope.launch {
            combine(vad.audioLevel, vad.isUserSpeaking, audioEngine.isPlaying) { lvl, userSpk, aiSpk ->
                Triple(lvl, userSpk, aiSpk)
            }.collect { (lvl, userSpk, aiSpk) ->
                _state.update {
                    it.copy(
                        audioLevel = if (aiSpk && lvl < 0.15f) 0.42f else lvl,
                        isUserSpeaking = userSpk,
                        isAiSpeaking = aiSpk
                    )
                }
            }
        }
    }

    private fun observeGeminiLiveEvents() {
        liveCollectorJob?.cancel()
        liveCollectorJob = scope.launch {
            geminiLiveClient.events.collect { event ->
                when (event) {
                    is GeminiLiveClient.LiveEvent.Connected -> {
                        _state.update {
                            it.copy(
                                isConnecting = false,
                                thinkingLevel = event.thinkingLevel,
                                pipelineLabel = "${event.modelId.substringAfterLast("/")} (${event.thinkingLevel.apiValue}) + Deep Analyzer",
                                statusBanner = null
                            )
                        }
                    }

                    is GeminiLiveClient.LiveEvent.AudioOutput24k -> {
                        aiTurnAudioChunks.add(event.pcmBytes)
                        audioEngine.enqueuePlaybackPcm24k(event.pcmBytes, _state.value.playbackSpeed)
                    }

                    is GeminiLiveClient.LiveEvent.InputTranscript -> {
                        _state.update { st ->
                            val combined = (st.liveInputTranscript + " " + event.text).trim()
                            st.copy(liveInputTranscript = combined)
                        }
                    }

                    is GeminiLiveClient.LiveEvent.OutputTranscript -> {
                        _state.update { st ->
                            val combined = (st.liveOutputTranscript + event.text).trim()
                            st.copy(liveOutputTranscript = combined)
                        }
                    }

                    is GeminiLiveClient.LiveEvent.Interrupted -> {
                        audioEngine.clearPlaybackBuffer()
                        aiTurnAudioChunks.clear()
                        _state.update { it.copy(liveOutputTranscript = "") }
                    }

                    is GeminiLiveClient.LiveEvent.TurnCompleted -> {
                        val txt = _state.value.liveOutputTranscript.trim()
                        val replayAudio = combineChunks(aiTurnAudioChunks)
                        aiTurnAudioChunks.clear()
                        if (txt.isNotBlank() || replayAudio.isNotEmpty()) {
                            appendMessage(
                                speaker = if (_state.value.persona == PersonaMode.ENGLISH_PROFESSOR) Speaker.AI_TEACHER else Speaker.AI_INTERVIEWER,
                                text = txt.ifBlank { "(Spoken voice response)" },
                                replayPcm = replayAudio.takeIf { it.isNotEmpty() }
                            )
                        }
                        _state.update { it.copy(liveOutputTranscript = "") }
                    }

                    is GeminiLiveClient.LiveEvent.Error -> {
                        _state.update {
                            it.copy(
                                isConnecting = false,
                                pipelineLabel = "Deep Analyzer Pipeline (REST Fallback)",
                                statusBanner = "Live WS note: ${event.message}. Using Deepgram + Gemini Flash pipeline."
                            )
                        }
                    }

                    is GeminiLiveClient.LiveEvent.Disconnected -> {
                        _state.update { it.copy(isConnecting = false) }
                    }
                }
            }
        }
    }

    private fun handleMicChunk(pcm16kChunk: ByteArray) {
        if (!_state.value.isCallActive || _state.value.isMuted) return

        // Stream directly to Gemini Live WebSocket when connected
        if (geminiLiveClient.isConnected.value) {
            scope.launch { geminiLiveClient.sendPcm16kChunk(pcm16kChunk) }
        }

        when (val vadEvent = vad.processChunk(pcm16kChunk)) {
            is VoiceActivityDetector.VadEvent.SpeechStarted -> {
                // Barge-in interruption if AI is currently speaking
                if (audioEngine.isPlaying.value) {
                    audioEngine.clearPlaybackBuffer()
                }
            }

            is VoiceActivityDetector.VadEvent.SpeechSegmentCompleted -> {
                // 1.5s natural pause reached -> run Deep Speech & Pronunciation Analyzer in parallel
                scope.launch {
                    processCompletedUserSpeech(vadEvent.pcm16kBytes)
                }
            }

            is VoiceActivityDetector.VadEvent.None -> Unit
        }
    }

    private suspend fun processCompletedUserSpeech(pcm16kBytes: ByteArray) {
        val config = apiKeyStore.current()
        if (config.geminiApiKey.isBlank()) return
        _state.update { it.copy(isAnalyzing = true) }

        val dgResult = deepAnalyzer.transcribeWithDeepgramNova3(pcm16kBytes, config.deepgramApiKey)
        val liveDraft = _state.value.liveInputTranscript.trim()
        val transcript = dgResult?.transcript?.takeIf { it.isNotBlank() }
            ?: liveDraft.takeIf { it.isNotBlank() }
            ?: deepAnalyzer.transcribePcmWithGeminiFallback(pcm16kBytes, config.geminiApiKey)
            ?: ""

        _state.update { it.copy(liveInputTranscript = "") }

        if (transcript.isBlank()) {
            _state.update { it.copy(isAnalyzing = false) }
            return
        }

        val profile = repository.getUserProfile()
        val st = _state.value

        if (st.persona == PersonaMode.ENGLISH_PROFESSOR) {
            val eval = deepAnalyzer.analyzeEnglishTurn(transcript, dgResult, profile, config.geminiApiKey)
            appendMessage(
                speaker = Speaker.USER,
                text = transcript,
                teacherEval = eval,
                pronunciationScore = eval?.pronunciationScore ?: dgResult?.pronunciationScore
            )
            if (eval != null) {
                _state.update {
                    it.copy(
                        latestTeacherEval = eval,
                        sessionFillerCount = it.sessionFillerCount + eval.fillerWordsDetected.size
                    )
                }
                if (eval.userMistake.isNotBlank() && eval.correctedSentence.isNotBlank()) {
                    repository.logMistake(
                        MistakeEntry(
                            userUtterance = eval.userMistake,
                            correctedSentence = eval.correctedSentence,
                            grammarRule = eval.grammarRule,
                            category = eval.diffHighlights.firstOrNull()?.note ?: "Spoken Grammar",
                            severity = eval.diffHighlights.firstOrNull()?.severity ?: DiffSeverity.GRAMMAR_FIX,
                            fillerWords = eval.fillerWordsDetected.joinToString(", "),
                            createdAt = Clock.System.now().toEpochMilliseconds()
                        )
                    )
                }
                // Update rolling profile scores
                repository.updateUserProfile(
                    profile.copy(
                        fluencyScore = (profile.fluencyScore * 0.7f + eval.fluencyScore * 0.3f),
                        pronunciationScore = (profile.pronunciationScore * 0.7f + eval.pronunciationScore * 0.3f),
                        grammarAccuracy = (profile.grammarAccuracy * 0.7f + eval.grammarScore * 0.3f)
                    )
                )
                // If Gemini Live is NOT connected, speak the gentle human correction flow via Pipeline B TTS
                if (!geminiLiveClient.isConnected.value) {
                    val spokenReply = buildGentleHumanSpokenReply(eval)
                    emitAiFallbackMessage(spokenReply)
                }
            }
        } else {
            val eval = deepAnalyzer.analyzeInterviewTurn(
                userTranscript = transcript,
                question = st.activeInterviewQuestion,
                profile = profile,
                geminiApiKey = config.geminiApiKey
            )
            appendMessage(
                speaker = Speaker.USER,
                text = transcript,
                interviewEval = eval,
                pronunciationScore = dgResult?.pronunciationScore
            )
            if (eval != null) {
                _state.update { it.copy(latestInterviewEval = eval) }
                st.activeInterviewQuestion?.let { q ->
                    repository.recordInterviewScore(q.id, eval.technicalScore)
                }
                if (!geminiLiveClient.isConnected.value) {
                    val spoken = buildInterviewSpokenReply(eval)
                    emitAiFallbackMessage(spoken)
                }
            }
        }

        _state.update { it.copy(isAnalyzing = false) }
    }

    fun sendTextMessageOrPrompt(text: String) {
        if (text.isBlank()) return
        scope.launch {
            appendMessage(speaker = Speaker.USER, text = text)
            if (geminiLiveClient.isConnected.value) {
                geminiLiveClient.sendUserTextTurn(text)
            } else {
                val config = apiKeyStore.current()
                val profile = repository.getUserProfile()
                if (_state.value.persona == PersonaMode.ENGLISH_PROFESSOR) {
                    val eval = deepAnalyzer.analyzeEnglishTurn(text, null, profile, config.geminiApiKey)
                    if (eval != null) {
                        _state.update { it.copy(latestTeacherEval = eval) }
                        emitAiFallbackMessage(buildGentleHumanSpokenReply(eval))
                    }
                } else {
                    val eval = deepAnalyzer.analyzeInterviewTurn(text, _state.value.activeInterviewQuestion, profile, config.geminiApiKey)
                    if (eval != null) {
                        _state.update { it.copy(latestInterviewEval = eval) }
                        emitAiFallbackMessage(buildInterviewSpokenReply(eval))
                    }
                }
            }
        }
    }

    fun triggerQuickAction(chipLabel: String) {
        scope.launch {
            when (chipLabel) {
                "Correct My Last Sentence" -> {
                    val lastUser = _state.value.messages.lastOrNull { it.speaker == Speaker.USER }?.text
                    val cue = if (lastUser != null) {
                        "Please carefully correct my last sentence: \"$lastUser\" and teach me the natural phrasing and grammar rule."
                    } else {
                        "Please review my speaking so far and give me one practical phrasing upgrade."
                    }
                    sendLiveCue(cue)
                }
                "Pronounce That Word" -> {
                    val focusWord = _state.value.latestTeacherEval?.phoneticBreakdowns?.firstOrNull()?.word
                        ?: _state.value.messages.lastOrNull()?.text?.split(" ")?.lastOrNull { it.length > 5 }
                        ?: "Architecture"
                    sendLiveCue("Please pronounce \"$focusWord\" slowly syllable-by-syllable and explain where the stress goes.")
                }
                "Give Model Answer" -> {
                    val model = _state.value.latestInterviewEval?.modelTenOutOfTenAnswer
                        ?: _state.value.activeInterviewQuestion?.modelAnswer
                    if (!model.isNullOrBlank()) {
                        speakTextAtSpeed(model, _state.value.playbackSpeed)
                        appendMessage(Speaker.AI_INTERVIEWER, "Model 10/10 Answer: $model")
                    } else {
                        sendLiveCue("Please speak aloud the crisp 10/10 model interview answer for this question.")
                    }
                }
                "Ask Next Java Question" -> {
                    val allQuestions = repository.observeInterviewQuestions().first()
                    val currentId = _state.value.activeInterviewQuestion?.id
                    val nextQ = allQuestions.firstOrNull { it.id != currentId } ?: allQuestions.firstOrNull()
                    if (nextQ != null) {
                        _state.update { it.copy(activeInterviewQuestion = nextQ, latestInterviewEval = null) }
                        val prompt = "Let's move to the next question (${nextQ.track.title} — ${nextQ.topic}): ${nextQ.question}"
                        if (geminiLiveClient.isConnected.value) {
                            geminiLiveClient.sendUserTextTurn("Ask the candidate this next interview question naturally: ${nextQ.question}")
                        } else {
                            emitAiFallbackMessage(prompt)
                        }
                    }
                }
            }
        }
    }

    fun speakTextAtSpeed(text: String, speed: Float) {
        scope.launch {
            val config = apiKeyStore.current()
            val pcm = deepAnalyzer.synthesizeSpeechPcm24k(text, config)
            if (pcm != null) {
                audioEngine.clearPlaybackBuffer()
                audioEngine.enqueuePlaybackPcm24k(pcm, speed)
            } else if (geminiLiveClient.isConnected.value) {
                val paceHint = if (speed < 0.9f) "slowly and clearly at 0.75x speed" else "at natural speed"
                geminiLiveClient.sendUserTextTurn("Please read this exact phrase aloud $paceHint: \"$text\"")
            }
        }
    }

    suspend fun evaluatePronunciationCheck(
        targetWord: String,
        recordedPcm16k: ByteArray
    ): Pair<Int, String> {
        val config = apiKeyStore.current()
        val dg = deepAnalyzer.transcribeWithDeepgramNova3(recordedPcm16k, config.deepgramApiKey)
        return if (dg != null) {
            val heard = dg.transcript.ifBlank { "(unclear)" }
            val matches = heard.lowercase().contains(targetWord.lowercase().take(4))
            val score = if (matches) dg.pronunciationScore else (dg.pronunciationScore - 25).coerceAtLeast(35)
            score to "Heard: \"$heard\" • Clarity $score%"
        } else {
            val geminiText = deepAnalyzer.transcribePcmWithGeminiFallback(recordedPcm16k, config.geminiApiKey)
            if (!geminiText.isNullOrBlank()) {
                val matches = geminiText.lowercase().contains(targetWord.lowercase().take(4))
                val score = if (matches) 88 else 64
                score to "Heard: \"$geminiText\" • Estimated Clarity $score%"
            } else {
                0 to "Add Gemini or Deepgram API key in API Setup to score live speech."
            }
        }
    }

    fun endSession(saveAnalytics: Boolean = true) {
        val snapshot = _state.value
        timerJob?.cancel()
        liveCollectorJob?.cancel()
        vadAudioJob?.cancel()
        vad.reset()
        audioEngine.stopCapture()
        audioEngine.clearPlaybackBuffer()
        geminiLiveClient.disconnect()

        if (saveAnalytics && snapshot.isCallActive && snapshot.sessionElapsedSec >= 5) {
            scope.launch {
                val profile = repository.getUserProfile()
                val fluency = snapshot.latestTeacherEval?.fluencyScore?.toFloat() ?: profile.fluencyScore
                val pron = snapshot.latestTeacherEval?.pronunciationScore?.toFloat() ?: profile.pronunciationScore
                val grammar = snapshot.latestTeacherEval?.grammarScore?.toFloat() ?: profile.grammarAccuracy
                repository.saveSession(
                    SessionRecord(
                        personaMode = snapshot.persona,
                        topic = snapshot.activeInterviewQuestion?.topic
                            ?: snapshot.activeRoleplay?.title
                            ?: snapshot.activeKnowledge?.title
                            ?: snapshot.subMode.label,
                        durationSeconds = snapshot.sessionElapsedSec,
                        fluencyScore = fluency,
                        pronunciationScore = pron,
                        grammarScore = grammar,
                        fillerCount = snapshot.sessionFillerCount,
                        summary = "${snapshot.messages.size} turns • ${snapshot.persona.displayName}",
                        createdAt = Clock.System.now().toEpochMilliseconds()
                    )
                )
                repository.updateUserProfile(
                    profile.copy(
                        totalSessions = profile.totalSessions + 1,
                        fluencyScore = fluency,
                        pronunciationScore = pron,
                        grammarAccuracy = grammar
                    )
                )
            }
        }

        _state.update {
            it.copy(
                isCallActive = false,
                isConnecting = false,
                isAiSpeaking = false,
                isUserSpeaking = false,
                isAnalyzing = false,
                audioLevel = 0f,
                pipelineLabel = "Standby"
            )
        }
    }

    private suspend fun sendLiveCue(cue: String) {
        if (geminiLiveClient.isConnected.value) {
            geminiLiveClient.sendUserTextTurn(cue)
        } else {
            appendMessage(Speaker.SYSTEM, cue)
        }
    }

    private suspend fun emitAiFallbackMessage(text: String) {
        val config = apiKeyStore.current()
        val pcm = deepAnalyzer.synthesizeSpeechPcm24k(text, config)
        appendMessage(
            speaker = if (_state.value.persona == PersonaMode.ENGLISH_PROFESSOR) Speaker.AI_TEACHER else Speaker.AI_INTERVIEWER,
            text = text,
            replayPcm = pcm
        )
        if (pcm != null) {
            audioEngine.enqueuePlaybackPcm24k(pcm, _state.value.playbackSpeed)
        }
    }

    private fun buildGentleHumanSpokenReply(eval: TeacherTurnEvaluation): String = buildString {
        append(eval.naturalResponse)
        if (eval.userMistake.isNotBlank() && eval.correctedSentence.isNotBlank()) {
            append(" By the way, instead of saying \"${eval.userMistake}\", a more natural way to say that is \"${eval.correctedSentence}\". ")
            if (eval.grammarRule.isNotBlank()) append("${eval.grammarRule} ")
            append("Try repeating that sentence after me!")
        }
    }.trim()

    private fun buildInterviewSpokenReply(eval: InterviewTurnEvaluation): String = buildString {
        if (eval.whatYouNailed.isNotEmpty()) {
            append("What you nailed: ${eval.whatYouNailed.joinToString("; ")}. ")
        }
        if (eval.whatWasMissingOrIncorrect.isNotEmpty()) {
            append("What to tighten up: ${eval.whatWasMissingOrIncorrect.joinToString("; ")}. ")
        }
        if (eval.englishCommunicationPolish.isNotBlank()) {
            append("Communication polish: ${eval.englishCommunicationPolish}. ")
        }
        if (eval.modelTenOutOfTenAnswer.isNotBlank()) {
            append("Here is a crisp 10 out of 10 interview answer: ${eval.modelTenOutOfTenAnswer}")
        }
    }.trim()

    private fun buildGreetingCue(
        persona: PersonaMode,
        subMode: SessionSubMode,
        profile: UserProfile,
        q: InterviewQuestion?,
        roleplay: RoleplayScenario?,
        knowledge: DailyKnowledgeItem?,
        fallbackTextOnly: Boolean = false
    ): String {
        val name = profile.userName
        return if (fallbackTextOnly) {
            when (persona) {
                PersonaMode.ENGLISH_PROFESSOR -> when (subMode) {
                    SessionSubMode.DAILY_KNOWLEDGE -> "Hi $name! Let's explore today's topic: ${knowledge?.title ?: "The Spotlight Effect"}. ${knowledge?.storyText ?: ""} ${knowledge?.discussionPrompt ?: "What do you think?"}"
                    SessionSubMode.ROLEPLAY -> roleplay?.starterLine ?: "Hi $name! Ready for our real-world roleplay? Let's begin!"
                    else -> "Hi $name! Welcome back to SpeakMaster Studio. How is your day shaping up so far? Speak naturally—I'm listening carefully."
                }
                PersonaMode.TECH_INTERVIEWER ->
                    "Hi $name, I'm Alex Mercer. Take your time and walk me through this question: ${q?.question ?: "Tell me about yourself and a challenging Java or Spring Boot system you engineered."}"
            }
        } else {
            when (persona) {
                PersonaMode.ENGLISH_PROFESSOR -> "Greet $name warmly by name right now and start the ${subMode.label} session."
                PersonaMode.TECH_INTERVIEWER -> "Greet $name warmly as their Senior Technical Interviewer and ask: ${q?.question ?: "Tell me about yourself and your Java Full Stack architecture experience."}"
            }
        }
    }

    private fun appendMessage(
        speaker: Speaker,
        text: String,
        teacherEval: TeacherTurnEvaluation? = null,
        interviewEval: InterviewTurnEvaluation? = null,
        pronunciationScore: Int? = null,
        replayPcm: ByteArray? = null
    ) {
        val msg = ConversationMessage(
            id = "msg_${++messageCounter}",
            speaker = speaker,
            text = text,
            timestampMs = Clock.System.now().toEpochMilliseconds(),
            teacherEval = teacherEval,
            interviewEval = interviewEval,
            pronunciationScore = pronunciationScore,
            replayPcm24k = replayPcm
        )
        _state.update { it.copy(messages = it.messages + msg) }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                _state.update { it.copy(sessionElapsedSec = it.sessionElapsedSec + 1) }
            }
        }
    }

    private fun combineChunks(chunks: List<ByteArray>): ByteArray {
        val total = chunks.sumOf { it.size }
        if (total == 0) return ByteArray(0)
        val out = ByteArray(total)
        var offset = 0
        chunks.forEach { c ->
            c.copyInto(out, offset)
            offset += c.size
        }
        return out
    }
}
