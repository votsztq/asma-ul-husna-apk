package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class MemorizationTrack(
    val totalCount: Int,
    val gridColumns: Int,
    val gridRows: Int,
    val shortTitle: String,
    val fullTitle: String,
    val arabicTitle: String,
    val itemNounSingular: String,
    val itemNounPlural: String,
    val audioFolder: String
) {
    ALLAH_NAMES(
        totalCount = 99,
        gridColumns = 9,
        gridRows = 11,
        shortTitle = "99 Names of Allah",
        fullTitle = "Learn-It",
        arabicTitle = "أَسْمَاءُ اللَّهِ الْحُسْنَىٰ",
        itemNounSingular = "Name of Allah",
        itemNounPlural = "99 Names of Allah",
        audioFolder = "asma_ul_husna"
    ),
    PROPHET_NAMES(
        totalCount = 99,
        gridColumns = 9,
        gridRows = 11,
        shortTitle = "Names of Prophet ﷺ",
        fullTitle = "Asma-un-Nabi ﷺ",
        arabicTitle = "أَسْمَاءُ النَّبِيِّ ﷺ",
        itemNounSingular = "Name of Prophet ﷺ",
        itemNounPlural = "99 Names of Prophet ﷺ",
        audioFolder = "asma_un_nabi"
    ),
    SURAH_NAMES(
        totalCount = 114,
        gridColumns = 6,
        gridRows = 19,
        shortTitle = "114 Surah Names",
        fullTitle = "Asma-us-Suwar",
        arabicTitle = "أَسْمَاءُ سُوَرِ الْقُرْآنِ",
        itemNounSingular = "Surah Name",
        itemNounPlural = "114 Surahs of the Quran",
        audioFolder = "surahs"
    ),
    QURAN_NAMES(
        totalCount = 36,
        gridColumns = 6,
        gridRows = 6,
        shortTitle = "Names of the Quran",
        fullTitle = "Asma al-Qur'an",
        arabicTitle = "أَسْمَاءُ الْقُرْآنِ الْكَرِيمِ",
        itemNounSingular = "Name of the Quran",
        itemNounPlural = "36 Names of the Holy Quran",
        audioFolder = "names_of_quran"
    ),
    PROPHETS_NAMES(
        totalCount = 26,
        gridColumns = 6,
        gridRows = 5,
        shortTitle = "Names of the Prophets",
        fullTitle = "Anbiya",
        arabicTitle = "أَسْمَاءُ الْأَنْبِيَاءِ",
        itemNounSingular = "Prophet",
        itemNounPlural = "26 Names of the Prophets",
        audioFolder = "prophets_names"
    )
}

enum class AssessmentMode { SPEAK, WRITE }

enum class SessionStatus { IN_PROGRESS, COMPLETED }

enum class RecallState { GREY, GREEN, AMBER }

enum class RecognitionOutcome { STRONG_MATCH, UNCERTAIN, DUPLICATE, NO_MATCH }

enum class MasteryLevel { NEW, LEARNING, REVIEW_DUE, MASTERED }

enum class GameCategory(val title: String) {
    SEQUENTIAL_LEVEL("Sequential Levels"),
    EXAM_50("50-Name Exam"),
    PUZZLE_BONUS("Puzzle Bonus Round"),
    SPEED_BLITZ("1-Minute Speed Blitz")
}

enum class GameDifficulty(
    val label: String,
    val sequenceLength: Int,
    val totalLevels: Int,
    val minPassInOrder: Int,
    val skipAllowance: Int,
    val hintAllowance: Int
) {
    EASY(
        label = "Easy",
        sequenceLength = 5,
        totalLevels = 20,
        minPassInOrder = 5,
        skipAllowance = 1,
        hintAllowance = 0
    ),
    MEDIUM(
        label = "Medium",
        sequenceLength = 10,
        totalLevels = 11,
        minPassInOrder = 5,
        skipAllowance = 1,
        hintAllowance = 2
    ),
    HARD(
        label = "Hard",
        sequenceLength = 20,
        totalLevels = 6,
        minPassInOrder = 5,
        skipAllowance = 1,
        hintAllowance = 2
    ),
    VERY_HARD(
        label = "V.Hard",
        sequenceLength = 33,
        totalLevels = 3,
        minPassInOrder = 5,
        skipAllowance = 1,
        hintAllowance = 2
    ),
    EXAM(
        label = "50-Name Exam",
        sequenceLength = 50,
        totalLevels = 3,
        minPassInOrder = 50,
        skipAllowance = 0,
        hintAllowance = 0
    ),
    BLITZ_1MIN(
        label = "1-Min Blitz",
        sequenceLength = 99,
        totalLevels = 1,
        minPassInOrder = 1,
        skipAllowance = 0,
        hintAllowance = 0
    )
}

