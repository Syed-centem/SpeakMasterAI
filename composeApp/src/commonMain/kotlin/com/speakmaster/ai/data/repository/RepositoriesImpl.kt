package com.speakmaster.ai.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.speakmaster.ai.data.db.SeedData
import com.speakmaster.ai.db.SpeakMasterDatabase
import com.speakmaster.ai.domain.model.*
import com.speakmaster.ai.domain.repository.SpeakMasterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SpeakMasterRepositoryImpl(
    private val db: SpeakMasterDatabase
) : SpeakMasterRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val queries = db.speakMasterQueries

    override fun observeUserProfile(): Flow<UserProfile> =
        queries.selectUserProfile()
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { row ->
                row?.let {
                    UserProfile(
                        userName = it.user_name,
                        englishLevel = it.english_level,
                        targetRole = it.target_role,
                        dailyGoalMinutes = it.daily_goal_minutes.toInt(),
                        totalSessions = it.total_sessions.toInt(),
                        streakDays = it.streak_days.toInt(),
                        fluencyScore = it.fluency_score.toFloat(),
                        pronunciationScore = it.pronunciation_score.toFloat(),
                        grammarAccuracy = it.grammar_accuracy.toFloat(),
                        updatedAt = it.updated_at
                    )
                } ?: UserProfile()
            }

    override suspend fun getUserProfile(): UserProfile = withContext(Dispatchers.IO) {
        queries.selectUserProfile().executeAsOneOrNull()?.let {
            UserProfile(
                userName = it.user_name,
                englishLevel = it.english_level,
                targetRole = it.target_role,
                dailyGoalMinutes = it.daily_goal_minutes.toInt(),
                totalSessions = it.total_sessions.toInt(),
                streakDays = it.streak_days.toInt(),
                fluencyScore = it.fluency_score.toFloat(),
                pronunciationScore = it.pronunciation_score.toFloat(),
                grammarAccuracy = it.grammar_accuracy.toFloat(),
                updatedAt = it.updated_at
            )
        } ?: UserProfile()
    }

    override suspend fun updateUserProfile(profile: UserProfile): Unit = withContext(Dispatchers.IO) {
        queries.upsertUserProfile(
            user_name = profile.userName,
            english_level = profile.englishLevel,
            target_role = profile.targetRole,
            daily_goal_minutes = profile.dailyGoalMinutes.toLong(),
            total_sessions = profile.totalSessions.toLong(),
            streak_days = profile.streakDays.toLong(),
            fluency_score = profile.fluencyScore.toDouble(),
            pronunciation_score = profile.pronunciationScore.toDouble(),
            grammar_accuracy = profile.grammarAccuracy.toDouble(),
            updated_at = Clock.System.now().toEpochMilliseconds()
        )
    }

    override fun observeAllPhrases(): Flow<List<PhraseEntry>> =
        queries.selectAllPhrases()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observePhrasesByCategory(category: PhraseCategory): Flow<List<PhraseEntry>> =
        queries.selectPhrasesByCategory(category.name)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun markPhrasePracticed(id: Long, mastered: Boolean): Unit = withContext(Dispatchers.IO) {
        queries.updatePhraseMastery(
            mastered = if (mastered) 1L else 0L,
            last_practiced_at = Clock.System.now().toEpochMilliseconds(),
            id = id
        )
    }

    override fun observeMistakes(): Flow<List<MistakeEntry>> =
        queries.selectAllMistakes()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map {
                    MistakeEntry(
                        id = it.id,
                        sessionId = it.session_id,
                        userUtterance = it.user_utterance,
                        correctedSentence = it.corrected_sentence,
                        grammarRule = it.grammar_rule,
                        category = it.category,
                        severity = runCatching { DiffSeverity.valueOf(it.severity) }.getOrDefault(DiffSeverity.GRAMMAR_FIX),
                        fillerWords = it.filler_words,
                        createdAt = it.created_at,
                        reviewed = it.reviewed != 0L
                    )
                }
            }

    override suspend fun logMistake(entry: MistakeEntry): Unit = withContext(Dispatchers.IO) {
        queries.insertMistake(
            session_id = entry.sessionId,
            user_utterance = entry.userUtterance,
            corrected_sentence = entry.correctedSentence,
            grammar_rule = entry.grammarRule,
            category = entry.category,
            severity = entry.severity.name,
            filler_words = entry.fillerWords,
            created_at = if (entry.createdAt > 0L) entry.createdAt else Clock.System.now().toEpochMilliseconds(),
            reviewed = if (entry.reviewed) 1L else 0L
        )
    }

    override suspend fun setMistakeReviewed(id: Long, reviewed: Boolean): Unit = withContext(Dispatchers.IO) {
        queries.markMistakeReviewed(reviewed = if (reviewed) 1L else 0L, id = id)
    }

    override fun observeInterviewQuestions(): Flow<List<InterviewQuestion>> =
        queries.selectAllInterviewQuestions()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeSavedVaultQuestions(): Flow<List<InterviewQuestion>> =
        queries.selectSavedVaultQuestions()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun recordInterviewScore(questionId: Long, score: Int): Unit = withContext(Dispatchers.IO) {
        queries.updateInterviewQuestionScore(
            value = score.toLong(),
            last_practiced_at = Clock.System.now().toEpochMilliseconds(),
            id = questionId
        )
    }

    override suspend fun toggleQuestionVault(questionId: Long, saved: Boolean): Unit = withContext(Dispatchers.IO) {
        queries.toggleInterviewVault(
            is_saved_to_vault = if (saved) 1L else 0L,
            id = questionId
        )
    }

    override fun observeSchedules(): Flow<List<CallSchedule>> =
        queries.selectAllSchedules()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getEnabledSchedules(): List<CallSchedule> = withContext(Dispatchers.IO) {
        queries.selectEnabledSchedules().executeAsList().map { it.toDomain() }
    }

    override suspend fun getScheduleById(id: Long): CallSchedule? = withContext(Dispatchers.IO) {
        queries.selectScheduleById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun saveSchedule(schedule: CallSchedule): Long = withContext(Dispatchers.IO) {
        if (schedule.id == 0L) {
            queries.insertSchedule(
                title = schedule.title,
                hour = schedule.hour.toLong(),
                minute = schedule.minute.toLong(),
                days_mask = schedule.daysMask.toLong(),
                duration_minutes = schedule.durationMinutes.toLong(),
                persona_mode = schedule.personaMode.name,
                auto_answer = if (schedule.autoAnswer) 1L else 0L,
                enabled = if (schedule.enabled) 1L else 0L,
                last_triggered_at = schedule.lastTriggeredAt
            )
            queries.selectAllSchedules().executeAsList().maxOfOrNull { it.id } ?: 1L
        } else {
            queries.updateSchedule(
                title = schedule.title,
                hour = schedule.hour.toLong(),
                minute = schedule.minute.toLong(),
                days_mask = schedule.daysMask.toLong(),
                duration_minutes = schedule.durationMinutes.toLong(),
                persona_mode = schedule.personaMode.name,
                auto_answer = if (schedule.autoAnswer) 1L else 0L,
                enabled = if (schedule.enabled) 1L else 0L,
                id = schedule.id
            )
            schedule.id
        }
    }

    override suspend fun deleteSchedule(id: Long): Unit = withContext(Dispatchers.IO) {
        queries.deleteSchedule(id)
    }

    override suspend fun markScheduleTriggered(id: Long, timestampMs: Long): Unit = withContext(Dispatchers.IO) {
        queries.updateScheduleTriggered(last_triggered_at = timestampMs, id = id)
    }

    override fun observeSessions(): Flow<List<SessionRecord>> =
        queries.selectAllSessions()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map {
                    SessionRecord(
                        id = it.id,
                        personaMode = runCatching { PersonaMode.valueOf(it.persona_mode) }.getOrDefault(PersonaMode.ENGLISH_PROFESSOR),
                        topic = it.topic,
                        durationSeconds = it.duration_seconds.toInt(),
                        fluencyScore = it.fluency_score.toFloat(),
                        pronunciationScore = it.pronunciation_score.toFloat(),
                        grammarScore = it.grammar_score.toFloat(),
                        fillerCount = it.filler_count.toInt(),
                        summary = it.summary,
                        createdAt = it.created_at
                    )
                }
            }

    override suspend fun saveSession(record: SessionRecord): Unit = withContext(Dispatchers.IO) {
        queries.insertSession(
            persona_mode = record.personaMode.name,
            topic = record.topic,
            duration_seconds = record.durationSeconds.toLong(),
            fluency_score = record.fluencyScore.toDouble(),
            pronunciation_score = record.pronunciationScore.toDouble(),
            grammar_score = record.grammarScore.toDouble(),
            filler_count = record.fillerCount.toLong(),
            summary = record.summary,
            created_at = if (record.createdAt > 0L) record.createdAt else Clock.System.now().toEpochMilliseconds()
        )
    }

    override fun observeDailyKnowledge(): Flow<List<DailyKnowledgeItem>> =
        queries.selectAllDailyKnowledge()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map {
                    val vocab = runCatching { json.decodeFromString<List<VocabItem>>(it.vocab_json) }.getOrDefault(emptyList())
                    DailyKnowledgeItem(
                        id = it.id,
                        dateKey = it.date_key,
                        category = it.category,
                        title = it.title,
                        storyText = it.story_text,
                        vocabItems = vocab,
                        discussionPrompt = it.discussion_prompt,
                        completed = it.completed != 0L
                    )
                }
            }

    override suspend fun saveDailyKnowledge(item: DailyKnowledgeItem): Unit = withContext(Dispatchers.IO) {
        queries.insertDailyKnowledge(
            date_key = item.dateKey,
            category = item.category,
            title = item.title,
            story_text = item.storyText,
            vocab_json = json.encodeToString(item.vocabItems),
            discussion_prompt = item.discussionPrompt,
            completed = if (item.completed) 1L else 0L
        )
    }

    override suspend fun markDailyKnowledgeCompleted(id: Long, completed: Boolean): Unit = withContext(Dispatchers.IO) {
        queries.markDailyKnowledgeCompleted(completed = if (completed) 1L else 0L, id = id)
    }

    override suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val now = Clock.System.now().toEpochMilliseconds()
        db.transaction {
            if (queries.selectUserProfile().executeAsOneOrNull() == null) {
                queries.upsertUserProfile(
                    user_name = "Alex",
                    english_level = "Intermediate",
                    target_role = "Java Full Stack & SDE",
                    daily_goal_minutes = 20L,
                    total_sessions = 4L,
                    streak_days = 3L,
                    fluency_score = 74.0,
                    pronunciation_score = 76.0,
                    grammar_accuracy = 78.0,
                    updated_at = now
                )
            }
            if (queries.countPhrases().executeAsOne() == 0L) {
                SeedData.allPhrases().forEach { p ->
                    queries.insertPhrase(
                        category = p.category.name,
                        phrase = p.phrase,
                        meaning = p.meaning,
                        example_sentence = p.exampleSentence,
                        nuance_note = p.nuanceNote,
                        difficulty = p.difficulty,
                        mastered = 0L,
                        practice_count = 0L,
                        last_practiced_at = 0L
                    )
                }
            }
            if (queries.countInterviewQuestions().executeAsOne() == 0L) {
                SeedData.allInterviewQuestions().forEach { q ->
                    queries.insertInterviewQuestion(
                        track = q.track.name,
                        topic = q.topic,
                        difficulty = q.difficulty,
                        question = q.question,
                        key_points = json.encodeToString(q.keyPoints),
                        model_answer = q.modelAnswer,
                        user_best_score = 0L,
                        last_practiced_at = 0L,
                        is_saved_to_vault = 0L
                    )
                }
            }
            if (queries.countSchedules().executeAsOne() == 0L) {
                SeedData.defaultSchedules().forEach { s ->
                    queries.insertSchedule(
                        title = s.title,
                        hour = s.hour.toLong(),
                        minute = s.minute.toLong(),
                        days_mask = s.daysMask.toLong(),
                        duration_minutes = s.durationMinutes.toLong(),
                        persona_mode = s.personaMode.name,
                        auto_answer = if (s.autoAnswer) 1L else 0L,
                        enabled = if (s.enabled) 1L else 0L,
                        last_triggered_at = 0L
                    )
                }
            }
            if (queries.countDailyKnowledge().executeAsOne() == 0L) {
                SeedData.defaultDailyKnowledge().forEach { d ->
                    queries.insertDailyKnowledge(
                        date_key = d.dateKey,
                        category = d.category,
                        title = d.title,
                        story_text = d.storyText,
                        vocab_json = json.encodeToString(d.vocabItems),
                        discussion_prompt = d.discussionPrompt,
                        completed = 0L
                    )
                }
            }
        }
    }

    private fun com.speakmaster.ai.db.Phrase_entry.toDomain() = PhraseEntry(
        id = id,
        category = runCatching { PhraseCategory.valueOf(category) }.getOrDefault(PhraseCategory.STARTING_CONVERSATIONS),
        phrase = phrase,
        meaning = meaning,
        exampleSentence = example_sentence,
        nuanceNote = nuance_note,
        difficulty = difficulty,
        mastered = mastered != 0L,
        practiceCount = practice_count.toInt(),
        lastPracticedAt = last_practiced_at
    )

    private fun com.speakmaster.ai.db.Interview_question.toDomain() = InterviewQuestion(
        id = id,
        track = runCatching { InterviewTrack.valueOf(track) }.getOrDefault(InterviewTrack.CORE_JAVA_JVM),
        topic = topic,
        difficulty = difficulty,
        question = question,
        keyPoints = runCatching { json.decodeFromString<List<String>>(key_points) }.getOrDefault(emptyList()),
        modelAnswer = model_answer,
        userBestScore = user_best_score.toInt(),
        lastPracticedAt = last_practiced_at,
        isSavedToVault = is_saved_to_vault != 0L
    )

    private fun com.speakmaster.ai.db.Call_schedule.toDomain() = CallSchedule(
        id = id,
        title = title,
        hour = hour.toInt(),
        minute = minute.toInt(),
        daysMask = days_mask.toInt(),
        durationMinutes = duration_minutes.toInt(),
        personaMode = runCatching { PersonaMode.valueOf(persona_mode) }.getOrDefault(PersonaMode.ENGLISH_PROFESSOR),
        autoAnswer = auto_answer != 0L,
        enabled = enabled != 0L,
        lastTriggeredAt = last_triggered_at
    )
}
