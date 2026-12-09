package com.speakmaster.ai.presentation.state

import com.speakmaster.ai.data.ai.DeepSpeechAnalyzerClient
import com.speakmaster.ai.data.ai.VoiceOrchestrator
import com.speakmaster.ai.data.audio.AudioEngine
import com.speakmaster.ai.data.db.SeedData
import com.speakmaster.ai.data.scheduler.CallScheduler
import com.speakmaster.ai.data.scheduler.NextCallCalculator
import com.speakmaster.ai.data.security.ApiKeyStore
import com.speakmaster.ai.domain.model.*
import com.speakmaster.ai.domain.repository.SpeakMasterRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class AppTab(val label: String) {
    LIVE_STUDIO("Studio"),
    CALL_SCREEN("Live Call"),
    ENGLISH_ACADEMY("Academy"),
    TECH_INTERVIEW("Interview"),
    PROGRESS_SCHEDULE("Progress")
}

class AppNavigationState {
    private val _selectedTab = MutableStateFlow(AppTab.LIVE_STUDIO)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _showApiSetup = MutableStateFlow(false)
    val showApiSetup: StateFlow<Boolean> = _showApiSetup.asStateFlow()

    fun navigateTo(tab: AppTab) {
        _showApiSetup.value = false
        _selectedTab.value = tab
    }

    fun openApiSetup() {
        _showApiSetup.value = true
    }

    fun closeApiSetup() {
        _showApiSetup.value = false
    }
}

class StudioViewModel(
    private val repository: SpeakMasterRepository,
    private val deepAnalyzer: DeepSpeechAnalyzerClient,
    private val apiKeyStore: ApiKeyStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    data class UiState(
        val profile: UserProfile = UserProfile(),
        val nextSchedule: CallSchedule? = null,
        val countdownText: String = "No active routine",
        val nextTimeLabel: String = "",
        val todayPhrase: PhraseEntry? = null,
        val todayKnowledge: DailyKnowledgeItem? = null,
        val isGeneratingKnowledge: Boolean = false
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            repository.ensureSeeded()
            launch {
                repository.observeUserProfile().collect { p ->
                    _uiState.update { it.copy(profile = p) }
                }
            }
            launch {
                repository.observeAllPhrases().collect { list ->
                    val chosen = list.firstOrNull { !it.mastered } ?: list.firstOrNull()
                    _uiState.update { it.copy(todayPhrase = chosen) }
                }
            }
            launch {
                repository.observeDailyKnowledge().collect { items ->
                    _uiState.update { it.copy(todayKnowledge = items.firstOrNull()) }
                }
            }
            launch {
                repository.observeSchedules().collect { schedules ->
                    refreshNextCall(schedules)
                }
            }
            launch {
                while (isActive) {
                    delay(1_000L)
                    val schedules = repository.getEnabledSchedules()
                    refreshNextCall(schedules)
                }
            }
        }
    }

    private fun refreshNextCall(schedules: List<CallSchedule>) {
        val next = NextCallCalculator.findNextUpcoming(schedules)
        if (next != null) {
            val (sched, targetMs) = next
            _uiState.update {
                it.copy(
                    nextSchedule = sched,
                    countdownText = "in ${NextCallCalculator.formatCountdown(targetMs)}",
                    nextTimeLabel = NextCallCalculator.formatTime12h(sched.hour, sched.minute)
                )
            }
        } else {
            _uiState.update {
                it.copy(nextSchedule = null, countdownText = "No upcoming schedule", nextTimeLabel = "")
            }
        }
    }

    fun generateFreshTopicOfTheDay(category: String) {
        val key = apiKeyStore.current().geminiApiKey
        if (key.isBlank()) return
        scope.launch {
            _uiState.update { it.copy(isGeneratingKnowledge = true) }
            val dateKey = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
            val generated = deepAnalyzer.generateDailyKnowledge(category, dateKey, key)
            if (generated != null) {
                repository.saveDailyKnowledge(generated)
            }
            _uiState.update { it.copy(isGeneratingKnowledge = false) }
        }
    }
}

