package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AssessmentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AssessmentSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<AssessmentSessionEntity>)

    @Update
    suspend fun updateSession(session: AssessmentSessionEntity)

    @Query("SELECT * FROM assessment_sessions WHERE session_id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): AssessmentSessionEntity?

    @Query("SELECT * FROM assessment_sessions WHERE session_id = :sessionId LIMIT 1")
    fun observeSessionById(sessionId: Long): Flow<AssessmentSessionEntity?>

    @Query("SELECT * FROM assessment_sessions WHERE status = 'IN_PROGRESS' AND track_type = :trackType ORDER BY started_at DESC LIMIT 1")
    suspend fun getActiveSessionForTrack(trackType: MemorizationTrack): AssessmentSessionEntity?

    @Query("SELECT * FROM assessment_sessions WHERE status = 'IN_PROGRESS' AND track_type = :trackType ORDER BY started_at DESC LIMIT 1")
    fun observeActiveSessionForTrack(trackType: MemorizationTrack): Flow<AssessmentSessionEntity?>

    @Query("SELECT * FROM assessment_sessions WHERE status = 'IN_PROGRESS' ORDER BY started_at DESC LIMIT 1")
    suspend fun getActiveSession(): AssessmentSessionEntity?

    @Query("SELECT * FROM assessment_sessions WHERE status = 'IN_PROGRESS' ORDER BY started_at DESC LIMIT 1")
    fun observeActiveSession(): Flow<AssessmentSessionEntity?>

    @Query("SELECT * FROM assessment_sessions WHERE status = 'COMPLETED' AND track_type = :trackType ORDER BY started_at DESC")
    fun observeCompletedSessionsForTrack(trackType: MemorizationTrack): Flow<List<AssessmentSessionEntity>>

    @Query("SELECT * FROM assessment_sessions WHERE status = 'COMPLETED' ORDER BY started_at DESC")
    fun observeCompletedSessions(): Flow<List<AssessmentSessionEntity>>

    @Query("SELECT * FROM assessment_sessions ORDER BY session_id ASC")
    suspend fun getAllSessions(): List<AssessmentSessionEntity>

    @Query("UPDATE assessment_sessions SET mode = :mode WHERE session_id = :sessionId AND status = 'IN_PROGRESS'")
    suspend fun updateActiveSessionMode(sessionId: Long, mode: AssessmentMode)

    @Query("UPDATE assessment_sessions SET duration_minutes = :durationMinutes WHERE session_id = :sessionId AND status = 'IN_PROGRESS'")
    suspend fun updateActiveSessionDurationMinutes(sessionId: Long, durationMinutes: Int)

    @Query("UPDATE assessment_sessions SET max_streak_multiplier = MAX(max_streak_multiplier, :streakMultiplier) WHERE session_id = :sessionId AND status = 'IN_PROGRESS'")
    suspend fun updateSessionMaxStreak(sessionId: Long, streakMultiplier: Int)

    @Query("DELETE FROM assessment_sessions WHERE session_id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM assessment_sessions")
    suspend fun clearAllSessions()

    // Snapshots
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshots(snapshots: List<SessionNameSnapshotEntity>)

    @Update
    suspend fun updateSnapshot(snapshot: SessionNameSnapshotEntity)

    @Query("SELECT * FROM session_name_snapshots WHERE session_id = :sessionId ORDER BY name_id ASC")
    fun observeSnapshotsForSession(sessionId: Long): Flow<List<SessionNameSnapshotEntity>>

    @Query(
        """
        SELECT * FROM session_name_snapshots
        WHERE session_id IN (
            SELECT session_id FROM assessment_sessions
            WHERE status = 'COMPLETED' AND track_type = :trackType
            ORDER BY started_at DESC
            LIMIT :limit
        )
        """
    )
    fun observeSnapshotsForRecentCompletedSessions(
        trackType: MemorizationTrack,
        limit: Int = 5
    ): Flow<List<SessionNameSnapshotEntity>>

    @Query("SELECT * FROM session_name_snapshots WHERE session_id = :sessionId ORDER BY name_id ASC")
    suspend fun getSnapshotsForSession(sessionId: Long): List<SessionNameSnapshotEntity>

    @Query("SELECT * FROM session_name_snapshots WHERE session_id = :sessionId AND name_id = :nameId LIMIT 1")
    suspend fun getSnapshot(sessionId: Long, nameId: Int): SessionNameSnapshotEntity?

    @Query("SELECT MAX(recall_order) FROM session_name_snapshots WHERE session_id = :sessionId")
    suspend fun getMaxRecallOrder(sessionId: Long): Int?

    @Query("SELECT * FROM session_name_snapshots ORDER BY snapshot_id ASC")
    suspend fun getAllSnapshots(): List<SessionNameSnapshotEntity>

    // Recognition Attempts
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: RecognitionAttemptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempts(attempts: List<RecognitionAttemptEntity>)

    @Query("SELECT * FROM recognition_attempts WHERE session_id = :sessionId ORDER BY timestamp DESC")
    fun observeAttemptsForSession(sessionId: Long): Flow<List<RecognitionAttemptEntity>>

    @Query("SELECT * FROM recognition_attempts ORDER BY attempt_id ASC")
    suspend fun getAllAttempts(): List<RecognitionAttemptEntity>

    // Learning progress helpers needed inside session completion transaction
    @Query("SELECT * FROM name_learning_progress WHERE track_type = :trackType AND name_id = :nameId LIMIT 1")
    suspend fun getProgressById(trackType: MemorizationTrack, nameId: Int): NameLearningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: NameLearningProgressEntity)

    @Transaction
    suspend fun startNewSessionTransaction(
        trackType: MemorizationTrack,
        mode: AssessmentMode,
        startedAt: Long,
        durationMinutes: Int = 5
    ): Long {
        val totalItems = trackType.totalCount
        val sessionId = insertSession(
            AssessmentSessionEntity(
                trackType = trackType,
                startedAt = startedAt,
                endedAt = null,
                mode = mode,
                status = SessionStatus.IN_PROGRESS,
                independentCount = 0,
                assistedCount = 0,
                unrecalledCount = totalItems,
                durationMinutes = durationMinutes
            )
        )
        val initialSnapshots = (1..totalItems).map { nameId ->
            SessionNameSnapshotEntity(
                sessionId = sessionId,
                trackType = trackType,
                nameId = nameId,
                recallState = RecallState.GREY,
                recallOrder = null,
                recalledAt = null,
                hintLevelUsed = 0
            )
        }
        insertSnapshots(initialSnapshots)
        return sessionId
    }

    /**
     * Immediately persists an independent recall during an active session so progress survives
     * process death or reboot. Returns true if the name was newly credited as GREEN; false if
     * it was already GREEN or AMBER (duplicate).
     */
    @Transaction
    suspend fun recordIndependentRecallTransaction(
        sessionId: Long,
        nameId: Int,
        rawTranscript: String,
        confidenceScore: Float,
        timestamp: Long
    ): Boolean {
        val session = getSessionById(sessionId) ?: return false
        if (session.status != SessionStatus.IN_PROGRESS) return false

        val snapshot = getSnapshot(sessionId, nameId) ?: return false

        // Strictly prevent duplicates or upgrading AMBER -> GREEN
        if (snapshot.recallState == RecallState.GREEN || snapshot.recallState == RecallState.AMBER) {
            insertAttempt(
                RecognitionAttemptEntity(
                    sessionId = sessionId,
                    rawTranscript = rawTranscript,
                    matchedNameId = nameId,
                    confidenceScore = confidenceScore,
                    outcome = RecognitionOutcome.DUPLICATE,
                    timestamp = timestamp
                )
            )
            return false
        }

        val nextOrder = (getMaxRecallOrder(sessionId) ?: 0) + 1
        updateSnapshot(
            snapshot.copy(
                recallState = RecallState.GREEN,
                recallOrder = nextOrder,
                recalledAt = timestamp,
                hintLevelUsed = 0
            )
        )
        insertAttempt(
            RecognitionAttemptEntity(
                sessionId = sessionId,
                rawTranscript = rawTranscript,
                matchedNameId = nameId,
                confidenceScore = confidenceScore,
                outcome = RecognitionOutcome.STRONG_MATCH,
                timestamp = timestamp
            )
        )

        val snapshots = getSnapshotsForSession(sessionId)
        val greenCount = snapshots.count { it.recallState == RecallState.GREEN }
        val amberCount = snapshots.count { it.recallState == RecallState.AMBER }
        val greyCount = snapshots.count { it.recallState == RecallState.GREY }
        updateSession(
            session.copy(
                independentCount = greenCount,
                assistedCount = amberCount,
                unrecalledCount = greyCount
            )
        )
        return true
    }

    /**
     * Marks a circle AMBER upon opening or advancing any progressive hint step (1..4).
     * Never increments independentCount and never downgrades an already GREEN circle.
     */
    @Transaction
    suspend fun recordHintUsedTransaction(
        sessionId: Long,
        nameId: Int,
        hintLevel: Int,
        timestamp: Long
    ) {
        val session = getSessionById(sessionId) ?: return
        if (session.status != SessionStatus.IN_PROGRESS) return

        val snapshot = getSnapshot(sessionId, nameId) ?: return
        if (snapshot.recallState == RecallState.GREEN) return

        val newLevel = maxOf(snapshot.hintLevelUsed, hintLevel.coerceIn(1, 4))
        updateSnapshot(
            snapshot.copy(
                recallState = RecallState.AMBER,
                recalledAt = snapshot.recalledAt ?: timestamp,
                hintLevelUsed = newLevel
            )
        )

        val snapshots = getSnapshotsForSession(sessionId)
        val greenCount = snapshots.count { it.recallState == RecallState.GREEN }
        val amberCount = snapshots.count { it.recallState == RecallState.AMBER }
        val greyCount = snapshots.count { it.recallState == RecallState.GREY }
        updateSession(
            session.copy(
                independentCount = greenCount,
                assistedCount = amberCount,
                unrecalledCount = greyCount
            )
        )
    }

    /**
     * Atomically completes the session, locks all snapshots as an immutable historical record,
     * and updates overall spaced-review mastery in name_learning_progress for that track.
     */
    @Transaction
    suspend fun completeSessionTransaction(
        sessionId: Long,
        endedAt: Long,
        maxStreakMultiplier: Int = 0
    ): AssessmentSessionEntity? {
        val session = getSessionById(sessionId) ?: return null
        if (session.status == SessionStatus.COMPLETED) return session

        val snapshots = getSnapshotsForSession(sessionId)
        val greenCount = snapshots.count { it.recallState == RecallState.GREEN }
        val amberCount = snapshots.count { it.recallState == RecallState.AMBER }
        val greyCount = snapshots.count { it.recallState == RecallState.GREY }

        val finalized = session.copy(
            endedAt = endedAt,
            status = SessionStatus.COMPLETED,
            independentCount = greenCount,
            assistedCount = amberCount,
            unrecalledCount = greyCount,
            maxStreakMultiplier = maxOf(session.maxStreakMultiplier, maxStreakMultiplier)
        )
        updateSession(finalized)

        val dayMillis = 24L * 60L * 60L * 1000L
        val track = session.trackType
        for (snap in snapshots) {
            val existing = getProgressById(track, snap.nameId)
                ?: NameLearningProgressEntity(trackType = track, nameId = snap.nameId)
            when (snap.recallState) {
                RecallState.GREEN -> {
                    val newIndependent = existing.totalIndependentRecalls + 1
                    val intervalDays = when {
                        newIndependent >= 5 -> 14L
                        newIndependent >= 3 -> 7L
                        newIndependent == 2 -> 3L
                        else -> 1L
                    }
                    val level = if (newIndependent >= 3) MasteryLevel.MASTERED else MasteryLevel.LEARNING
                    upsertProgress(
                        existing.copy(
                            totalIndependentRecalls = newIndependent,
                            lastRecalledAt = endedAt,
                            nextReviewDueAt = endedAt + intervalDays * dayMillis,
                            masteryLevel = level
                        )
                    )
                }

                RecallState.AMBER -> {
                    val newAssisted = existing.totalAssistedRecalls + 1
                    val level = when {
                        existing.masteryLevel == MasteryLevel.MASTERED -> MasteryLevel.REVIEW_DUE
                        else -> MasteryLevel.LEARNING
                    }
                    upsertProgress(
                        existing.copy(
                            totalAssistedRecalls = newAssisted,
                            nextReviewDueAt = endedAt + dayMillis,
                            masteryLevel = level
                        )
                    )
                }

                RecallState.GREY -> {
                    // If previously learned and review time has passed, flag REVIEW_DUE
                    val dueAt = existing.nextReviewDueAt
                    if (existing.totalIndependentRecalls > 0 && dueAt != null && dueAt <= endedAt) {
                        upsertProgress(existing.copy(masteryLevel = MasteryLevel.REVIEW_DUE))
                    }
                }
            }
        }
        return finalized
    }
}

