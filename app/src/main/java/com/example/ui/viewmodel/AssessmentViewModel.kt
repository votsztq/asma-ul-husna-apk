package com.example.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioFeedbackManager
import com.example.data.db.AssessmentMode
import com.example.data.db.AssessmentSessionEntity
import com.example.data.db.MemorizationTrack
import com.example.data.db.RecallState
import com.example.data.db.RecognitionOutcome
import com.example.data.db.SessionNameSnapshotEntity
import com.example.data.model.AsmaName
import com.example.data.preferences.UserSettings
import com.example.data.preferences.UserSettingsRepository
import com.example.data.repository.AsmaRepository
import com.example.recognition.ArabicSpeechRecognitionManager
import com.example.recognition.NameMatcherEngine
import com.example.recognition.SpeechEvent
import com.example.recognition.VoskGrammarRecognizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ParticleBurstEvent(
    val id: Long = System.nanoTime(),
    val matchedName: AsmaName
)

data class HintSheetState(
    val name: AsmaName,
    val hintLevel: Int, // 1 = meaning, 2 = audio, 3 = transliteration, 4 = full reveal
    val isAlreadyRecalledGreen: Boolean = false,
    val recallOrder: Int? = null
)

data class AssessmentUiState(
    val sessionId: Long? = null,
    val trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,
    val totalTrackCount: Int = 99,
    val mode: AssessmentMode = AssessmentMode.SPEAK,
    val durationMinutes: Int = 5,
    val independentCount: Int = 0,
    val assistedCount: Int = 0,
    val unrecalledCount: Int = 99,
    val remainingSeconds: Int = AssessmentViewModel.ASSESSMENT_DURATION_SECONDS,
    val streakMultiplier: Int = 0,
    val maxStreakMultiplier: Int = 0,
    val streakBatchCount: Int = 0,
    val streakPopTriggerId: Long = 0L,
    val alreadyCompletedBannerName: AsmaName? = null,
    val isAutoCompletingFullRecall: Boolean = false,
    val snapshots: List<SessionNameSnapshotEntity> = emptyList(),
    val writeInput: String = "",
    val isUncertainPulse: Boolean = false,
    val micErrorCaption: String? = null,
    val useHighPrecisionOfflineVoice: Boolean = false,
    val activeHintSheet: HintSheetState? = null,
    val isFinishing: Boolean = false
)