class CallViewModel(
    private val orchestrator: VoiceOrchestrator,
    private val nav: AppNavigationState
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val state: StateFlow<VoiceOrchestrator.State> = orchestrator.state

    fun startCoachCall(
        persona: PersonaMode,
        subMode: SessionSubMode = SessionSubMode.FREE_CONVERSATION,
        interviewQuestion: InterviewQuestion? = null,
        roleplay: RoleplayScenario? = null,
        knowledge: DailyKnowledgeItem? = null,
        greetingCue: String? = null
    ) {
        nav.navigateTo(AppTab.CALL_SCREEN)
        scope.launch {
            orchestrator.startSession(
                persona = persona,
                subMode = subMode,
                interviewQuestion = interviewQuestion,
                roleplay = roleplay,
                knowledge = knowledge,
                initialGreetingCue = greetingCue
            )
        }
    }

    fun handleIncomingPayload(payload: IncomingCallPayload) {
        val sub = if (payload.personaMode == PersonaMode.TECH_INTERVIEWER) {
            SessionSubMode.MOCK_INTERVIEW
        } else {
            SessionSubMode.FREE_CONVERSATION
        }
        startCoachCall(
            persona = payload.personaMode,
            subMode = sub,
            greetingCue = "This is a scheduled ${payload.durationMinutes}-minute session titled '${payload.title}'. Greet the user warmly by name right away and kick off the session!"
        )
    }

    fun setPlaybackSpeed(speed: Float) = orchestrator.setPlaybackSpeed(speed)
    fun toggleMute() = orchestrator.toggleMute()
    fun sendText(text: String) = orchestrator.sendTextMessageOrPrompt(text)
    fun triggerQuickChip(chip: String) = orchestrator.triggerQuickAction(chip)
    fun speakSlow(text: String) = orchestrator.speakTextAtSpeed(text, 0.75f)
    fun speakNormal(text: String) = orchestrator.speakTextAtSpeed(text, 1.0f)
    fun endCall() = orchestrator.endSession(saveAnalytics = true)
}