@Dao
interface LearningProgressDao {
    @Query("SELECT * FROM name_learning_progress WHERE track_type = :trackType ORDER BY name_id ASC")
    fun observeProgressForTrack(trackType: MemorizationTrack): Flow<List<NameLearningProgressEntity>>

    @Query("SELECT * FROM name_learning_progress ORDER BY track_type ASC, name_id ASC")
    fun observeAllProgress(): Flow<List<NameLearningProgressEntity>>

    @Query("SELECT * FROM name_learning_progress WHERE track_type = :trackType AND name_id = :nameId LIMIT 1")
    fun observeProgressForName(trackType: MemorizationTrack, nameId: Int): Flow<NameLearningProgressEntity?>

    @Query("SELECT * FROM name_learning_progress ORDER BY track_type ASC, name_id ASC")
    suspend fun getAllProgress(): List<NameLearningProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NameLearningProgressEntity>)

    @Query("DELETE FROM name_learning_progress")
    suspend fun clearAll()
}

@Dao
interface GameScoreDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScoreRecord(record: GameScoreRecordEntity): Long

    @Query("SELECT * FROM game_score_records ORDER BY completed_at DESC")
    fun observeAllScoreRecords(): Flow<List<GameScoreRecordEntity>>

    @Query("SELECT * FROM game_score_records WHERE track_type = :trackType ORDER BY completed_at DESC")
    fun observeScoreRecordsForTrack(trackType: MemorizationTrack): Flow<List<GameScoreRecordEntity>>

    @Query("SELECT * FROM game_score_records ORDER BY record_id ASC")
    suspend fun getAllScoreRecords(): List<GameScoreRecordEntity>

    @Query("DELETE FROM game_score_records")
    suspend fun clearAll()
}

@Dao
interface SpeedBlitzDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpeedBlitzRecord(record: SpeedBlitzRecordEntity): Long

    @Query("SELECT * FROM speed_blitz_records ORDER BY timestamp DESC")
    fun observeAllSpeedBlitzRecords(): Flow<List<SpeedBlitzRecordEntity>>

    @Query("SELECT * FROM speed_blitz_records WHERE track_type = :trackType ORDER BY timestamp DESC")
    fun observeSpeedBlitzRecordsForTrack(trackType: MemorizationTrack): Flow<List<SpeedBlitzRecordEntity>>

    @Query("SELECT MAX(names_count) FROM speed_blitz_records WHERE track_type = :trackType")
    suspend fun getHighestNamesCountForTrack(trackType: MemorizationTrack): Int?

    @Query("DELETE FROM speed_blitz_records")
    suspend fun clearAll()
}