class RoomTypeConverters {
    @TypeConverter
    fun fromMemorizationTrack(value: MemorizationTrack): String = value.name

    @TypeConverter
    fun toMemorizationTrack(value: String): MemorizationTrack =
        runCatching { MemorizationTrack.valueOf(value) }.getOrDefault(MemorizationTrack.ALLAH_NAMES)

    @TypeConverter
    fun fromGameCategory(value: GameCategory): String = value.name

    @TypeConverter
    fun toGameCategory(value: String): GameCategory =
        runCatching { GameCategory.valueOf(value) }.getOrDefault(GameCategory.SEQUENTIAL_LEVEL)

    @TypeConverter
    fun fromGameDifficulty(value: GameDifficulty): String = value.name

    @TypeConverter
    fun toGameDifficulty(value: String): GameDifficulty =
        runCatching { GameDifficulty.valueOf(value) }.getOrDefault(GameDifficulty.EASY)

    @TypeConverter
    fun fromAssessmentMode(value: AssessmentMode): String = value.name

    @TypeConverter
    fun toAssessmentMode(value: String): AssessmentMode =
        runCatching { AssessmentMode.valueOf(value) }.getOrDefault(AssessmentMode.SPEAK)

    @TypeConverter
    fun fromSessionStatus(value: SessionStatus): String = value.name

    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus =
        runCatching { SessionStatus.valueOf(value) }.getOrDefault(SessionStatus.IN_PROGRESS)

    @TypeConverter
    fun fromRecallState(value: RecallState): String = value.name

    @TypeConverter
    fun toRecallState(value: String): RecallState =
        runCatching { RecallState.valueOf(value) }.getOrDefault(RecallState.GREY)

    @TypeConverter
    fun fromRecognitionOutcome(value: RecognitionOutcome): String = value.name

    @TypeConverter
    fun toRecognitionOutcome(value: String): RecognitionOutcome =
        runCatching { RecognitionOutcome.valueOf(value) }.getOrDefault(RecognitionOutcome.NO_MATCH)

    @TypeConverter
    fun fromMasteryLevel(value: MasteryLevel): String = value.name

    @TypeConverter
    fun toMasteryLevel(value: String): MasteryLevel =
        runCatching { MasteryLevel.valueOf(value) }.getOrDefault(MasteryLevel.NEW)
}

@Entity(
    tableName = "assessment_sessions",
    indices = [
        Index(value = ["status"]),
        Index(value = ["started_at"]),
        Index(value = ["track_type"])
    ]
)
data class AssessmentSessionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "session_id")
    val sessionId: Long = 0L,

    @ColumnInfo(name = "track_type")
    val trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,

    @ColumnInfo(name = "started_at")
    val startedAt: Long,

    @ColumnInfo(name = "ended_at")
    val endedAt: Long? = null,

    @ColumnInfo(name = "mode")
    val mode: AssessmentMode,

    @ColumnInfo(name = "status")
    val status: SessionStatus = SessionStatus.IN_PROGRESS,

    @ColumnInfo(name = "independent_count")
    val independentCount: Int = 0,

    @ColumnInfo(name = "assisted_count")
    val assistedCount: Int = 0,

    @ColumnInfo(name = "unrecalled_count")
    val unrecalledCount: Int = 99,

    @ColumnInfo(name = "max_streak_multiplier")
    val maxStreakMultiplier: Int = 0,

    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int = 5
)

