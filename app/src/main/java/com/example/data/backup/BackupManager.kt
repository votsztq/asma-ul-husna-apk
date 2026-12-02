package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.db.AppDatabase
import com.example.data.db.AssessmentMode
import com.example.data.db.AssessmentSessionEntity
import com.example.data.db.MasteryLevel
import com.example.data.db.MemorizationTrack
import com.example.data.db.NameLearningProgressEntity
import com.example.data.db.RecallState
import com.example.data.db.RecognitionAttemptEntity
import com.example.data.db.RecognitionOutcome
import com.example.data.db.SessionNameSnapshotEntity
import com.example.data.db.SessionStatus
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val sessions: List<BackupSession>,
    val snapshots: List<BackupSnapshot>,
    val attempts: List<BackupAttempt>,
    val progress: List<BackupProgress>
)

@JsonClass(generateAdapter = true)
data class BackupSession(
    val sessionId: Long,
    val trackType: String = MemorizationTrack.ALLAH_NAMES.name,
    val startedAt: Long,
    val endedAt: Long?,
    val mode: String,
    val status: String,
    val independentCount: Int,
    val assistedCount: Int,
    val unrecalledCount: Int,
    val maxStreakMultiplier: Int = 0,
    val durationMinutes: Int = 5
)

@JsonClass(generateAdapter = true)
data class BackupSnapshot(
    val snapshotId: Long,
    val sessionId: Long,
    val trackType: String = MemorizationTrack.ALLAH_NAMES.name,
    val nameId: Int,
    val recallState: String,
    val recallOrder: Int?,
    val recalledAt: Long?,
    val hintLevelUsed: Int
)

@JsonClass(generateAdapter = true)
data class BackupAttempt(
    val attemptId: Long,
    val sessionId: Long,
    val rawTranscript: String,
    val matchedNameId: Int?,
    val confidenceScore: Float,
    val outcome: String,
    val timestamp: Long
)

@JsonClass(generateAdapter = true)
data class BackupProgress(
    val trackType: String = MemorizationTrack.ALLAH_NAMES.name,
    val nameId: Int,
    val totalIndependentRecalls: Int,
    val totalAssistedRecalls: Int,
    val lastRecalledAt: Long?,
    val nextReviewDueAt: Long?,
    val masteryLevel: String
)

sealed class BackupResult {
    data class Success(val message: String) : BackupResult()
    data class Error(val message: String) : BackupResult()
}