class AcademyViewModel(
    private val repository: SpeakMasterRepository,
    private val audioEngine: AudioEngine,
    private val orchestrator: VoiceOrchestrator
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    data class UiState(
        val selectedCategory: PhraseCategory? = null,
        val searchQuery: String = "",
        val phrases: List<PhraseEntry> = emptyList(),
        val totalPhrasesCount: Int = 0,
        val masteredCount: Int = 0,
        val roadmap: List<FluencyRoadmapStage> = SeedData.fluencyRoadmap,
        val roleplays: List<RoleplayScenario> = SeedData.roleplayScenarios,
        val pronunciationWords: List<PhoneticBreakdown> = SeedData.pronunciationDrillWords,
        val shadowingSentences: List<String> = SeedData.shadowingSentences,
        val isTestingPronunciation: Boolean = false,
        val activeTestWord: String? = null,
        val pronunciationResultText: String? = null,
        val pronunciationScoreResult: Int? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val allPhrasesFlow = repository.observeAllPhrases()
    private val filterFlow = MutableStateFlow<Pair<PhraseCategory?, String>>(null to "")
    private val recordedChunks = ArrayList<ByteArray>()

    init {
        scope.launch {
            combine(allPhrasesFlow, filterFlow) { all, (cat, query) ->
                val filtered = all.filter { p ->
                    (cat == null || p.category == cat) &&
                        (query.isBlank() ||
                            p.phrase.contains(query, ignoreCase = true) ||
                            p.meaning.contains(query, ignoreCase = true))
                }
                Triple(filtered, all.size, all.count { it.mastered })
            }.collect { (filtered, total, mastered) ->
                _uiState.update {
                    it.copy(
                        phrases = filtered,
                        totalPhrasesCount = total,
                        masteredCount = mastered
                    )
                }
            }
        }
    }

    fun selectCategory(cat: PhraseCategory?) {
        filterFlow.value = cat to filterFlow.value.second
        _uiState.update { it.copy(selectedCategory = cat) }
    }

    fun updateSearch(query: String) {
        filterFlow.value = filterFlow.value.first to query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleMastered(entry: PhraseEntry) {
        scope.launch {
            repository.markPhrasePracticed(entry.id, !entry.mastered)
        }
    }

    fun speakPhraseSlow(text: String) = orchestrator.speakTextAtSpeed(text, 0.75f)
    fun speakPhraseNormal(text: String) = orchestrator.speakTextAtSpeed(text, 1.0f)

    fun startSpeakAndScore(word: String) {
        if (!audioEngine.hasMicrophonePermission()) {
            _uiState.update { it.copy(pronunciationResultText = "Microphone permission is required.") }
            return
        }
        recordedChunks.clear()
        _uiState.update {
            it.copy(
                isTestingPronunciation = true,
                activeTestWord = word,
                pronunciationResultText = "Listening... Say \"$word\" clearly now",
                pronunciationScoreResult = null
            )
        }
        audioEngine.startCapture { chunk ->
            synchronized(recordedChunks) {
                recordedChunks.add(chunk.copyOf())
            }
        }
        scope.launch {
            delay(2_800L)
            stopAndScorePronunciation(word)
        }
    }

    private suspend fun stopAndScorePronunciation(word: String) {
        audioEngine.stopCapture()
        val combined = synchronized(recordedChunks) {
            val total = recordedChunks.sumOf { it.size }
            val out = ByteArray(total)
            var off = 0
            recordedChunks.forEach { c -> c.copyInto(out, off); off += c.size }
            recordedChunks.clear()
            out
        }
        val (score, feedback) = orchestrator.evaluatePronunciationCheck(word, combined)
        _uiState.update {
            it.copy(
                isTestingPronunciation = false,
                pronunciationScoreResult = score.takeIf { s -> s > 0 },
                pronunciationResultText = feedback
            )
        }
    }
}

class InterviewViewModel(
    private val repository: SpeakMasterRepository,
    private val orchestrator: VoiceOrchestrator
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    data class UiState(
        val selectedTrack: InterviewTrack? = null,
        val filterMode: FilterMode = FilterMode.ALL,
        val questions: List<InterviewQuestion> = emptyList(),
        val expandedQuestionId: Long? = null
    )

    enum class FilterMode(val label: String) {
        ALL("All Questions"),
        SAVED_VAULT("Saved Vault"),
        WEAK_AREAS("Weak Areas")
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val filterParams = MutableStateFlow<Pair<InterviewTrack?, FilterMode>>(null to FilterMode.ALL)

    init {
        scope.launch {
            combine(repository.observeInterviewQuestions(), filterParams) { all, (track, mode) ->
                all.filter { q ->
                    val matchesTrack = track == null || q.track == track
                    val matchesMode = when (mode) {
                        FilterMode.ALL -> true
                        FilterMode.SAVED_VAULT -> q.isSavedToVault
                        FilterMode.WEAK_AREAS -> q.userBestScore in 1..78 || q.lastPracticedAt == 0L
                    }
                    matchesTrack && matchesMode
                }
            }.collect { list ->
                _uiState.update { it.copy(questions = list) }
            }
        }
    }

    fun selectTrack(track: InterviewTrack?) {
        filterParams.value = track to filterParams.value.second
        _uiState.update { it.copy(selectedTrack = track) }
    }

    fun selectFilterMode(mode: FilterMode) {
        filterParams.value = filterParams.value.first to mode
        _uiState.update { it.copy(filterMode = mode) }
    }

    fun toggleExpanded(id: Long) {
        _uiState.update { it.copy(expandedQuestionId = if (it.expandedQuestionId == id) null else id) }
    }

    fun toggleVault(question: InterviewQuestion) {
        scope.launch {
            repository.toggleQuestionVault(question.id, !question.isSavedToVault)
        }
    }

    fun speakModelAnswer(answer: String) {
        orchestrator.speakTextAtSpeed(answer, 1.0f)
    }
}

class ProgressScheduleViewModel(
    private val repository: SpeakMasterRepository,
    private val callScheduler: CallScheduler
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    data class UiState(
        val profile: UserProfile = UserProfile(),
        val schedules: List<CallSchedule> = emptyList(),
        val sessions: List<SessionRecord> = emptyList(),
        val mistakes: List<MistakeEntry> = emptyList(),
        val canExactAlarm: Boolean = true,
        val totalFillersAllTime: Int = 0
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            combine(
                repository.observeUserProfile(),
                repository.observeSchedules(),
                repository.observeSessions(),
                repository.observeMistakes()
            ) { profile, schedules, sessions, mistakes ->
                UiState(
                    profile = profile,
                    schedules = schedules,
                    sessions = sessions,
                    mistakes = mistakes,
                    canExactAlarm = callScheduler.canScheduleExactAlarms(),
                    totalFillersAllTime = sessions.sumOf { it.fillerCount }
                )
            }.collect { st ->
                _uiState.value = st
                callScheduler.scheduleAll(st.schedules)
            }
        }
    }

    fun saveSchedule(schedule: CallSchedule) {
        scope.launch {
            repository.saveSchedule(schedule)
            val all = repository.getEnabledSchedules()
            callScheduler.scheduleAll(all)
        }
    }

    fun toggleScheduleEnabled(schedule: CallSchedule) {
        saveSchedule(schedule.copy(enabled = !schedule.enabled))
    }

    fun deleteSchedule(id: Long) {
        scope.launch {
            callScheduler.cancelSchedule(id)
            repository.deleteSchedule(id)
        }
    }

    fun triggerTestCall(schedule: CallSchedule) {
        callScheduler.triggerTestCall(schedule)
    }

    fun requestExactAlarmPermission() {
        callScheduler.openExactAlarmSettingsIfNeeded()
    }

    fun toggleMistakeReviewed(entry: MistakeEntry) {
        scope.launch {
            repository.setMistakeReviewed(entry.id, !entry.reviewed)
        }
    }
}

class ApiSetupViewModel(
    private val apiKeyStore: ApiKeyStore,
    private val deepAnalyzer: DeepSpeechAnalyzerClient,
    private val repository: SpeakMasterRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    data class UiState(
        val config: ApiKeysConfig = ApiKeysConfig(),
        val profile: UserProfile = UserProfile(),
        val isTesting: Boolean = false,
        val testResult: ConnectionTestResult? = null,
        val savedBanner: String? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            combine(apiKeyStore.config, repository.observeUserProfile()) { cfg, prof ->
                cfg to prof
            }.collect { (cfg, prof) ->
                _uiState.update { it.copy(config = cfg, profile = prof) }
            }
        }
    }

    fun saveKeysAndProfile(
        config: ApiKeysConfig,
        userName: String,
        englishLevel: String,
        targetRole: String
    ) {
        apiKeyStore.save(config)
        scope.launch {
            val cur = repository.getUserProfile()
            repository.updateUserProfile(
                cur.copy(
                    userName = userName.trim().ifBlank { "Alex" },
                    englishLevel = englishLevel,
                    targetRole = targetRole
                )
            )
            _uiState.update { it.copy(savedBanner = "Keys encrypted locally & profile updated.") }
        }
    }

    fun testConnections(config: ApiKeysConfig) {
        apiKeyStore.save(config)
        scope.launch {
            _uiState.update { it.copy(isTesting = true, testResult = null, savedBanner = null) }
            val result = deepAnalyzer.testAllConnections(config)
            _uiState.update { it.copy(isTesting = false, testResult = result) }
        }
    }
}