@Entity(
    tableName = "session_name_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = AssessmentSessionEntity::class,
            parentColumns = ["session_id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["session_id", "name_id"], unique = true),
        Index(value = ["session_id"]),
        Index(value = ["track_type"])
    ]
)
data class SessionNameSnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "snapshot_id")
    val snapshotId: Long = 0L,

    @ColumnInfo(name = "session_id")
    val sessionId: Long,

    @ColumnInfo(name = "track_type")
    val trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,

    @ColumnInfo(name = "name_id")
    val nameId: Int,

    @ColumnInfo(name = "recall_state")
    val recallState: RecallState = RecallState.GREY,

    @ColumnInfo(name = "recall_order")
    val recallOrder: Int? = null,

    @ColumnInfo(name = "recalled_at")
    val recalledAt: Long? = null,

    @ColumnInfo(name = "hint_level_used")
    val hintLevelUsed: Int = 0
)

@Entity(
    tableName = "recognition_attempts",
    foreignKeys = [
        ForeignKey(
            entity = AssessmentSessionEntity::class,
            parentColumns = ["session_id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["session_id"]),
        Index(value = ["timestamp"])
    ]
)
data class RecognitionAttemptEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "attempt_id")
    val attemptId: Long = 0L,

    @ColumnInfo(name = "session_id")
    val sessionId: Long,

    @ColumnInfo(name = "raw_transcript")
    val rawTranscript: String,

    @ColumnInfo(name = "matched_name_id")
    val matchedNameId: Int? = null,

    @ColumnInfo(name = "confidence_score")
    val confidenceScore: Float,

    @ColumnInfo(name = "outcome")
    val outcome: RecognitionOutcome,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long
)

@Entity(
    tableName = "name_learning_progress",
    primaryKeys = ["track_type", "name_id"],
    indices = [
        Index(value = ["track_type"])
    ]
)
data class NameLearningProgressEntity(
    @ColumnInfo(name = "track_type")
    val trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,

    @ColumnInfo(name = "name_id")
    val nameId: Int,

    @ColumnInfo(name = "total_independent_recalls")
    val totalIndependentRecalls: Int = 0,

    @ColumnInfo(name = "total_assisted_recalls")
    val totalAssistedRecalls: Int = 0,

    @ColumnInfo(name = "last_recalled_at")
    val lastRecalledAt: Long? = null,

    @ColumnInfo(name = "next_review_due_at")
    val nextReviewDueAt: Long? = null,

    @ColumnInfo(name = "mastery_level")
    val masteryLevel: MasteryLevel = MasteryLevel.NEW
)

@Entity(
    tableName = "game_score_records",
    indices = [
        Index(value = ["track_type"]),
        Index(value = ["category"]),
        Index(value = ["difficulty"]),
        Index(value = ["completed_at"])
    ]
)
data class GameScoreRecordEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "record_id")
    val recordId: Long = 0L,

    @ColumnInfo(name = "track_type")
    val trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,

    @ColumnInfo(name = "category")
    val category: GameCategory,

    @ColumnInfo(name = "difficulty")
    val difficulty: GameDifficulty,

    @ColumnInfo(name = "level_number")
    val levelNumber: Int,

    @ColumnInfo(name = "level_title")
    val levelTitle: String,

    @ColumnInfo(name = "start_name_id")
    val startNameId: Int,

    @ColumnInfo(name = "total_targets")
    val totalTargets: Int,

    @ColumnInfo(name = "independent_correct_count")
    val independentCorrectCount: Int,

    @ColumnInfo(name = "skipped_or_hinted_count")
    val skippedOrHintedCount: Int,

    @ColumnInfo(name = "score_points")
    val scorePoints: Int,

    @ColumnInfo(name = "max_possible_points")
    val maxPossiblePoints: Int,

    @ColumnInfo(name = "accuracy_percent")
    val accuracyPercent: Int,

    @ColumnInfo(name = "passed")
    val passed: Boolean,

    @ColumnInfo(name = "completed_at")
    val completedAt: Long
)

@Entity(
    tableName = "speed_blitz_records",
    indices = [
        Index(value = ["track_type"]),
        Index(value = ["names_count"]),
        Index(value = ["score"]),
        Index(value = ["timestamp"])
    ]
)
data class SpeedBlitzRecordEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "track_type")
    val trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,

    @ColumnInfo(name = "names_count")
    val namesCount: Int,

    @ColumnInfo(name = "score")
    val score: Int,

    @ColumnInfo(name = "max_streak")
    val maxStreak: Int = 0,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long
)
