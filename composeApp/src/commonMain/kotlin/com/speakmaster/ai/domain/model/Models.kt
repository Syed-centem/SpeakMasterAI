package com.speakmaster.ai.domain.model

import kotlinx.serialization.Serializable

enum class PersonaMode(val displayName: String, val coachName: String, val coachTitle: String) {
    ENGLISH_PROFESSOR(
        displayName = "English Professor",
        coachName = "Prof. Evelyn Vance",
        coachTitle = "Senior English Professor & Global Fluency Coach"
    ),
    TECH_INTERVIEWER(
        displayName = "Tech Interviewer",
        coachName = "Alex Mercer",
        coachTitle = "Principal SDE & Engineering Manager"
    )
}

enum class SessionSubMode(val label: String) {
    FREE_CONVERSATION("Live Conversation"),
    PHRASE_DRILL("Phrase Mastery Drill"),
    DAILY_KNOWLEDGE("Topic of the Day"),
    SHADOWING("Shadowing Coach"),
    ROLEPLAY("Roleplay Simulator"),
    MOCK_INTERVIEW("SDE / Java Interview"),
    PRONUNCIATION_LAB("Pronunciation Lab")
}

enum class PhraseCategory(val title: String) {
    STARTING_CONVERSATIONS("Starting Conversations"),
    EXPRESSING_OPINIONS("Expressing Opinions Politely"),
    BUYING_TIME("Buying Time While Thinking"),
    DISAGREEING_RESPECTFULLY("Disagreeing Respectfully"),
    WORKPLACE_MEETINGS("Workplace & Meetings"),
    TRAVEL_SMALL_TALK("Travel & Global Small Talk"),
    STORYTELLING("Storytelling")
}

enum class InterviewTrack(val title: String) {
    CORE_JAVA_JVM("Core Java & JVM"),
    SPRING_BOOT_MICROSERVICES("Spring Boot & Microservices"),
    DATABASES_SQL("Databases & SQL"),
    FRONTEND_REACT_WEB("Frontend (React & Web)"),
    DSA_SYSTEM_DESIGN("DSA & System Design"),
    HR_BEHAVIORAL_STAR("HR & Behavioral (STAR)")
}

@Serializable
enum class DiffSeverity {
    GRAMMAR_FIX,      // Red (#F43F5E)
    FILLER_OR_CLUNKY, // Amber (#F59E0B)
    NATIVE_UPGRADE    // Cyan (#00F0FF)
}

@Serializable
data class DiffHighlight(
    val originalFragment: String,
    val replacementFragment: String,
    val severity: DiffSeverity,
    val note: String = ""
)

@Serializable
data class PhoneticBreakdown(
    val word: String,
    val syllables: String,
    val stressTip: String,
    val confidencePercent: Int = 85
)

@Serializable
data class TeacherTurnEvaluation(
    val naturalResponse: String = "",
    val userMistake: String = "",
    val correctedSentence: String = "",
    val grammarRule: String = "",
    val diffHighlights: List<DiffHighlight> = emptyList(),
    val fillerWordsDetected: List<String> = emptyList(),
    val phoneticBreakdowns: List<PhoneticBreakdown> = emptyList(),
    val suggestedPhrases: List<String> = emptyList(),
    val fluencyScore: Int = 80,
    val pronunciationScore: Int = 82,
    val grammarScore: Int = 80
)

@Serializable
data class InterviewTurnEvaluation(
    val whatYouNailed: List<String> = emptyList(),
    val whatWasMissingOrIncorrect: List<String> = emptyList(),
    val englishCommunicationPolish: String = "",
    val modelTenOutOfTenAnswer: String = "",
    val technicalScore: Int = 78,
    val communicationScore: Int = 80,
    val followUpQuestion: String = ""
)

enum class Speaker {
    USER,
    AI_TEACHER,
    AI_INTERVIEWER,
    SYSTEM
}

data class ConversationMessage(
    val id: String,
    val speaker: Speaker,
    val text: String,
    val timestampMs: Long,
    val teacherEval: TeacherTurnEvaluation? = null,
    val interviewEval: InterviewTurnEvaluation? = null,
    val pronunciationScore: Int? = null,
    val replayPcm24k: ByteArray? = null
)

data class UserProfile(
    val userName: String = "Alex",
    val englishLevel: String = "Intermediate",
    val targetRole: String = "Java Full Stack & SDE",
    val dailyGoalMinutes: Int = 20,
    val totalSessions: Int = 0,
    val streakDays: Int = 1,
    val fluencyScore: Float = 72f,
    val pronunciationScore: Float = 74f,
    val grammarAccuracy: Float = 76f,
    val updatedAt: Long = 0L
)

