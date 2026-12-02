package com.example.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioFeedbackManager
import com.example.data.db.AssessmentMode
import com.example.data.db.GameCategory
import com.example.data.db.GameDifficulty
import com.example.data.db.GameScoreRecordEntity
import com.example.data.db.MemorizationTrack
import com.example.data.db.RecallState
import com.example.data.db.RecognitionOutcome
import com.example.data.db.SpeedBlitzRecordEntity
import com.example.data.model.AsmaName
import com.example.data.preferences.UserSettings
import com.example.data.preferences.UserSettingsRepository
import com.example.data.repository.AsmaRepository
import com.example.recognition.ArabicSpeechRecognitionManager
import com.example.recognition.NameMatcherEngine
import com.example.recognition.SpeechEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class LevelSpec(
    val category: GameCategory,
    val difficulty: GameDifficulty,
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val startNameId: Int,
    val targetIds: List<Int>,
    val anchorName: AsmaName? = null,
    val requiresFreeAnchorSelection: Boolean = false
)

data class OrbitNodeState(
    val stepIndex: Int,
    val name: AsmaName,
    val state: RecallState = RecallState.GREY,
    val pointsAwarded: Int = 0
)

data class CompletedRoundSummary(
    val record: GameScoreRecordEntity,
    val hasNextLevel: Boolean,
    val nextLevelNumber: Int?,
    val isTimeExpired: Boolean = false,
    val retryLevelSpec: LevelSpec? = null,
    val isSpeedBlitz: Boolean = false,
    val blitzMaxStreak: Int = 0,
    val isNewPersonalBest: Boolean = false,
    val previousBestBlitzNamesCount: Int = 0
)

data class SequentialGameUiState(
    val trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,
    val selectedCategory: GameCategory = GameCategory.SEQUENTIAL_LEVEL,
    val selectedDifficulty: GameDifficulty = GameDifficulty.EASY,
    val activeLevel: LevelSpec? = null,
    val nodes: List<OrbitNodeState> = emptyList(),
    val currentStepIndex: Int = 0,
    val mode: AssessmentMode = AssessmentMode.SPEAK,
    val writeInput: String = "",
    val scorePoints: Int = 0,
    val independentCorrectCount: Int = 0,
    val skippedOrHintedCount: Int = 0,
    val skipsRemaining: Int = 1,
    val hintsRemaining: Int = 0,
    val examRemainingSeconds: Int? = null,
    val isSpeedBlitzActive: Boolean = false,
    val blitzCreditedNames: List<AsmaName> = emptyList(),
    val blitzStreakMultiplier: Int = 0,
    val blitzMaxStreakMultiplier: Int = 0,
    val blitzStreakBatchCount: Int = 0,
    val blitzStreakPopTriggerId: Long = 0L,
    val waitingForEasyPuzzleAnchor: Boolean = false,
    val revealedBannerName: AsmaName? = null,
    val statusFeedback: String? = null,
    val isUncertainPulse: Boolean = false,
    val micErrorCaption: String? = null,
    val completedSummary: CompletedRoundSummary? = null
)

data class ScoreboardUiState(
    val totalCumulativeScore: Int = 0,
    val highestExamScore: Int = 0,
    val levelsCompletedCount: Int = 0,
    val highestBlitzNamesIn1Min: Int = 0,
    val bestBlitzScoreIn1Min: Int = 0,
    val bestBlitzMaxStreak: Int = 0,
    val recentBlitzRuns: List<SpeedBlitzRecordEntity> = emptyList(),
    val bestScoreByDifficulty: Map<GameDifficulty, Int> = emptyMap(),
    val passedLevelKeys: Set<String> = emptySet(),
    val history: List<GameScoreRecordEntity> = emptyList()
)

