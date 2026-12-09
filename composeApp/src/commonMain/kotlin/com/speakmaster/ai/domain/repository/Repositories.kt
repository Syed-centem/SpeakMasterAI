package com.speakmaster.ai.domain.repository

import com.speakmaster.ai.domain.model.*
import kotlinx.coroutines.flow.Flow

interface SpeakMasterRepository {
    fun observeUserProfile(): Flow<UserProfile>
    suspend fun getUserProfile(): UserProfile
    suspend fun updateUserProfile(profile: UserProfile)

    fun observeAllPhrases(): Flow<List<PhraseEntry>>
    fun observePhrasesByCategory(category: PhraseCategory): Flow<List<PhraseEntry>>
    suspend fun markPhrasePracticed(id: Long, mastered: Boolean)

    fun observeMistakes(): Flow<List<MistakeEntry>>
    suspend fun logMistake(entry: MistakeEntry)
    suspend fun setMistakeReviewed(id: Long, reviewed: Boolean)

    fun observeInterviewQuestions(): Flow<List<InterviewQuestion>>
    fun observeSavedVaultQuestions(): Flow<List<InterviewQuestion>>
    suspend fun recordInterviewScore(questionId: Long, score: Int)
    suspend fun toggleQuestionVault(questionId: Long, saved: Boolean)

    fun observeSchedules(): Flow<List<CallSchedule>>
    suspend fun getEnabledSchedules(): List<CallSchedule>
    suspend fun getScheduleById(id: Long): CallSchedule?
    suspend fun saveSchedule(schedule: CallSchedule): Long
    suspend fun deleteSchedule(id: Long)
    suspend fun markScheduleTriggered(id: Long, timestampMs: Long)

    fun observeSessions(): Flow<List<SessionRecord>>
    suspend fun saveSession(record: SessionRecord)

    fun observeDailyKnowledge(): Flow<List<DailyKnowledgeItem>>
    suspend fun saveDailyKnowledge(item: DailyKnowledgeItem)
    suspend fun markDailyKnowledgeCompleted(id: Long, completed: Boolean)

    suspend fun ensureSeeded()
}
