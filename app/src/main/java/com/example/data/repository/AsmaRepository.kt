package com.example.data.repository

import com.example.data.db.AssessmentDao
import com.example.data.db.AssessmentMode
import com.example.data.db.AssessmentSessionEntity
import com.example.data.db.GameScoreDao
import com.example.data.db.GameScoreRecordEntity
import com.example.data.db.LearningProgressDao
import com.example.data.db.MemorizationTrack
import com.example.data.db.NameLearningProgressEntity
import com.example.data.db.RecognitionAttemptEntity
import com.example.data.db.RecognitionOutcome
import com.example.data.db.SessionNameSnapshotEntity
import com.example.data.db.SpeedBlitzDao
import com.example.data.db.SpeedBlitzRecordEntity
import com.example.data.model.AsmaName
import com.example.data.model.HadithEntry
import kotlinx.coroutines.flow.Flow

class AsmaRepository(
    private val assetLoader: AsmaAssetLoader,
    private val assessmentDao: AssessmentDao,
    private val learningProgressDao: LearningProgressDao,
    private val gameScoreDao: GameScoreDao,
    private val speedBlitzDao: SpeedBlitzDao
) {
    val allNames: List<AsmaName> get() = assetLoader.names
    val namesById: Map<Int, AsmaName> get() = assetLoader.namesById
    val allHadiths: List<HadithEntry> get() = assetLoader.hadiths

    fun getNamesForTrack(track: MemorizationTrack): List<AsmaName> =
        assetLoader.getNamesForTrack(track)

    fun getNamesByIdForTrack(track: MemorizationTrack): Map<Int, AsmaName> =
        assetLoader.getNamesByIdForTrack(track)

    fun getNameById(
        nameId: Int,
        track: MemorizationTrack = MemorizationTrack.ALLAH_NAMES
    ): AsmaName? = assetLoader.getNamesByIdForTrack(track)[nameId]

    fun observeActiveSessionForTrack(track: MemorizationTrack): Flow<AssessmentSessionEntity?> =
        assessmentDao.observeActiveSessionForTrack(track)

    fun observeCompletedSessionsForTrack(track: MemorizationTrack): Flow<List<AssessmentSessionEntity>> =
        assessmentDao.observeCompletedSessionsForTrack(track)

    fun observeCompletedSessions(): Flow<List<AssessmentSessionEntity>> =
        assessmentDao.observeCompletedSessions()

    fun observeSessionById(sessionId: Long): Flow<AssessmentSessionEntity?> =
        assessmentDao.observeSessionById(sessionId)

    fun observeSnapshotsForSession(sessionId: Long): Flow<List<SessionNameSnapshotEntity>> =
        assessmentDao.observeSnapshotsForSession(sessionId)

    fun observeRecentCompletedSnapshots(
        track: MemorizationTrack,
        limit: Int = 5
    ): Flow<List<SessionNameSnapshotEntity>> =
        assessmentDao.observeSnapshotsForRecentCompletedSessions(track, limit)

    fun observeLearningProgressForTrack(track: MemorizationTrack): Flow<List<NameLearningProgressEntity>> =
        learningProgressDao.observeProgressForTrack(track)

    fun observeAllLearningProgress(): Flow<List<NameLearningProgressEntity>> =
        learningProgressDao.observeAllProgress()

    suspend fun startOrResumeSession(
        track: MemorizationTrack,
        mode: AssessmentMode,
        durationMinutes: Int = 5
    ): Long {
        val existing = assessmentDao.getActiveSessionForTrack(track)
        if (existing != null) {
            if (existing.durationMinutes != durationMinutes) {
                assessmentDao.updateActiveSessionDurationMinutes(existing.sessionId, durationMinutes)
            }
            return existing.sessionId
        }
        return assessmentDao.startNewSessionTransaction(
            trackType = track,
            mode = mode,
            startedAt = System.currentTimeMillis(),
            durationMinutes = durationMinutes
        )
    }

    suspend fun updateActiveSessionMode(sessionId: Long, mode: AssessmentMode) {
        assessmentDao.updateActiveSessionMode(sessionId, mode)
    }

    suspend fun updateSessionMaxStreak(sessionId: Long, streakMultiplier: Int) {
        assessmentDao.updateSessionMaxStreak(sessionId, streakMultiplier)
    }

    suspend fun recordIndependentRecall(
        sessionId: Long,
        nameId: Int,
        rawTranscript: String,
        confidenceScore: Float
    ): Boolean {
        return assessmentDao.recordIndependentRecallTransaction(
            sessionId = sessionId,
            nameId = nameId,
            rawTranscript = rawTranscript,
            confidenceScore = confidenceScore,
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun logRecognitionAttempt(
        sessionId: Long,
        rawTranscript: String,
        matchedNameId: Int?,
        confidenceScore: Float,
        outcome: RecognitionOutcome
    ) {
        assessmentDao.insertAttempt(
            RecognitionAttemptEntity(
                sessionId = sessionId,
                rawTranscript = rawTranscript,
                matchedNameId = matchedNameId,
                confidenceScore = confidenceScore,
                outcome = outcome,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordHintUsed(sessionId: Long, nameId: Int, hintLevel: Int) {
        assessmentDao.recordHintUsedTransaction(
            sessionId = sessionId,
            nameId = nameId,
            hintLevel = hintLevel,
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun completeSession(
        sessionId: Long,
        maxStreakMultiplier: Int = 0
    ): AssessmentSessionEntity? {
        return assessmentDao.completeSessionTransaction(
            sessionId = sessionId,
            endedAt = System.currentTimeMillis(),
            maxStreakMultiplier = maxStreakMultiplier
        )
    }

    suspend fun discardActiveSession(sessionId: Long) {
        assessmentDao.deleteSession(sessionId)
    }

    fun observeAllGameScores(): Flow<List<GameScoreRecordEntity>> =
        gameScoreDao.observeAllScoreRecords()

    fun observeGameScoresForTrack(track: MemorizationTrack): Flow<List<GameScoreRecordEntity>> =
        gameScoreDao.observeScoreRecordsForTrack(track)

    suspend fun saveGameScoreRecord(record: GameScoreRecordEntity): Long =
        gameScoreDao.insertScoreRecord(record)

    fun observeAllSpeedBlitzRecords(): Flow<List<SpeedBlitzRecordEntity>> =
        speedBlitzDao.observeAllSpeedBlitzRecords()

    fun observeSpeedBlitzRecordsForTrack(track: MemorizationTrack): Flow<List<SpeedBlitzRecordEntity>> =
        speedBlitzDao.observeSpeedBlitzRecordsForTrack(track)

    suspend fun getHighestSpeedBlitzNamesCountForTrack(track: MemorizationTrack): Int =
        speedBlitzDao.getHighestNamesCountForTrack(track) ?: 0

    suspend fun saveSpeedBlitzRecord(record: SpeedBlitzRecordEntity): Long =
        speedBlitzDao.insertSpeedBlitzRecord(record)
}