data class PhraseEntry(
    val id: Long = 0L,
    val category: PhraseCategory,
    val phrase: String,
    val meaning: String,
    val exampleSentence: String,
    val nuanceNote: String,
    val difficulty: String = "Intermediate",
    val mastered: Boolean = false,
    val practiceCount: Int = 0,
    val lastPracticedAt: Long = 0L
)

data class MistakeEntry(
    val id: Long = 0L,
    val sessionId: Long = 0L,
    val userUtterance: String,
    val correctedSentence: String,
    val grammarRule: String,
    val category: String,
    val severity: DiffSeverity,
    val fillerWords: String = "",
    val createdAt: Long = 0L,
    val reviewed: Boolean = false
)

data class InterviewQuestion(
    val id: Long = 0L,
    val track: InterviewTrack,
    val topic: String,
    val difficulty: String,
    val question: String,
    val keyPoints: List<String>,
    val modelAnswer: String,
    val userBestScore: Int = 0,
    val lastPracticedAt: Long = 0L,
    val isSavedToVault: Boolean = false
)

data class CallSchedule(
    val id: Long = 0L,
    val title: String,
    val hour: Int,
    val minute: Int,
    val daysMask: Int = 127, // bit 0 = Mon .. bit 6 = Sun
    val durationMinutes: Int = 15,
    val personaMode: PersonaMode = PersonaMode.ENGLISH_PROFESSOR,
    val autoAnswer: Boolean = true,
    val enabled: Boolean = true,
    val lastTriggeredAt: Long = 0L
)

data class IncomingCallPayload(
    val scheduleId: Long,
    val title: String,
    val personaMode: PersonaMode,
    val durationMinutes: Int,
    val autoAnswer: Boolean,
    val triggeredAtMs: Long
)

data class SessionRecord(
    val id: Long = 0L,
    val personaMode: PersonaMode,
    val topic: String,
    val durationSeconds: Int,
    val fluencyScore: Float,
    val pronunciationScore: Float,
    val grammarScore: Float,
    val fillerCount: Int,
    val summary: String,
    val createdAt: Long
)

@Serializable
data class VocabItem(
    val word: String,
    val phonetic: String,
    val definition: String,
    val example: String
)

data class DailyKnowledgeItem(
    val id: Long = 0L,
    val dateKey: String,
    val category: String,
    val title: String,
    val storyText: String,
    val vocabItems: List<VocabItem>,
    val discussionPrompt: String,
    val completed: Boolean = false
)

data class RoleplayScenario(
    val id: String,
    val title: String,
    val setting: String,
    val aiRole: String,
    val userGoal: String,
    val starterLine: String
)

data class FluencyRoadmapStage(
    val stageNumber: Int,
    val level: String,
    val title: String,
    val focusSkills: List<String>,
    val targetScore: Int,
    val description: String
)

enum class GeminiLiveModel(val modelId: String, val label: String) {
    GEMINI_4_LIVE("models/gemini-4-live", "Gemini 4 Live"),
    GEMINI_3_8_LIVE("models/gemini-3.8-live", "Gemini 3.8 Live"),
    GEMINI_2_5_FLASH("models/gemini-2.5-flash", "Gemini 2.5 Flash")
}

enum class ThinkingLevel(val apiValue: String, val label: String) {
    LOW("LOW", "Low (Fast Chat)"),
    MEDIUM("MEDIUM", "Medium (Coaching)"),
    HIGH("HIGH", "High (SDE Deep Eval)")
}

data class ApiKeysConfig(
    val geminiApiKey: String = "",
    val deepgramApiKey: String = "",
    val elevenLabsApiKey: String = "",
    val elevenLabsVoiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val geminiVoiceName: String = "Aoede",
    val preferDeepgramAuraTts: Boolean = false,
    val liveModelId: String = GeminiLiveModel.GEMINI_4_LIVE.modelId,
    val fallbackLiveModelId: String = GeminiLiveModel.GEMINI_3_8_LIVE.modelId,
    val englishThinkingLevel: ThinkingLevel = ThinkingLevel.LOW,
    val interviewThinkingLevel: ThinkingLevel = ThinkingLevel.HIGH
)

data class ConnectionTestResult(
    val geminiLiveOk: Boolean = false,
    val geminiRestOk: Boolean = false,
    val deepgramOk: Boolean = false,
    val elevenLabsOk: Boolean = false,
    val message: String = "",
    val testedAtMs: Long = 0L
)