class AssessmentViewModel(
    private val repository: AsmaRepository,
    private val matcherEnginesByTrack: Map<MemorizationTrack, NameMatcherEngine>,
    private val speechManager: ArabicSpeechRecognitionManager,
    private val audioFeedbackManager: AudioFeedbackManager,
    private val settingsRepository: UserSettingsRepository,
    private val voskRecognizer: VoskGrammarRecognizer? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssessmentUiState())
    val uiState: StateFlow<AssessmentUiState> = _uiState.asStateFlow()

    val isListening: StateFlow<Boolean> = speechManager.isListening
    val rmsLevel: StateFlow<Float> = speechManager.rmsLevel
    val playingNameId: StateFlow<Int?> = audioFeedbackManager.playingNameId

    val userSettings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    private val _particleEvents = MutableSharedFlow<ParticleBurstEvent>(extraBufferCapacity = 16)
    val particleEvents: SharedFlow<ParticleBurstEvent> = _particleEvents.asSharedFlow()

    private val _hapticTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val hapticTrigger: SharedFlow<Unit> = _hapticTrigger.asSharedFlow()

    private val _autoCompletedSessionEvent = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val autoCompletedSessionEvent: SharedFlow<Long> = _autoCompletedSessionEvent.asSharedFlow()

    private var sessionObserverJob: Job? = null
    private var snapshotObserverJob: Job? = null
    private var uncertainResetJob: Job? = null
    private var alreadyCompletedBannerJob: Job? = null
    private var countdownTimerJob: Job? = null
    private var streakWindowTimeoutJob: Job? = null
    private var autoCompleteJob: Job? = null
    private var streakWindowStartTimeMs: Long = 0L
    private var lastStreakAchievedTimeMs: Long = 0L
    private var lastDuplicateNameId: Int = -1
    private var lastDuplicateNotifiedAtMs: Long = 0L
    private var lastProcessedPartial: String = ""

    init {
        observeSpeechEvents()
    }

    private fun currentMatcher(): NameMatcherEngine {
        val track = _uiState.value.trackType
        return matcherEnginesByTrack[track]
            ?: matcherEnginesByTrack.getValue(MemorizationTrack.ALLAH_NAMES)
    }

    private fun observeSpeechEvents() {
        viewModelScope.launch {
            speechManager.events.collect { event ->
                when (event) {
                    is SpeechEvent.PartialOrFinalCandidates -> {
                        if (_uiState.value.micErrorCaption != null) {
                            _uiState.update { it.copy(micErrorCaption = null) }
                        }
                        handleArabicCandidates(event.candidates, event.isFinal)
                    }

                    is SpeechEvent.StartError -> {
                        _uiState.update { it.copy(micErrorCaption = event.message) }
                    }
                }
            }
        }
        voskRecognizer?.let { vosk ->
            viewModelScope.launch {
                vosk.events.collect { event ->
                    when (event) {
                        is SpeechEvent.PartialOrFinalCandidates -> {
                            if (_uiState.value.micErrorCaption != null) {
                                _uiState.update { it.copy(micErrorCaption = null) }
                            }
                            handleArabicCandidates(event.candidates, event.isFinal)
                        }

                        is SpeechEvent.StartError -> {
                            _uiState.update {
                                it.copy(
                                    micErrorCaption = event.message,
                                    useHighPrecisionOfflineVoice = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun startOrResumeAssessment(
        track: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,
        initialMode: AssessmentMode = AssessmentMode.SPEAK,
        durationMinutes: Int = 5
    ) {
        val safeMinutes = if (durationMinutes == 10) 10 else 5
        viewModelScope.launch {
            val sessionId = repository.startOrResumeSession(
                track = track,
                mode = initialMode,
                durationMinutes = safeMinutes
            )
            attachSessionObservers(sessionId, track, safeMinutes)
        }
    }

    private fun attachSessionObservers(
        sessionId: Long,
        track: MemorizationTrack,
        requestedDurationMinutes: Int = 5
    ) {
        val targetDurationSeconds = requestedDurationMinutes * 60
        val isSameSession = _uiState.value.sessionId == sessionId &&
            _uiState.value.trackType == track
        if (isSameSession && sessionObserverJob?.isActive == true) {
            if (_uiState.value.durationMinutes != requestedDurationMinutes) {
                _uiState.update {
                    it.copy(
                        durationMinutes = requestedDurationMinutes,
                        remainingSeconds = targetDurationSeconds
                    )
                }
            }
            startCountdownTimer()
            return
        }

        if (!isSameSession) {
            streakWindowStartTimeMs = 0L
            lastStreakAchievedTimeMs = 0L
            lastDuplicateNameId = -1
            lastDuplicateNotifiedAtMs = 0L
            streakWindowTimeoutJob?.cancel()
            alreadyCompletedBannerJob?.cancel()
            autoCompleteJob?.cancel()
        }

        _uiState.update {
            it.copy(
                sessionId = sessionId,
                trackType = track,
                totalTrackCount = track.totalCount,
                durationMinutes = requestedDurationMinutes,
                remainingSeconds = if (
                    isSameSession &&
                    it.durationMinutes == requestedDurationMinutes &&
                    it.remainingSeconds in 1..targetDurationSeconds
                ) {
                    it.remainingSeconds
                } else {
                    targetDurationSeconds
                },
                streakMultiplier = if (isSameSession) it.streakMultiplier else 0,
                maxStreakMultiplier = if (isSameSession) it.maxStreakMultiplier else 0,
                streakBatchCount = if (isSameSession) it.streakBatchCount else 0,
                alreadyCompletedBannerName = null,
                isAutoCompletingFullRecall = false,
                isFinishing = false,
                micErrorCaption = null
            )
        }

        startCountdownTimer()

        sessionObserverJob?.cancel()
        sessionObserverJob = viewModelScope.launch {
            repository.observeSessionById(sessionId).collect { session: AssessmentSessionEntity? ->
                if (session != null) {
                    _uiState.update {
                        it.copy(
                            trackType = session.trackType,
                            totalTrackCount = session.trackType.totalCount,
                            mode = session.mode,
                            durationMinutes = session.durationMinutes,
                            independentCount = session.independentCount,
                            assistedCount = session.assistedCount,
                            unrecalledCount = session.unrecalledCount,
                            maxStreakMultiplier = maxOf(it.maxStreakMultiplier, session.maxStreakMultiplier)
                        )
                    }
                    checkAndTriggerFullRecallAutoCompletion(session)
                }
            }
        }

        snapshotObserverJob?.cancel()
        snapshotObserverJob = viewModelScope.launch {
            repository.observeSnapshotsForSession(sessionId).collect { snapshots ->
                _uiState.update { state ->
                    val updatedHint = state.activeHintSheet?.let { sheet ->
                        val snap = snapshots.find { it.nameId == sheet.name.nameId }
                        if (snap != null) {
                            sheet.copy(
                                hintLevel = maxOf(sheet.hintLevel, snap.hintLevelUsed),
                                isAlreadyRecalledGreen = snap.recallState == RecallState.GREEN,
                                recallOrder = snap.recallOrder
                            )
                        } else sheet
                    }
                    state.copy(
                        snapshots = snapshots,
                        activeHintSheet = updatedHint
                    )
                }
            }
        }
    }

    private fun startCountdownTimer() {
        if (countdownTimerJob?.isActive == true) return
        countdownTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value
                if (state.sessionId == null || state.isFinishing || state.isAutoCompletingFullRecall) {
                    break
                }
                val nextSec = (state.remainingSeconds - 1).coerceAtLeast(0)
                _uiState.update { it.copy(remainingSeconds = nextSec) }
                if (nextSec <= 0) {
                    autoFinishSessionOnTimerOrFullRecall(delayBeforeFinishMs = 0L)
                    break
                }
            }
        }
    }

    private fun cancelCountdownTimer() {
        countdownTimerJob?.cancel()
        countdownTimerJob = null
    }

    /**
     * Automatic Assessment Completion on 100% Recall:
     * When recalledCount == totalCount (e.g., 99 / 99 or 114 / 114 or 36 / 36):
     * 1. Immediately stops microphone/listening.
     * 2. Emits celebratory haptic pulse & displays "X / X Completed!" highlight.
     * 3. After a 900ms beat so the final particle/streak lands, finalizes the session in Room SQLite
     *    and navigates to the Session Summary / Recall Map screen.
     */
    private fun checkAndTriggerFullRecallAutoCompletion(session: AssessmentSessionEntity) {
        val state = _uiState.value
        if (state.isFinishing || state.isAutoCompletingFullRecall) return
        val total = session.trackType.totalCount
        val totalRecalled = session.independentCount + session.assistedCount
        if (total > 0 && (session.independentCount >= total || totalRecalled >= total || session.unrecalledCount == 0)) {
            _uiState.update { it.copy(isAutoCompletingFullRecall = true, activeHintSheet = null) }
            cancelCountdownTimer()
            speechManager.stopListening()
            audioFeedbackManager.playConfirmationChime()
            if (userSettings.value.hapticsEnabled) {
                _hapticTrigger.tryEmit(Unit)
            }
            autoFinishSessionOnTimerOrFullRecall(delayBeforeFinishMs = 900L)
        }
    }

    private fun autoFinishSessionOnTimerOrFullRecall(delayBeforeFinishMs: Long) {
        if (autoCompleteJob?.isActive == true) return
        autoCompleteJob = viewModelScope.launch {
            cancelCountdownTimer()
            speechManager.stopListening()
            audioFeedbackManager.stopPronunciation()
            if (delayBeforeFinishMs > 0L) {
                delay(delayBeforeFinishMs)
            }
            val sessionId = _uiState.value.sessionId ?: return@launch
            if (_uiState.value.isFinishing) return@launch
            val maxStreak = _uiState.value.maxStreakMultiplier
            _uiState.update { it.copy(isFinishing = true, activeHintSheet = null) }

            val completed = repository.completeSession(
                sessionId = sessionId,
                maxStreakMultiplier = maxStreak
            )
            settingsRepository.recordDailyPracticeCompleted()
            sessionObserverJob?.cancel()
            snapshotObserverJob?.cancel()
            streakWindowTimeoutJob?.cancel()
            _uiState.value = AssessmentUiState()
            if (completed != null) {
                _autoCompletedSessionEvent.tryEmit(completed.sessionId)
            }
        }
    }

    fun setMode(mode: AssessmentMode) {
        val sessionId = _uiState.value.sessionId
        _uiState.update {
            it.copy(
                mode = mode,
                micErrorCaption = if (mode == AssessmentMode.WRITE) null else it.micErrorCaption
            )
        }
        if (mode == AssessmentMode.WRITE) {
            speechManager.stopListening()
        }
        if (sessionId != null) {
            viewModelScope.launch {
                repository.updateActiveSessionMode(sessionId, mode)
            }
        }
    }

    fun toggleHighPrecisionOfflineVoice(hasMicPermission: Boolean) {
        val nextEnabled = !_uiState.value.useHighPrecisionOfflineVoice
        speechManager.stopListening()
        voskRecognizer?.stopListening()

        if (nextEnabled) {
            if (voskRecognizer != null && voskRecognizer.isModelAvailable()) {
                _uiState.update {
                    it.copy(
                        useHighPrecisionOfflineVoice = true,
                        micErrorCaption = null
                    )
                }
                if (hasMicPermission) {
                    voskRecognizer.startListening(unrecalledPhrasesForGrammar())
                }
            } else {
                _uiState.update {
                    it.copy(
                        useHighPrecisionOfflineVoice = false,
                        micErrorCaption = "Offline Vosk model not found on device. Using standard Arabic voice."
                    )
                }
                if (hasMicPermission) {
                    speechManager.startListening()
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    useHighPrecisionOfflineVoice = false,
                    micErrorCaption = null
                )
            }
            if (hasMicPermission) {
                speechManager.startListening()
            }
        }
    }

    private fun unrecalledPhrasesForGrammar(): List<String> {
        val track = _uiState.value.trackType
        return _uiState.value.snapshots
            .filter { it.recallState != RecallState.GREEN && it.recallState != RecallState.AMBER }
            .mapNotNull { repository.getNameById(it.nameId, track) }
            .flatMap { listOf(it.arabic, it.transliteration) + it.aliases }
    }

    fun toggleListening(hasMicPermission: Boolean) {
        if (!hasMicPermission) return
        if (_uiState.value.useHighPrecisionOfflineVoice && voskRecognizer != null) {
            if (voskRecognizer.isListening.value && _uiState.value.micErrorCaption == null) {
                voskRecognizer.stopListening()
            } else {
                _uiState.update { it.copy(micErrorCaption = null) }
                voskRecognizer.startListening(unrecalledPhrasesForGrammar())
            }
            return
        }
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
            !_uiState.value.isFinishing &&
            !_uiState.value.isAutoCompletingFullRecall &&
            _uiState.value.mode == AssessmentMode.SPEAK &&
            !speechManager.isListening.value &&
            _uiState.value.micErrorCaption == null
        ) {
            speechManager.startListening()
        }
    }

    fun pauseListening() {
        cancelCountdownTimer()
        streakWindowTimeoutJob?.cancel()
        speechManager.stopListening()
        voskRecognizer?.stopListening()
    }

    private fun currentCreditedIds(): Set<Int> =
        _uiState.value.snapshots
            .filter { it.recallState == RecallState.GREEN || it.recallState == RecallState.AMBER }
            .map { it.nameId }
            .toSet()

    fun onWriteInputChanged(value: String) {
        _uiState.update { it.copy(writeInput = value) }
        val trimmed = value.trim()
        if (trimmed.length >= 2) {
            val matcher = currentMatcher()
            val creditedIds = currentCreditedIds()
            val results = matcher.evaluateUtterance(trimmed, creditedIds)
            val strongUncredited = results.filter {
                it.outcome == RecognitionOutcome.STRONG_MATCH &&
                    it.matchedName != null &&
                    it.matchedName.nameId !in creditedIds
            }
            if (strongUncredited.isNotEmpty() &&
                strongUncredited.all {
                    it.confidence >= 0.90f &&
                        !matcher.isPrefixOfAnotherUncreditedName(trimmed, it.matchedName!!.nameId, creditedIds)
                }
            ) {
                submitWriteInput(autoTriggered = true)
                return
            }

            // If user typed an already-completed Name (with high confidence & not a prefix of any uncredited Name),
            // auto-trigger duplicate reaction and clear input!
            val strongDuplicate = results.firstOrNull {
                it.outcome == RecognitionOutcome.STRONG_MATCH &&
                    it.matchedName != null &&
                    it.matchedName.nameId in creditedIds &&
                    it.confidence >= 0.92f &&
                    !matcher.isPrefixOfAnotherUncreditedName(trimmed, it.matchedName.nameId, creditedIds)
            }
            if (strongDuplicate?.matchedName != null) {
                _uiState.update { it.copy(writeInput = "", isUncertainPulse = false) }
                triggerAlreadyCompletedFeedback(strongDuplicate.matchedName)
            }
        }
    }

    fun submitWriteInput(autoTriggered: Boolean = false) {
        val raw = _uiState.value.writeInput.trim()
        val sessionId = _uiState.value.sessionId ?: return
        if (raw.isEmpty()) return

        viewModelScope.launch {
            val creditedIds = currentCreditedIds()
            val results = currentMatcher().evaluateUtterance(raw, creditedIds)
            var anyStrong = false
            var anyDuplicate = false
            var anyUncertain = false

            for (res in results) {
                when (res.outcome) {
                    RecognitionOutcome.STRONG_MATCH -> {
                        val name = res.matchedName ?: continue
                        if (name.nameId in creditedIds) {
                            anyDuplicate = true
                            repository.recordIndependentRecall(
                                sessionId = sessionId,
                                nameId = name.nameId,
                                rawTranscript = raw,
                                confidenceScore = res.confidence
                            )
                            triggerAlreadyCompletedFeedback(name)
                        } else {
                            val newlyCredited = repository.recordIndependentRecall(
                                sessionId = sessionId,
                                nameId = name.nameId,
                                rawTranscript = raw,
                                confidenceScore = res.confidence
                            )
                            if (newlyCredited) {
                                anyStrong = true
                                emitConfirmationEffects(name)
                            } else {
                                anyDuplicate = true
                                triggerAlreadyCompletedFeedback(name)
                            }
                        }
                    }

                    RecognitionOutcome.UNCERTAIN -> {
                        if (!autoTriggered) {
                            anyUncertain = true
                            repository.logRecognitionAttempt(
                                sessionId = sessionId,
                                rawTranscript = raw,
                                matchedNameId = res.matchedName?.nameId,
                                confidenceScore = res.confidence,
                                outcome = RecognitionOutcome.UNCERTAIN
                            )
                        }
                    }

                    RecognitionOutcome.NO_MATCH,
                    RecognitionOutcome.DUPLICATE -> {
                        if (!autoTriggered) {
                            repository.logRecognitionAttempt(
                                sessionId = sessionId,
                                rawTranscript = raw,
                                matchedNameId = null,
                                confidenceScore = res.confidence,
                                outcome = RecognitionOutcome.NO_MATCH
                            )
                        }
                    }
                }
            }

            if (anyStrong || anyDuplicate) {
                _uiState.update { it.copy(writeInput = "", isUncertainPulse = false) }
            } else if (anyUncertain && !autoTriggered) {
                triggerUncertainPulse()
            } else if (!autoTriggered) {
                _uiState.update { it.copy(writeInput = "") }
            }
        }
    }

    private fun handleArabicCandidates(candidates: List<String>, isFinal: Boolean) {
        val sessionId = _uiState.value.sessionId ?: return
        val top = candidates.firstOrNull()?.trim().orEmpty()
        if (top.isEmpty()) return

        val sig = candidates.joinToString("|") { it.trim() }
        if (!isFinal && sig == lastProcessedPartial) return
        if (!isFinal) lastProcessedPartial = sig else lastProcessedPartial = ""

        val matcher = currentMatcher()
        viewModelScope.launch {
            val dynamicExcluded = currentCreditedIds().toMutableSet()
            val creditedThisTurn = mutableSetOf<Int>()
            var duplicateMatchedName: AsmaName? = null
            var duplicateTranscript: String = top
            var duplicateConfidence = 0f
            var bestUncertain: Pair<Int?, Float>? = null

            for (candidate in candidates) {
                val results = matcher.evaluateUtterance(candidate, dynamicExcluded)
                for (res in results) {
                    if (res.outcome == RecognitionOutcome.STRONG_MATCH && res.matchedName != null) {
                        val nameId = res.matchedName.nameId
                        if (nameId !in dynamicExcluded) {
                            if (creditedThisTurn.add(nameId)) {
                                dynamicExcluded.add(nameId)
                                val newlyCredited = repository.recordIndependentRecall(
                                    sessionId = sessionId,
                                    nameId = nameId,
                                    rawTranscript = candidate,
                                    confidenceScore = res.confidence
                                )
                                if (newlyCredited) {
                                    speechManager.clearRollingBuffer()
                                    emitConfirmationEffects(res.matchedName)
                                } else if (duplicateMatchedName == null) {
                                    duplicateMatchedName = res.matchedName
                                    duplicateTranscript = candidate
                                    duplicateConfidence = res.confidence
                                }
                            }
                        } else if (duplicateMatchedName == null) {
                            duplicateMatchedName = res.matchedName
                            duplicateTranscript = candidate
                            duplicateConfidence = res.confidence
                        }
                    } else if (isFinal && res.outcome == RecognitionOutcome.UNCERTAIN) {
                        val currentBest = bestUncertain?.second ?: 0f
                        if (res.confidence > currentBest) {
                            bestUncertain = res.matchedName?.nameId to res.confidence
                        }
                    }
                }
                if (creditedThisTurn.isNotEmpty()) break
            }

            // If no new uncredited Name was matched in this turn, but an already-completed Name
            // (INDEPENDENT or ASSISTED) was spoken:
            // 1. Do NOT increment score or reset 30s streak.
            // 2. Clear speech rolling buffer immediately so recognizer is ready for next Name.
            // 3. Trigger double-pulse haptic + ~2.2s Liquid Glass "Already completed" pill.
            if (creditedThisTurn.isEmpty() && duplicateMatchedName != null) {
                val dupName = duplicateMatchedName
                speechManager.clearRollingBuffer()
                lastProcessedPartial = ""
                val now = SystemClock.elapsedRealtime()
                if (dupName.nameId != lastDuplicateNameId || (now - lastDuplicateNotifiedAtMs) > 1500L) {
                    lastDuplicateNameId = dupName.nameId
                    lastDuplicateNotifiedAtMs = now
                    repository.recordIndependentRecall(
                        sessionId = sessionId,
                        nameId = dupName.nameId,
                        rawTranscript = duplicateTranscript,
                        confidenceScore = duplicateConfidence
                    )
                    triggerAlreadyCompletedFeedback(dupName)
                }
                return@launch
            }

            if (creditedThisTurn.isEmpty() && isFinal && bestUncertain != null) {
                repository.logRecognitionAttempt(
                    sessionId = sessionId,
                    rawTranscript = top,
                    matchedNameId = bestUncertain.first,
                    confidenceScore = bestUncertain.second,
                    outcome = RecognitionOutcome.UNCERTAIN
                )
                triggerUncertainPulse()
            }
        }
    }

    private fun triggerAlreadyCompletedFeedback(matchedName: AsmaName) {
        alreadyCompletedBannerJob?.cancel()
        _uiState.update {
            it.copy(
                alreadyCompletedBannerName = matchedName,
                isUncertainPulse = false
            )
        }
        if (userSettings.value.hapticsEnabled) {
            viewModelScope.launch {
                _hapticTrigger.tryEmit(Unit)
                delay(95L)
                _hapticTrigger.tryEmit(Unit)
            }
        }
        alreadyCompletedBannerJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { state ->
                if (state.alreadyCompletedBannerName?.nameId == matchedName.nameId) {
                    state.copy(alreadyCompletedBannerName = null)
                } else {
                    state
                }
            }
        }
    }

    private fun emitConfirmationEffects(matchedName: AsmaName) {
        alreadyCompletedBannerJob?.cancel()
        _uiState.update { it.copy(alreadyCompletedBannerName = null) }
        onValidNameCreditedForStreak()
        _particleEvents.tryEmit(ParticleBurstEvent(matchedName = matchedName))
        if (userSettings.value.hapticsEnabled) {
            _hapticTrigger.tryEmit(Unit)
        }
    }

    /**
     * 30-Second 5-Name Speed Streak Tracker:
     * - 1st Name of a 5-Name set (batchCount = 1): records streakWindowStartTimeMs = SystemClock.elapsedRealtime().
     * - Subsequent Names (batchCount = 2..5):
     *   - If > 30,000ms elapsed since streakWindowStartTimeMs, resets streakMultiplier = 0, sets batchCount = 1,
     *     and starts a fresh 30-second window from this newly recalled Name.
     *   - If <= 30,000ms and batchCount reaches 5:
     *     1. Increments streakMultiplier += 1 (x1, x2, x3, ...).
     *     2. Triggers the Streak Multiplier Animation (streakPopTriggerId = System.nanoTime()).
     *     3. Resets batchCount = 0 so the next correct Name starts the next 5-name 30-second window.
     */
    private fun onValidNameCreditedForStreak() {
        val now = SystemClock.elapsedRealtime()
        val state = _uiState.value
        val currentBatch = state.streakBatchCount
        var currentMultiplier = state.streakMultiplier

        // If an active streak multiplier was waiting for the next 5-name set to start,
        // and more than 30 seconds passed since the last streak completed, expire the active multiplier.
        if (currentBatch == 0 && currentMultiplier > 0 && lastStreakAchievedTimeMs > 0L &&
            (now - lastStreakAchievedTimeMs) > STREAK_WINDOW_MS
        ) {
            currentMultiplier = 0
        }

        if (currentBatch == 0) {
            streakWindowStartTimeMs = now
            _uiState.update {
                it.copy(
                    streakMultiplier = currentMultiplier,
                    streakBatchCount = 1
                )
            }
            scheduleStreakExpirationTimer(STREAK_WINDOW_MS)
            return
        }

        val elapsed = now - streakWindowStartTimeMs
        if (elapsed > STREAK_WINDOW_MS) {
            // More than 30 seconds elapsed since this 5-name window started:
            // Reset streakMultiplier = 0, set batchCount = 1, and start a fresh 30s window.
            streakWindowStartTimeMs = now
            _uiState.update {
                it.copy(
                    streakMultiplier = 0,
                    streakBatchCount = 1
                )
            }
            scheduleStreakExpirationTimer(STREAK_WINDOW_MS)
            return
        }

        val nextBatch = currentBatch + 1
        if (nextBatch >= STREAK_BATCH_TARGET) {
            val newMultiplier = currentMultiplier + 1
            val newMax = maxOf(state.maxStreakMultiplier, newMultiplier)
            lastStreakAchievedTimeMs = now
            streakWindowStartTimeMs = 0L

            _uiState.update {
                it.copy(
                    streakMultiplier = newMultiplier,
                    maxStreakMultiplier = newMax,
                    streakBatchCount = 0,
                    streakPopTriggerId = System.nanoTime()
                )
            }

            val sessionId = state.sessionId
            if (sessionId != null) {
                viewModelScope.launch {
                    repository.updateSessionMaxStreak(sessionId, newMax)
                }
            }
            // Keep the persistent Streak xN pill active for 30s awaiting the next 5-name set
            scheduleStreakExpirationTimer(STREAK_WINDOW_MS)
        } else {
            val remainingWindowMs = (STREAK_WINDOW_MS - elapsed).coerceAtLeast(1000L)
            _uiState.update {
                it.copy(streakBatchCount = nextBatch)
            }
            scheduleStreakExpirationTimer(remainingWindowMs)
        }
    }

    private fun scheduleStreakExpirationTimer(timeoutMs: Long) {
        streakWindowTimeoutJob?.cancel()
        streakWindowTimeoutJob = viewModelScope.launch {
            delay(timeoutMs)
            _uiState.update {
                it.copy(
                    streakMultiplier = 0,
                    streakBatchCount = 0
                )
            }
        }
    }

    private fun triggerUncertainPulse() {
        uncertainResetJob?.cancel()
        _uiState.update { it.copy(isUncertainPulse = true) }
        uncertainResetJob = viewModelScope.launch {
            delay(1800L)
            _uiState.update { it.copy(isUncertainPulse = false) }
        }
    }

    fun onRecallCircleTapped(nameId: Int) {
        if (_uiState.value.sessionId == null) return
        val track = _uiState.value.trackType
        val name = repository.getNameById(nameId, track) ?: return
        val snapshot = _uiState.value.snapshots.find { it.nameId == nameId }

        when (snapshot?.recallState) {
            RecallState.GREEN -> {
                _uiState.update {
                    it.copy(
                        activeHintSheet = HintSheetState(
                            name = name,
                            hintLevel = 4,
                            isAlreadyRecalledGreen = true,
                            recallOrder = snapshot.recallOrder
                        )
                    )
                }
            }

            RecallState.AMBER -> {
                val level = maxOf(4, snapshot.hintLevelUsed)
                _uiState.update {
                    it.copy(
                        activeHintSheet = HintSheetState(
                            name = name,
                            hintLevel = level,
                            isAlreadyRecalledGreen = false,
                            recallOrder = null
                        )
                    )
                }
            }

            RecallState.GREY, null -> {
                // Tapping a grey unlit circle ONLY opens the "Use Lifeline?" bottom sheet.
                // Do NOT mark the circle amber, do NOT increment Assisted, and do NOT persist
                // an assisted flag in Room SQLite unless the user explicitly clicks "Reveal Name".
                _uiState.update {
                    it.copy(
                        activeHintSheet = HintSheetState(
                            name = name,
                            hintLevel = 1,
                            isAlreadyRecalledGreen = false,
                            recallOrder = null
                        )
                    )
                }
            }
        }
    }

    fun onHearHintAudio(name: AsmaName) {
        val track = _uiState.value.trackType
        audioFeedbackManager.playNamePronunciation(name, track)
    }

    fun onShowTransliterationHint(name: AsmaName) {
        val sessionId = _uiState.value.sessionId ?: return
        _uiState.update { state ->
            val current = state.activeHintSheet ?: return@update state
            state.copy(activeHintSheet = current.copy(hintLevel = maxOf(current.hintLevel, 3)))
        }
        viewModelScope.launch {
            repository.recordHintUsed(sessionId, name.nameId, hintLevel = 3)
        }
    }

    fun onRevealFullNameHint(name: AsmaName) {
        val sessionId = _uiState.value.sessionId ?: return
        val track = _uiState.value.trackType
        _uiState.update { state ->
            val current = state.activeHintSheet ?: return@update state
            state.copy(activeHintSheet = current.copy(hintLevel = 4))
        }
        audioFeedbackManager.playNamePronunciation(name, track)
        viewModelScope.launch {
            repository.recordHintUsed(sessionId, name.nameId, hintLevel = 4)
        }
    }

    fun dismissHintSheet() {
        audioFeedbackManager.stopPronunciation()
        _uiState.update { it.copy(activeHintSheet = null) }
    }

    fun endAssessment(onCompleted: (Long) -> Unit) {
        val sessionId = _uiState.value.sessionId ?: return
        if (_uiState.value.isFinishing) return
        val maxStreak = _uiState.value.maxStreakMultiplier
        _uiState.update { it.copy(isFinishing = true, activeHintSheet = null) }
        cancelCountdownTimer()
        streakWindowTimeoutJob?.cancel()
        autoCompleteJob?.cancel()
        speechManager.stopListening()
        audioFeedbackManager.stopPronunciation()

        viewModelScope.launch {
            val completed = repository.completeSession(
                sessionId = sessionId,
                maxStreakMultiplier = maxStreak
            )
            settingsRepository.recordDailyPracticeCompleted()
            sessionObserverJob?.cancel()
            snapshotObserverJob?.cancel()
            _uiState.value = AssessmentUiState()
            if (completed != null) {
                onCompleted(completed.sessionId)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelCountdownTimer()
        streakWindowTimeoutJob?.cancel()
        alreadyCompletedBannerJob?.cancel()
        autoCompleteJob?.cancel()
        speechManager.stopListening()
    }

    companion object {
        const val ASSESSMENT_DURATION_SECONDS = 300
        const val STREAK_WINDOW_MS = 30_000L
        const val STREAK_BATCH_TARGET = 5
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
            return AssessmentViewModel(
                repository = repository,
                matcherEnginesByTrack = matcherEnginesByTrack,
                speechManager = speechManager,
                audioFeedbackManager = audioFeedbackManager,
                settingsRepository = settingsRepository
            ) as T
        }
    }
}