class BackupManager(
    private val context: Context,
    private val database: AppDatabase
) {
    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    suspend fun exportToUri(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        runCatching {
            val sessions = database.assessmentDao().getAllSessions()
            val snapshots = database.assessmentDao().getAllSnapshots()
            val attempts = database.assessmentDao().getAllAttempts()
            val progress = database.learningProgressDao().getAllProgress()

            val payload = BackupPayload(
                schemaVersion = AppDatabase.SCHEMA_VERSION,
                exportedAt = System.currentTimeMillis(),
                sessions = sessions.map {
                    BackupSession(
                        sessionId = it.sessionId,
                        trackType = it.trackType.name,
                        startedAt = it.startedAt,
                        endedAt = it.endedAt,
                        mode = it.mode.name,
                        status = it.status.name,
                        independentCount = it.independentCount,
                        assistedCount = it.assistedCount,
                        unrecalledCount = it.unrecalledCount,
                        maxStreakMultiplier = it.maxStreakMultiplier,
                        durationMinutes = it.durationMinutes
                    )
                },
                snapshots = snapshots.map {
                    BackupSnapshot(
                        snapshotId = it.snapshotId,
                        sessionId = it.sessionId,
                        trackType = it.trackType.name,
                        nameId = it.nameId,
                        recallState = it.recallState.name,
                        recallOrder = it.recallOrder,
                        recalledAt = it.recalledAt,
                        hintLevelUsed = it.hintLevelUsed
                    )
                },
                attempts = attempts.map {
                    BackupAttempt(
                        attemptId = it.attemptId,
                        sessionId = it.sessionId,
                        rawTranscript = it.rawTranscript,
                        matchedNameId = it.matchedNameId,
                        confidenceScore = it.confidenceScore,
                        outcome = it.outcome.name,
                        timestamp = it.timestamp
                    )
                },
                progress = progress.map {
                    BackupProgress(
                        trackType = it.trackType.name,
                        nameId = it.nameId,
                        totalIndependentRecalls = it.totalIndependentRecalls,
                        totalAssistedRecalls = it.totalAssistedRecalls,
                        lastRecalledAt = it.lastRecalledAt,
                        nextReviewDueAt = it.nextReviewDueAt,
                        masteryLevel = it.masteryLevel.name
                    )
                }
            )

            val json = adapter.toJson(payload)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(json)
            } ?: return@withContext BackupResult.Error("Unable to open destination file for writing.")

            BackupResult.Success("Exported ${sessions.size} session(s).")
        }.getOrElse { error ->
            BackupResult.Error("Backup export failed: ${error.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun importFromUri(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: return@withContext BackupResult.Error("Unable to read selected backup file.")

            val payload = adapter.fromJson(json)
                ?: return@withContext BackupResult.Error("Invalid backup JSON format.")

            if (payload.schemaVersion < 1 || payload.schemaVersion > AppDatabase.SCHEMA_VERSION) {
                return@withContext BackupResult.Error(
                    "Unsupported backup schema version (${payload.schemaVersion}). Expected version ${AppDatabase.SCHEMA_VERSION}."
                )
            }

            val validSessionIds = payload.sessions.map { it.sessionId }.toSet()
            val invalidSnapshot = payload.snapshots.any { it.sessionId !in validSessionIds || it.nameId !in 1..114 }
            if (invalidSnapshot) {
                return@withContext BackupResult.Error("Backup file failed snapshot integrity check.")
            }

            database.withTransaction {
                database.assessmentDao().clearAllSessions()
                database.learningProgressDao().clearAll()

                database.assessmentDao().insertSessions(
                    payload.sessions.map {
                        AssessmentSessionEntity(
                            sessionId = it.sessionId,
                            trackType = runCatching { MemorizationTrack.valueOf(it.trackType) }.getOrDefault(MemorizationTrack.ALLAH_NAMES),
                            startedAt = it.startedAt,
                            endedAt = it.endedAt,
                            mode = runCatching { AssessmentMode.valueOf(it.mode) }.getOrDefault(AssessmentMode.SPEAK),
                            status = runCatching { SessionStatus.valueOf(it.status) }.getOrDefault(SessionStatus.COMPLETED),
                            independentCount = it.independentCount,
                            assistedCount = it.assistedCount,
                            unrecalledCount = it.unrecalledCount,
                            maxStreakMultiplier = it.maxStreakMultiplier,
                            durationMinutes = it.durationMinutes
                        )
                    }
                )
                database.assessmentDao().insertSnapshots(
                    payload.snapshots.map {
                        SessionNameSnapshotEntity(
                            snapshotId = it.snapshotId,
                            sessionId = it.sessionId,
                            trackType = runCatching { MemorizationTrack.valueOf(it.trackType) }.getOrDefault(MemorizationTrack.ALLAH_NAMES),
                            nameId = it.nameId,
                            recallState = runCatching { RecallState.valueOf(it.recallState) }.getOrDefault(RecallState.GREY),
                            recallOrder = it.recallOrder,
                            recalledAt = it.recalledAt,
                            hintLevelUsed = it.hintLevelUsed.coerceIn(0, 4)
                        )
                    }
                )
                database.assessmentDao().insertAttempts(
                    payload.attempts.filter { it.sessionId in validSessionIds }.map {
                        RecognitionAttemptEntity(
                            attemptId = it.attemptId,
                            sessionId = it.sessionId,
                            rawTranscript = it.rawTranscript,
                            matchedNameId = it.matchedNameId,
                            confidenceScore = it.confidenceScore,
                            outcome = runCatching { RecognitionOutcome.valueOf(it.outcome) }.getOrDefault(RecognitionOutcome.NO_MATCH),
                            timestamp = it.timestamp
                        )
                    }
                )
                database.learningProgressDao().insertAll(
                    payload.progress.filter { it.nameId in 1..114 }.map {
                        NameLearningProgressEntity(
                            trackType = runCatching { MemorizationTrack.valueOf(it.trackType) }.getOrDefault(MemorizationTrack.ALLAH_NAMES),
                            nameId = it.nameId,
                            totalIndependentRecalls = it.totalIndependentRecalls,
                            totalAssistedRecalls = it.totalAssistedRecalls,
                            lastRecalledAt = it.lastRecalledAt,
                            nextReviewDueAt = it.nextReviewDueAt,
                            masteryLevel = runCatching { MasteryLevel.valueOf(it.masteryLevel) }.getOrDefault(MasteryLevel.NEW)
                        )
                    }
                )
            }

            BackupResult.Success("Restored ${payload.sessions.size} session(s).")
        }.getOrElse { error ->
            BackupResult.Error("Backup import failed: ${error.localizedMessage ?: "Unknown error"}")
        }
    }
}