class SequentialGameViewModel(
    private val repository: AsmaRepository,
    private val matcherEnginesByTrack: Map<MemorizationTrack, NameMatcherEngine>,
    private val speechManager: ArabicSpeechRecognitionManager,
    private val audioFeedbackManager: AudioFeedbackManager,
    private val settingsRepository: UserSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SequentialGameUiState())
    val uiState: StateFlow<SequentialGameUiState> = _uiState.asStateFlow()

    val isListening: StateFlow<Boolean> = speechManager.isListening
    val rmsLevel: StateFlow<Float> = speechManager.rmsLevel

    val userSettings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    private val _hapticTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val hapticTrigger: SharedFlow<Unit> = _hapticTrigger.asSharedFlow()

    val scoreboardState: StateFlow<ScoreboardUiState> = combine(
        repository.observeAllGameScores(),
        repository.observeAllSpeedBlitzRecords()
    ) { records, blitzRecords ->
        val totalScore = records.sumOf { it.scorePoints }
        val highestExam = records
            .filter { it.category == GameCategory.EXAM_50 }
            .maxOfOrNull { it.scorePoints } ?: 0
        val passedKeys = records
            .filter { it.passed }
            .map { levelKey(it.category, it.difficulty, it.levelNumber) }
            .toSet()
        val bestByDiff = GameDifficulty.entries.associateWith { diff ->
            records.filter { it.difficulty == diff }.maxOfOrNull { it.scorePoints } ?: 0
        }
        val highestBlitzNames = blitzRecords.maxOfOrNull { it.namesCount } ?: 0
        val bestBlitzScore = blitzRecords.maxOfOrNull { it.score } ?: 0
        val bestBlitzStreak = blitzRecords.maxOfOrNull { it.maxStreak } ?: 0

        ScoreboardUiState(
            totalCumulativeScore = totalScore,
            highestExamScore = highestExam,
            levelsCompletedCount = passedKeys.size,
            highestBlitzNamesIn1Min = highestBlitzNames,
            bestBlitzScoreIn1Min = bestBlitzScore,
            bestBlitzMaxStreak = bestBlitzStreak,
            recentBlitzRuns = blitzRecords,
            bestScoreByDifficulty = bestByDiff,
            passedLevelKeys = passedKeys,
            history = records
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ScoreboardUiState()
        )

    private var revealBannerJob: Job? = null
    private var examTimerJob: Job? = null
    private var blitzStreakTimeoutJob: Job? = null
    private var blitzStreakWindowStartMs: Long = 0L
    private var blitzLastStreakAchievedMs: Long = 0L
    private var lastProcessedSignature: String = ""

    init {
        observeSpeechEvents()
    }

    private fun cancelExamTimer() {
        examTimerJob?.cancel()
        examTimerJob = null
    }

    private fun cancelBlitzStreakTimer() {
        blitzStreakTimeoutJob?.cancel()
        blitzStreakTimeoutJob = null
    }

    private fun startFiveMinuteExamCountdown() {
        cancelExamTimer()
        examTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value
                val level = state.activeLevel
                if (level == null || level.category != GameCategory.EXAM_50 || state.completedSummary != null) {
                    break
                }
                val currentRemaining = state.examRemainingSeconds ?: break
                val nextRemaining = (currentRemaining - 1).coerceAtLeast(0)
                _uiState.update { it.copy(examRemainingSeconds = nextRemaining) }
                if (nextRemaining <= 0) {
                    finalizeCurrentLevel(timeExpired = true)
                    break
                }
            }
        }
    }

    private fun startOneMinuteBlitzCountdown() {
        cancelExamTimer()
        examTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value
                val level = state.activeLevel
                if (level == null || level.category != GameCategory.SPEED_BLITZ || state.completedSummary != null) {
                    break
                }
                val currentRemaining = state.examRemainingSeconds ?: break
                val nextRemaining = (currentRemaining - 1).coerceAtLeast(0)
                _uiState.update { it.copy(examRemainingSeconds = nextRemaining) }
                if (nextRemaining <= 0) {
                    finalizeSpeedBlitzRound()
                    break
                }
            }
        }
    }

    private fun currentMatcher(): NameMatcherEngine {
        val track = _uiState.value.trackType
        return matcherEnginesByTrack[track]
            ?: matcherEnginesByTrack.getValue(MemorizationTrack.ALLAH_NAMES)
    }

    fun getNamesForCurrentTrack(): List<AsmaName> =
        repository.getNamesForTrack(_uiState.value.trackType)

    private fun getNamesById(): Map<Int, AsmaName> =
        repository.getNamesByIdForTrack(_uiState.value.trackType)

    fun setTrack(track: MemorizationTrack) {
        if (_uiState.value.trackType != track) {
            cancelExamTimer()
            cancelBlitzStreakTimer()
            speechManager.stopListening()
            _uiState.update {
                SequentialGameUiState(trackType = track)
            }
        }
    }

    fun selectCategory(category: GameCategory) {
        cancelExamTimer()
        cancelBlitzStreakTimer()
        val defaultDiff = when (category) {
            GameCategory.SEQUENTIAL_LEVEL -> GameDifficulty.EASY
            GameCategory.EXAM_50 -> GameDifficulty.EXAM
            GameCategory.PUZZLE_BONUS -> GameDifficulty.EASY
            GameCategory.SPEED_BLITZ -> GameDifficulty.BLITZ_1MIN
        }
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedDifficulty = defaultDiff,
                activeLevel = null,
                isSpeedBlitzActive = false,
                blitzCreditedNames = emptyList(),
                blitzStreakMultiplier = 0,
                blitzMaxStreakMultiplier = 0,
                blitzStreakBatchCount = 0,
                examRemainingSeconds = null,
                completedSummary = null
            )
        }
    }

    fun selectDifficulty(difficulty: GameDifficulty) {
        cancelExamTimer()
        cancelBlitzStreakTimer()
        _uiState.update {
            it.copy(
                selectedDifficulty = difficulty,
                activeLevel = null,
                isSpeedBlitzActive = false,
                blitzCreditedNames = emptyList(),
                examRemainingSeconds = null,
                completedSummary = null
            )
        }
    }

    /**
     * Circular 99 -> 1 Wrap-Around Rule:
     * After #99 As-Sabur (or #114 An-Nas in Surah track), wraps seamlessly back to #1.
     */
    fun wrapNameId(rawId: Int, totalCount: Int = _uiState.value.trackType.totalCount): Int {
        return ((rawId - 1) % totalCount + totalCount) % totalCount + 1
    }

    fun buildSequentialLevels(difficulty: GameDifficulty): List<LevelSpec> {
        val totalCount = _uiState.value.trackType.totalCount
        val namesById = getNamesById()
        val seqLen = difficulty.sequenceLength
        val levelCount = difficulty.totalLevels

        return (1..levelCount).map { levelNum ->
            val startId = when (difficulty) {
                GameDifficulty.EASY -> (levelNum - 1) * 5 + 1 // Level 1: 1..5, ..., Level 20: 96..99 + 1
                GameDifficulty.MEDIUM -> {
                    if (levelNum <= 10) (levelNum - 1) * 10 + 1 else 2
                }
                GameDifficulty.HARD -> {
                    if (levelNum <= 5) (levelNum - 1) * 20 + 1 else 2
                }
                GameDifficulty.VERY_HARD -> (levelNum - 1) * 33 + 1
                GameDifficulty.EXAM -> when (levelNum) {
                    1 -> 1
                    2 -> 51
                    else -> 25
                }
                GameDifficulty.BLITZ_1MIN -> 1
            }
            val wrappedStart = wrapNameId(startId, totalCount)
            val targets = (0 until seqLen).map { offset ->
                wrapNameId(wrappedStart + offset, totalCount)
            }
            val firstName = namesById[targets.first()]?.transliteration ?: "#${targets.first()}"
            val lastName = namesById[targets.last()]?.transliteration ?: "#${targets.last()}"
            val rangeLabel = if (targets.last() < targets.first()) {
                "#${targets.first()}–#$totalCount + #1..#${targets.last()}"
            } else {
                "#${targets.first()}–#${targets.last()}"
            }
            LevelSpec(
                category = if (difficulty == GameDifficulty.EXAM) GameCategory.EXAM_50 else GameCategory.SEQUENTIAL_LEVEL,
                difficulty = difficulty,
                levelNumber = levelNum,
                title = if (difficulty == GameDifficulty.EXAM) "Exam $levelNum ($rangeLabel)" else "Level $levelNum ($rangeLabel)",
                subtitle = "$firstName → $lastName ($seqLen in strict order)",
                startNameId = wrappedStart,
                targetIds = targets
            )
        }
    }

    fun startSequentialOrExamLevel(levelSpec: LevelSpec) {
        val namesById = getNamesById()
        val totalCount = _uiState.value.trackType.totalCount
        val actualSpec = if (levelSpec.category == GameCategory.EXAM_50 && levelSpec.levelNumber == 3) {
            val randStart = Random.nextInt(1, totalCount + 1)
            val targets = (0 until 50).map { wrapNameId(randStart + it, totalCount) }
            val first = namesById[targets.first()]?.transliteration ?: "#${targets.first()}"
            val last = namesById[targets.last()]?.transliteration ?: "#${targets.last()}"
            levelSpec.copy(
                title = "Exam 3 (Random Start #$randStart)",
                subtitle = "$first → $last (50 in strict order)",
                startNameId = randStart,
                targetIds = targets
            )
        } else {
            levelSpec
        }

        val orbitNodes = actualSpec.targetIds.mapIndexedNotNull { idx, id ->
            val name = namesById[id] ?: return@mapIndexedNotNull null
            OrbitNodeState(stepIndex = idx, name = name)
        }

        val isExam = actualSpec.category == GameCategory.EXAM_50
        speechManager.clearRollingBuffer()
        _uiState.update {
            it.copy(
                activeLevel = actualSpec,
                nodes = orbitNodes,
                currentStepIndex = 0,
                writeInput = "",
                scorePoints = 0,
                independentCorrectCount = 0,
                skippedOrHintedCount = 0,
                skipsRemaining = actualSpec.difficulty.skipAllowance,
                hintsRemaining = 0,
                examRemainingSeconds = if (isExam) EXAM_DURATION_SECONDS else null,
                waitingForEasyPuzzleAnchor = false,
                revealedBannerName = null,
                statusFeedback = if (isExam) {
                    "05:00 Exam started! Recite or write all 50 in exact order starting from #${orbitNodes.firstOrNull()?.name?.nameId ?: 1}"
                } else {
                    "Recite or write #${orbitNodes.firstOrNull()?.name?.nameId ?: 1} to begin in order"
                },
                completedSummary = null
            )
        }

        if (isExam) {
            startFiveMinuteExamCountdown()
        } else {
            cancelExamTimer()
        }
    }

    fun startPuzzleRound(difficulty: GameDifficulty, chosenAnchorNameId: Int? = null) {
        cancelExamTimer()
        val namesById = getNamesById()
        val totalCount = _uiState.value.trackType.totalCount

        if (difficulty == GameDifficulty.EASY && chosenAnchorNameId == null) {
            // Easy Puzzle allows the user to pick or speak ANY Name first to anchor the sequence,
            // then recall the next 5 consecutive Names in order!
            val placeholderSpec = LevelSpec(
                category = GameCategory.PUZZLE_BONUS,
                difficulty = GameDifficulty.EASY,
                levelNumber = 1,
                title = "Puzzle · Easy (Start Anywhere → Next 5)",
                subtitle = "Speak, write, or tap any starting Name to anchor your 5-Name chain",
                startNameId = 1,
                targetIds = emptyList(),
                requiresFreeAnchorSelection = true
            )
            speechManager.clearRollingBuffer()
            _uiState.update {
                it.copy(
                    selectedCategory = GameCategory.PUZZLE_BONUS,
                    selectedDifficulty = GameDifficulty.EASY,
                    activeLevel = placeholderSpec,
                    nodes = emptyList(),
                    currentStepIndex = 0,
                    writeInput = "",
                    scorePoints = 0,
                    independentCorrectCount = 0,
                    skippedOrHintedCount = 0,
                    skipsRemaining = 0,
                    hintsRemaining = 0,
                    examRemainingSeconds = null,
                    waitingForEasyPuzzleAnchor = true,
                    revealedBannerName = null,
                    statusFeedback = "Speak, write, or select any starting Name (#1–#$totalCount) to anchor your 5-Name sequence!",
                    completedSummary = null
                )
            }
            return
        }

        val anchorId = chosenAnchorNameId ?: Random.nextInt(1, totalCount + 1)
        val anchorName = namesById[anchorId] ?: namesById[1]!!
        val seqLen = difficulty.sequenceLength
        val targets = (1..seqLen).map { offset ->
            wrapNameId(anchorId + offset, totalCount)
        }
        val orbitNodes = targets.mapIndexedNotNull { idx, id ->
            val name = namesById[id] ?: return@mapIndexedNotNull null
            OrbitNodeState(stepIndex = idx, name = name)
        }

        val spec = LevelSpec(
            category = GameCategory.PUZZLE_BONUS,
            difficulty = difficulty,
            levelNumber = anchorId,
            title = "Puzzle · ${difficulty.label} (Anchor #${anchorName.nameId})",
            subtitle = "After ${anchorName.transliteration} → Recall next $seqLen Names in order",
            startNameId = targets.first(),
            targetIds = targets,
            anchorName = anchorName
        )

        speechManager.clearRollingBuffer()
        _uiState.update {
            it.copy(
                selectedCategory = GameCategory.PUZZLE_BONUS,
                selectedDifficulty = difficulty,
                activeLevel = spec,
                nodes = orbitNodes,
                currentStepIndex = 0,
                writeInput = "",
                scorePoints = 0,
                independentCorrectCount = 0,
                skippedOrHintedCount = 0,
                skipsRemaining = 0,
                hintsRemaining = difficulty.hintAllowance,
                examRemainingSeconds = null,
                waitingForEasyPuzzleAnchor = false,
                revealedBannerName = null,
                statusFeedback = "Anchor: #${anchorName.nameId} ${anchorName.transliteration}. Now recall the next $seqLen Names in order!",
                completedSummary = null
            )
        }
    }

    fun startSpeedBlitzRound() {
        cancelExamTimer()
        cancelBlitzStreakTimer()
        blitzStreakWindowStartMs = 0L
        blitzLastStreakAchievedMs = 0L

        val track = _uiState.value.trackType
        val blitzSpec = LevelSpec(
            category = GameCategory.SPEED_BLITZ,
            difficulty = GameDifficulty.BLITZ_1MIN,
            levelNumber = 1,
            title = "1-Minute Speed Blitz (${track.shortTitle})",
            subtitle = "01:00 Rapid Recall · Free Order · +10 pts/Name · 30s 5-Name Streak",
            startNameId = 1,
            targetIds = emptyList()
        )

        speechManager.clearRollingBuffer()
        _uiState.update {
            it.copy(
                selectedCategory = GameCategory.SPEED_BLITZ,
                selectedDifficulty = GameDifficulty.BLITZ_1MIN,
                activeLevel = blitzSpec,
                nodes = emptyList(),
                currentStepIndex = 0,
                writeInput = "",
                scorePoints = 0,
                independentCorrectCount = 0,
                skippedOrHintedCount = 0,
                skipsRemaining = 0,
                hintsRemaining = 0,
                examRemainingSeconds = SPEED_BLITZ_DURATION_SECONDS,
                isSpeedBlitzActive = true,
                blitzCreditedNames = emptyList(),
                blitzStreakMultiplier = 0,
                blitzMaxStreakMultiplier = 0,
                blitzStreakBatchCount = 0,
                blitzStreakPopTriggerId = 0L,
                waitingForEasyPuzzleAnchor = false,
                revealedBannerName = null,
                statusFeedback = "01:00 Speed Blitz started! Speak or type as many ${track.shortTitle} as you can in any order!",
                completedSummary = null
            )
        }
        startOneMinuteBlitzCountdown()
    }

    fun exitActiveLevel() {
        cancelExamTimer()
        cancelBlitzStreakTimer()
        speechManager.stopListening()
        audioFeedbackManager.stopPronunciation()
        _uiState.update {
            it.copy(
                activeLevel = null,
                nodes = emptyList(),
                isSpeedBlitzActive = false,
                blitzCreditedNames = emptyList(),
                blitzStreakMultiplier = 0,
                blitzMaxStreakMultiplier = 0,
                blitzStreakBatchCount = 0,
                examRemainingSeconds = null,
                waitingForEasyPuzzleAnchor = false,
                revealedBannerName = null,
                completedSummary = null
            )
        }
    }

    fun setMode(mode: AssessmentMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                micErrorCaption = if (mode == AssessmentMode.WRITE) null else it.micErrorCaption
            )
        }
        if (mode == AssessmentMode.WRITE) {
            speechManager.stopListening()
        }
    }

    fun toggleListening(hasMicPermission: Boolean) {
        if (!hasMicPermission) return
        if (speechManager.isListening.value && _uiState.value.micErrorCaption == null) {
            speechManager.stopListening()
        } else {
            _uiState.update { it.copy(micErrorCaption = null) }
            speechManager.startListening()
        }
    }

    fun startListeningIfEligible(hasMicPermission: Boolean) {
        if (
            hasMicPermission &&
            _uiState.value.activeLevel != null &&
            _uiState.value.completedSummary == null &&
            _uiState.value.mode == AssessmentMode.SPEAK &&
            !speechManager.isListening.value &&
            _uiState.value.micErrorCaption == null
        ) {
            speechManager.startListening()
        }
    }

    fun pauseListening() {
        cancelExamTimer()
        speechManager.stopListening()
    }

    fun onWriteInputChanged(value: String) {
        _uiState.update { it.copy(writeInput = value) }
        val trimmed = value.trim()
        if (trimmed.length >= 2) {
            val state = _uiState.value
            if (state.isSpeedBlitzActive) {
                val matcher = currentMatcher()
                val creditedIds = state.blitzCreditedNames.map { it.nameId }.toSet()
                val results = matcher.evaluateUtterance(trimmed, creditedIds)
                val strong = results.filter {
                    it.outcome == RecognitionOutcome.STRONG_MATCH &&
                        it.matchedName != null &&
                        it.matchedName.nameId !in creditedIds
                }
                if (strong.isNotEmpty() &&
                    strong.all {
                        it.confidence >= 0.90f &&
                            !matcher.isPrefixOfAnotherUncreditedName(trimmed, it.matchedName!!.nameId, creditedIds)
                    }
                ) {
                    strong.forEach { creditSpeedBlitzName(it.matchedName!!) }
                }
                return
            }
            if (state.waitingForEasyPuzzleAnchor) {
                val res = currentMatcher().matchSingleSegment(trimmed)
                if (res.outcome == RecognitionOutcome.STRONG_MATCH &&
                    res.matchedName != null &&
                    res.confidence >= 0.94f &&
                    !currentMatcher().isPrefixOfAnotherUncreditedName(trimmed, res.matchedName.nameId)
                ) {
                    startPuzzleRound(GameDifficulty.EASY, res.matchedName.nameId)
                }
                return
            }
            val currentNode = state.nodes.getOrNull(state.currentStepIndex) ?: return
            if (currentMatcher().matchesTargetName(trimmed, currentNode.name.nameId)) {
                creditCurrentTargetIndependently()
            }
        }
    }

    fun submitWriteInput() {
        val raw = _uiState.value.writeInput.trim()
        if (raw.isEmpty()) return
        val state = _uiState.value

        if (state.isSpeedBlitzActive) {
            val matcher = currentMatcher()
            val creditedIds = state.blitzCreditedNames.map { it.nameId }.toSet()
            val results = matcher.evaluateUtterance(raw, creditedIds)
            var anyCredited = false
            for (res in results) {
                if (res.outcome == RecognitionOutcome.STRONG_MATCH && res.matchedName != null) {
                    if (res.matchedName.nameId !in creditedIds) {
                        creditSpeedBlitzName(res.matchedName)
                        anyCredited = true
                    }
                }
            }
            if (!anyCredited) {
                _uiState.update {
                    it.copy(
                        writeInput = "",
                        statusFeedback = "No new uncredited Name matched '$raw'. Keep going!",
                        isUncertainPulse = true
                    )
                }
            }
            return
        }

        if (state.waitingForEasyPuzzleAnchor) {
            val qNum = raw.removePrefix("#").toIntOrNull()
            if (qNum != null && qNum in 1..state.trackType.totalCount) {
                startPuzzleRound(GameDifficulty.EASY, qNum)
                return
            }
            val res = currentMatcher().matchSingleSegment(raw)
            if (res.outcome == RecognitionOutcome.STRONG_MATCH && res.matchedName != null) {
                startPuzzleRound(GameDifficulty.EASY, res.matchedName.nameId)
            } else {
                _uiState.update {
                    it.copy(
                        statusFeedback = "Could not match starting Name. Try speaking/typing any Name or number #1–#${state.trackType.totalCount}.",
                        isUncertainPulse = true
                    )
                }
            }
            return
        }

        val currentNode = state.nodes.getOrNull(state.currentStepIndex) ?: return
        if (currentMatcher().matchesTargetName(raw, currentNode.name.nameId)) {
            creditCurrentTargetIndependently()
        } else {
            val matchedAny = currentMatcher().matchSingleSegment(raw)
            val feedback = if (matchedAny.outcome == RecognitionOutcome.STRONG_MATCH && matchedAny.matchedName != null) {
                "Out of order: you entered #${matchedAny.matchedName.nameId} (${matchedAny.matchedName.transliteration}), but Step ${state.currentStepIndex + 1} expects #${currentNode.name.nameId} in sequence."
            } else {
                "Does not match Step ${state.currentStepIndex + 1} (#${currentNode.name.nameId}). Try again or tap the active ring node to reveal (0 pts)."
            }
            _uiState.update {
                it.copy(
                    writeInput = "",
                    statusFeedback = feedback,
                    isUncertainPulse = true
                )
            }
        }
    }

    private fun observeSpeechEvents() {
        viewModelScope.launch {
            speechManager.events.collect { event ->
                when (event) {
                    is SpeechEvent.PartialOrFinalCandidates -> {
                        if (_uiState.value.micErrorCaption != null) {
                            _uiState.update { it.copy(micErrorCaption = null) }
                        }
                        handleSpokenCandidates(event.candidates, event.isFinal)
                    }

                    is SpeechEvent.StartError -> {
                        _uiState.update { it.copy(micErrorCaption = event.message) }
                    }
                }
            }
        }
    }

    private fun handleSpokenCandidates(candidates: List<String>, isFinal: Boolean) {
        val state = _uiState.value
        if (state.activeLevel == null || state.completedSummary != null) return

        val sig = candidates.joinToString("|") { it.trim() }
        if (!isFinal && sig == lastProcessedSignature) return
        lastProcessedSignature = if (!isFinal) sig else ""

        val matcher = currentMatcher()

        // 1-Minute Speed Blitz Free-Order Rapid Capture
        if (state.isSpeedBlitzActive) {
            val dynamicExcluded = state.blitzCreditedNames.map { it.nameId }.toMutableSet()
            val creditedThisTurn = mutableSetOf<Int>()
            for (candidate in candidates) {
                val results = matcher.evaluateUtterance(candidate, dynamicExcluded)
                for (res in results) {
                    if (res.outcome == RecognitionOutcome.STRONG_MATCH && res.matchedName != null) {
                        val nameId = res.matchedName.nameId
                        if (nameId !in dynamicExcluded && creditedThisTurn.add(nameId)) {
                            dynamicExcluded.add(nameId)
                            speechManager.clearRollingBuffer()
                            creditSpeedBlitzName(res.matchedName)
                        }
                    }
                }
                if (creditedThisTurn.isNotEmpty()) break
            }
            return
        }

        // If in Easy Puzzle waiting for user to speak ANY starting anchor Name:
        if (state.waitingForEasyPuzzleAnchor) {
            for (candidate in candidates) {
                val results = matcher.evaluateUtterance(candidate)
                val firstStrong = results.firstOrNull {
                    it.outcome == RecognitionOutcome.STRONG_MATCH && it.matchedName != null
                }
                if (firstStrong?.matchedName != null) {
                    speechManager.clearRollingBuffer()
                    startPuzzleRound(GameDifficulty.EASY, firstStrong.matchedName.nameId)
                    return
                }
            }
            return
        }

        // Check if any candidate matches the current expected sequential target (or multiple consecutive targets in order!)
        var stepIdx = _uiState.value.currentStepIndex
        val nodes = _uiState.value.nodes
        if (stepIdx >= nodes.size) return

        for (candidate in candidates) {
            val expectedNode = _uiState.value.nodes.getOrNull(stepIdx) ?: break
            if (matcher.matchesTargetName(candidate, expectedNode.name.nameId)) {
                speechManager.clearRollingBuffer()
                creditCurrentTargetIndependently()
                stepIdx = _uiState.value.currentStepIndex
                break
            }
        }
    }

    /**
     * Awards +10 points for independently recalling the expected Name in exact canonical order,
     * illuminates its orbiting ring node GREEN, and advances to the next node.
     */
    private fun creditCurrentTargetIndependently() {
        val state = _uiState.value
        val idx = state.currentStepIndex
        val currentNode = state.nodes.getOrNull(idx) ?: return
        if (currentNode.state != RecallState.GREY) return

        val updatedNodes = state.nodes.toMutableList()
        updatedNodes[idx] = currentNode.copy(
            state = RecallState.GREEN,
            pointsAwarded = 10
        )

        val newIndependent = state.independentCorrectCount + 1
        val newScore = newIndependent * 10
        val nextIdx = idx + 1

        if (userSettings.value.hapticsEnabled) {
            _hapticTrigger.tryEmit(Unit)
        }
        audioFeedbackManager.playConfirmationChime()

        _uiState.update {
            it.copy(
                nodes = updatedNodes,
                currentStepIndex = nextIdx.coerceAtMost(updatedNodes.size),
                writeInput = "",
                independentCorrectCount = newIndependent,
                scorePoints = newScore,
                isUncertainPulse = false,
                statusFeedback = "Correct! +10 pts · #${currentNode.name.nameId} ${currentNode.name.transliteration}"
            )
        }

        if (nextIdx >= updatedNodes.size) {
            finalizeCurrentLevel()
        }
    }

    /**
     * Credits a unique Name in 1-Minute Speed Blitz mode (+10 pts) and updates the
     * 30-second 5-Name streak multiplier (`x1`, `x2`, `x3`, ...).
     */
    private fun creditSpeedBlitzName(matchedName: AsmaName) {
        val state = _uiState.value
        if (!state.isSpeedBlitzActive || state.completedSummary != null) return
        if (state.blitzCreditedNames.any { it.nameId == matchedName.nameId }) return

        val updatedCredited = listOf(matchedName) + state.blitzCreditedNames
        val newCount = updatedCredited.size
        val newScore = newCount * 10

        val now = SystemClock.elapsedRealtime()
        val currentBatch = state.blitzStreakBatchCount
        var currentMultiplier = state.blitzStreakMultiplier
        var maxMultiplier = state.blitzMaxStreakMultiplier
        var newBatch: Int
        var popTriggerId = state.blitzStreakPopTriggerId

        if (currentBatch == 0 && currentMultiplier > 0 && blitzLastStreakAchievedMs > 0L &&
            (now - blitzLastStreakAchievedMs) > BLITZ_STREAK_WINDOW_MS
        ) {
            currentMultiplier = 0
        }

        if (currentBatch == 0) {
            blitzStreakWindowStartMs = now
            newBatch = 1
            scheduleBlitzStreakExpiration(BLITZ_STREAK_WINDOW_MS)
        } else {
            val elapsed = now - blitzStreakWindowStartMs
            if (elapsed > BLITZ_STREAK_WINDOW_MS) {
                blitzStreakWindowStartMs = now
                currentMultiplier = 0
                newBatch = 1
                scheduleBlitzStreakExpiration(BLITZ_STREAK_WINDOW_MS)
            } else {
                val nextBatch = currentBatch + 1
                if (nextBatch >= BLITZ_STREAK_BATCH_TARGET) {
                    currentMultiplier += 1
                    maxMultiplier = maxOf(maxMultiplier, currentMultiplier)
                    blitzLastStreakAchievedMs = now
                    blitzStreakWindowStartMs = 0L
                    newBatch = 0
                    popTriggerId = System.nanoTime()
                    scheduleBlitzStreakExpiration(BLITZ_STREAK_WINDOW_MS)
                } else {
                    newBatch = nextBatch
                    val remainingMs = (BLITZ_STREAK_WINDOW_MS - elapsed).coerceAtLeast(1000L)
                    scheduleBlitzStreakExpiration(remainingMs)
                }
            }
        }

        if (userSettings.value.hapticsEnabled) {
            _hapticTrigger.tryEmit(Unit)
        }
        audioFeedbackManager.playConfirmationChime()

        _uiState.update {
            it.copy(
                writeInput = "",
                blitzCreditedNames = updatedCredited,
                independentCorrectCount = newCount,
                scorePoints = newScore,
                blitzStreakMultiplier = currentMultiplier,
                blitzMaxStreakMultiplier = maxMultiplier,
                blitzStreakBatchCount = newBatch,
                blitzStreakPopTriggerId = popTriggerId,
                isUncertainPulse = false,
                statusFeedback = "+10 pts! #${matchedName.nameId} ${matchedName.transliteration} (${matchedName.arabic}) · $newCount recalled"
            )
        }

        if (newCount >= state.trackType.totalCount) {
            finalizeSpeedBlitzRound()
        }
    }

    private fun scheduleBlitzStreakExpiration(timeoutMs: Long) {
        blitzStreakTimeoutJob?.cancel()
        blitzStreakTimeoutJob = viewModelScope.launch {
            delay(timeoutMs)
            _uiState.update {
                it.copy(
                    blitzStreakMultiplier = 0,
                    blitzStreakBatchCount = 0
                )
            }
        }
    }

    /**
     * Tapping an unlit node on the orbiting ring (or using Skip / Hint):
     * Illuminates the current node in AMBER, displays the Name (`Arabic + Transliteration`) so the
     * user learns it, awards 0 points for that Name, and advances to the next Name in sequence.
     */
    fun onOrbitNodeTapped(tappedIndex: Int) {
        val state = _uiState.value
        val activeIdx = state.currentStepIndex
        val tappedNode = state.nodes.getOrNull(tappedIndex) ?: return

        // If user taps an already illuminated node, play its bundled audio and show its banner
        if (tappedNode.state == RecallState.GREEN || tappedNode.state == RecallState.AMBER) {
            audioFeedbackManager.playNamePronunciation(tappedNode.name, state.trackType)
            showTemporaryRevealBanner(tappedNode.name)
            return
        }

        // Tapping the active unlit target node (or any unlit node -> reveals the current target in sequence for 0 pts)
        revealAndAdvanceCurrentTarget(reasonLabel = "Revealed on ring (0 pts)")
    }

    fun useSkipOption() {
        val state = _uiState.value
        if (state.skipsRemaining <= 0) return
        val newSkipsLeft = state.skipsRemaining - 1
        _uiState.update { it.copy(skipsRemaining = newSkipsLeft) }
        revealAndAdvanceCurrentTarget(
            reasonLabel = "Skipped (0 pts)",
            routeToResultsAfterSkip = (state.activeLevel?.category == GameCategory.SEQUENTIAL_LEVEL && newSkipsLeft == 0 && state.nodes.size > 5 && state.independentCorrectCount >= state.activeLevel.difficulty.minPassInOrder)
        )
    }

    fun usePuzzleHint() {
        val state = _uiState.value
        if (state.hintsRemaining <= 0) return
        _uiState.update { it.copy(hintsRemaining = state.hintsRemaining - 1) }
        revealAndAdvanceCurrentTarget(reasonLabel = "Hint used (0 pts)")
    }

    private fun revealAndAdvanceCurrentTarget(
        reasonLabel: String,
        routeToResultsAfterSkip: Boolean = false
    ) {
        val state = _uiState.value
        val idx = state.currentStepIndex
        val currentNode = state.nodes.getOrNull(idx) ?: return

        val updatedNodes = state.nodes.toMutableList()
        updatedNodes[idx] = currentNode.copy(
            state = RecallState.AMBER,
            pointsAwarded = 0
        )

        val newSkippedCount = state.skippedOrHintedCount + 1
        val nextIdx = idx + 1

        audioFeedbackManager.playNamePronunciation(currentNode.name, state.trackType)
        showTemporaryRevealBanner(currentNode.name)

        _uiState.update {
            it.copy(
                nodes = updatedNodes,
                currentStepIndex = nextIdx.coerceAtMost(updatedNodes.size),
                writeInput = "",
                skippedOrHintedCount = newSkippedCount,
                isUncertainPulse = false,
                statusFeedback = "$reasonLabel · #${currentNode.name.nameId} ${currentNode.name.transliteration} (${currentNode.name.arabic})"
            )
        }

        if (nextIdx >= updatedNodes.size || routeToResultsAfterSkip) {
            finalizeCurrentLevel()
        }
    }

    private fun showTemporaryRevealBanner(name: AsmaName) {
        revealBannerJob?.cancel()
        _uiState.update { it.copy(revealedBannerName = name) }
        revealBannerJob = viewModelScope.launch {
            delay(3200L)
            _uiState.update { it.copy(revealedBannerName = null) }
        }
    }

    fun finishLevelEarlyAndScore() {
        if (_uiState.value.isSpeedBlitzActive) {
            finalizeSpeedBlitzRound()
        } else {
            finalizeCurrentLevel(timeExpired = false)
        }
    }

    private fun finalizeSpeedBlitzRound() {
        val state = _uiState.value
        val level = state.activeLevel ?: return
        if (state.completedSummary != null) return

        cancelExamTimer()
        cancelBlitzStreakTimer()
        speechManager.stopListening()

        val namesCount = state.blitzCreditedNames.size
        val scorePoints = namesCount * 10
        val maxStreak = state.blitzMaxStreakMultiplier
        val now = System.currentTimeMillis()
        val totalTrack = state.trackType.totalCount

        val gameRecord = GameScoreRecordEntity(
            trackType = state.trackType,
            category = GameCategory.SPEED_BLITZ,
            difficulty = GameDifficulty.BLITZ_1MIN,
            levelNumber = 1,
            levelTitle = "1-Minute Speed Blitz ($namesCount Names)",
            startNameId = 1,
            totalTargets = totalTrack,
            independentCorrectCount = namesCount,
            skippedOrHintedCount = 0,
            scorePoints = scorePoints,
            maxPossiblePoints = totalTrack * 10,
            accuracyPercent = ((namesCount * 100f) / totalTrack.toFloat()).toInt().coerceIn(0, 100),
            passed = namesCount > 0,
            completedAt = now
        )

        val blitzEntity = SpeedBlitzRecordEntity(
            trackType = state.trackType,
            namesCount = namesCount,
            score = scorePoints,
            maxStreak = maxStreak,
            timestamp = now
        )

        viewModelScope.launch {
            val prevBestNames = repository.getHighestSpeedBlitzNamesCountForTrack(state.trackType)
            val isNewPersonalRecord = namesCount > 0 && namesCount > prevBestNames
            repository.saveSpeedBlitzRecord(blitzEntity)
            val gameRecordId = repository.saveGameScoreRecord(gameRecord)
            settingsRepository.recordDailyPracticeCompleted()

            _uiState.update {
                it.copy(
                    statusFeedback = "01:00 Blitz Complete! $namesCount Names recalled ($scorePoints pts).",
                    completedSummary = CompletedRoundSummary(
                        record = gameRecord.copy(recordId = gameRecordId),
                        hasNextLevel = false,
                        nextLevelNumber = null,
                        isTimeExpired = false,
                        retryLevelSpec = level,
                        isSpeedBlitz = true,
                        blitzMaxStreak = maxStreak,
                        isNewPersonalBest = isNewPersonalRecord,
                        previousBestBlitzNamesCount = prevBestNames
                    )
                )
            }
        }
    }

    private fun finalizeCurrentLevel(timeExpired: Boolean = false) {
        val state = _uiState.value
        val level = state.activeLevel ?: return
        if (state.completedSummary != null) return

        cancelExamTimer()
        speechManager.stopListening()

        val totalTargets = state.nodes.size.coerceAtLeast(1)
        val independentCorrect = state.nodes.count { it.state == RecallState.GREEN }
        val skippedOrMissed = totalTargets - independentCorrect
        val scorePoints = independentCorrect * 10
        val maxPoints = totalTargets * 10
        val accuracy = ((independentCorrect * 100f) / totalTargets.toFloat()).toInt().coerceIn(0, 100)
        val minRequired = minOf(level.difficulty.minPassInOrder, totalTargets)
        val passed = if (level.category == GameCategory.EXAM_50) {
            !timeExpired && independentCorrect >= totalTargets
        } else {
            !timeExpired && independentCorrect >= minRequired
        }
        val effectiveTitle = if (timeExpired && level.category == GameCategory.EXAM_50) {
            "${level.title} · Time Expired"
        } else {
            level.title
        }

        val record = GameScoreRecordEntity(
            trackType = state.trackType,
            category = level.category,
            difficulty = level.difficulty,
            levelNumber = level.levelNumber,
            levelTitle = effectiveTitle,
            startNameId = level.startNameId,
            totalTargets = totalTargets,
            independentCorrectCount = independentCorrect,
            skippedOrHintedCount = skippedOrMissed,
            scorePoints = scorePoints,
            maxPossiblePoints = maxPoints,
            accuracyPercent = accuracy,
            passed = passed,
            completedAt = System.currentTimeMillis()
        )

        val hasNext = level.category != GameCategory.PUZZLE_BONUS &&
            level.levelNumber < level.difficulty.totalLevels
        val nextNum = if (hasNext) level.levelNumber + 1 else null

        viewModelScope.launch {
            val id = repository.saveGameScoreRecord(record)
            settingsRepository.recordDailyPracticeCompleted()
            _uiState.update {
                it.copy(
                    statusFeedback = if (timeExpired) "Time Expired (00:00) — Exam incomplete. Score saved." else it.statusFeedback,
                    completedSummary = CompletedRoundSummary(
                        record = record.copy(recordId = id),
                        hasNextLevel = hasNext,
                        nextLevelNumber = nextNum,
                        isTimeExpired = timeExpired,
                        retryLevelSpec = level
                    )
                )
            }
        }
    }

    fun retryCurrentLevel() {
        val state = _uiState.value
        val spec = state.completedSummary?.retryLevelSpec ?: state.activeLevel ?: return
        when (spec.category) {
            GameCategory.PUZZLE_BONUS -> startPuzzleRound(spec.difficulty, null)
            GameCategory.SPEED_BLITZ -> startSpeedBlitzRound()
            else -> startSequentialOrExamLevel(spec)
        }
    }

    fun startNextSequentialLevel() {
        val state = _uiState.value
        val summary = state.completedSummary ?: return
        val nextNum = summary.nextLevelNumber ?: return
        val levels = buildSequentialLevels(state.selectedDifficulty)
        val nextSpec = levels.find { it.levelNumber == nextNum } ?: return
        startSequentialOrExamLevel(nextSpec)
    }

    fun markGameRulesSeen() {
        viewModelScope.launch {
            settingsRepository.setHasSeenGameRules(true)
        }
    }

    override fun onCleared() {
        cancelExamTimer()
        cancelBlitzStreakTimer()
        revealBannerJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val EXAM_DURATION_SECONDS = 300
        const val SPEED_BLITZ_DURATION_SECONDS = 60
        const val BLITZ_STREAK_WINDOW_MS = 30_000L
        const val BLITZ_STREAK_BATCH_TARGET = 5

        fun levelKey(category: GameCategory, difficulty: GameDifficulty, levelNumber: Int): String =
            "${category.name}_${difficulty.name}_$levelNumber"
    }

    class Factory(
        private val repository: AsmaRepository,
        private val matcherEnginesByTrack: Map<MemorizationTrack, NameMatcherEngine>,
        private val speechManager: ArabicSpeechRecognitionManager,
        private val audioFeedbackManager: AudioFeedbackManager,
        private val settingsRepository: UserSettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SequentialGameViewModel(
                repository = repository,
                matcherEnginesByTrack = matcherEnginesByTrack,
                speechManager = speechManager,
                audioFeedbackManager = audioFeedbackManager,
                settingsRepository = settingsRepository
            ) as T
        }
    }
}
