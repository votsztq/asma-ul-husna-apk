package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioFeedbackManager
import com.example.data.backup.BackupManager
import com.example.data.db.AssessmentSessionEntity
import com.example.data.db.MasteryLevel
import com.example.data.db.MemorizationTrack
import com.example.data.db.NameLearningProgressEntity
import com.example.data.db.RecallState
import com.example.data.db.SessionNameSnapshotEntity
import com.example.data.db.SpeedBlitzRecordEntity
import com.example.data.model.AsmaName
import com.example.data.model.HadithEntry
import com.example.data.preferences.ExploreViewMode
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserSettings
import com.example.data.preferences.UserSettingsRepository
import com.example.data.preferences.VoiceLanguagePreference
import com.example.data.repository.AsmaRepository
import com.example.notifications.DailyReminderScheduler
import com.example.recognition.NameMatcherEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ExploreFilter(val label: String) {
    ALL("All"),
    MASTERED("Mastered"),
    LEARNING("Learning"),
    REVIEW_DUE("Review Due")
}

enum class MasteryCategory(val title: String, val emptyDescription: String) {
    MASTERED(
        title = "Mastered Names",
        emptyDescription = "Names you recall independently across multiple sessions will appear here."
    ),
    NEEDS_PRACTICE(
        title = "Needs Practice",
        emptyDescription = "Names you are actively learning or needed hints for will appear here."
    ),
    DUE_REVIEW(
        title = "Due Review",
        emptyDescription = "No Names are currently due for spaced review. Keep practicing!"
    )
}

data class NameAnalyticsEntry(
    val name: AsmaName,
    val greenCount: Int,
    val missedOrAssistedCount: Int,
    val totalSessionsAnalyzed: Int
)

data class HomeUiState(
    val selectedTrack: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,
    val totalTrackCount: Int = 99,
    val learnedCount: Int = 0,
    val masteredCount: Int = 0,
    val reviewDueCount: Int = 0,
    val totalCompletedSessions: Int = 0,
    val currentDailyStreak: Int = 0,
    val longestDailyStreak: Int = 0,
    val activeSession: AssessmentSessionEntity? = null
)

data class ProgressUiState(
    val selectedTrack: MemorizationTrack = MemorizationTrack.ALLAH_NAMES,
    val totalTrackCount: Int = 99,
    val masteredCount: Int = 0,
    val learningCount: Int = 0,
    val reviewDueCount: Int = 0,
    val totalIndependentRecalls: Int = 0,
    val currentDailyStreak: Int = 0,
    val longestDailyStreak: Int = 0,
    val highestBlitzNamesIn1Min: Int = 0,
    val bestBlitzScoreIn1Min: Int = 0,
    val bestBlitzMaxStreak: Int = 0,
    val recentBlitzRuns: List<SpeedBlitzRecordEntity> = emptyList(),
    val progressByNameId: Map<Int, NameLearningProgressEntity> = emptyMap(),
    val completedSessions: List<AssessmentSessionEntity> = emptyList(),
    val isAnalyticsUnlocked: Boolean = false,
    val consistentlyRecalledPast5: List<NameAnalyticsEntry> = emptyList(),
    val frequentlyMissedPast5: List<NameAnalyticsEntry> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: AsmaRepository,
    private val settingsRepository: UserSettingsRepository,
    @Suppress("UNUSED_PARAMETER") backupManager: BackupManager,
    private val audioFeedbackManager: AudioFeedbackManager
) : ViewModel() {

    val allHadiths: List<HadithEntry> = repository.allHadiths
    val playingNameId: StateFlow<Int?> = audioFeedbackManager.playingNameId

    private val _selectedTrack = MutableStateFlow(MemorizationTrack.ALLAH_NAMES)
    val selectedTrack: StateFlow<MemorizationTrack> = _selectedTrack.asStateFlow()

    val currentTrackNames: StateFlow<List<AsmaName>> = _selectedTrack
        .map { track -> repository.getNamesForTrack(track) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = repository.getNamesForTrack(MemorizationTrack.ALLAH_NAMES)
        )

    val userSettings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    val allProgress: StateFlow<Map<Int, NameLearningProgressEntity>> =
        _selectedTrack.flatMapLatest { track ->
            repository.observeLearningProgressForTrack(track).map { list ->
                list.associateBy { it.nameId }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _exploreFilter = MutableStateFlow(ExploreFilter.ALL)
    val exploreFilter: StateFlow<ExploreFilter> = _exploreFilter.asStateFlow()

    val filteredNames: StateFlow<List<AsmaName>> = combine(
        _selectedTrack,
        _searchQuery,
        _exploreFilter,
        allProgress
    ) { track, query, filter, progressMap ->
        val trackNames = repository.getNamesForTrack(track)
        val now = System.currentTimeMillis()
        trackNames.filter { name ->
            val progress = progressMap[name.nameId]
            val isReviewDue = isNameReviewDue(progress, now)
            val matchesFilter = when (filter) {
                ExploreFilter.ALL -> true
                ExploreFilter.MASTERED -> progress?.masteryLevel == MasteryLevel.MASTERED && !isReviewDue
                ExploreFilter.LEARNING -> progress?.masteryLevel == MasteryLevel.LEARNING
                ExploreFilter.REVIEW_DUE -> isReviewDue
            }
            if (!matchesFilter) return@filter false

            val q = query.trim()
            if (q.isEmpty()) return@filter true

            val qNum = q.removePrefix("#").toIntOrNull()
            if (qNum != null && qNum == name.nameId) return@filter true

            val normQueryArabic = NameMatcherEngine.normalizeArabic(q)
            val normNameArabic = NameMatcherEngine.normalizeArabic(name.arabic)
            val qLower = q.lowercase()

            name.transliteration.lowercase().contains(qLower) ||
                name.meaning.lowercase().contains(qLower) ||
                (name.revelationType?.lowercase()?.contains(qLower) == true) ||
                name.aliases.any { it.lowercase().contains(qLower) } ||
                (normQueryArabic.isNotEmpty() && normNameArabic.contains(normQueryArabic))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = repository.getNamesForTrack(MemorizationTrack.ALLAH_NAMES)
    )

    val homeUiState: StateFlow<HomeUiState> = _selectedTrack.flatMapLatest { track ->
        combine(
            repository.observeLearningProgressForTrack(track),
            repository.observeCompletedSessionsForTrack(track),
            repository.observeActiveSessionForTrack(track),
            settingsRepository.settingsFlow
        ) { progressList, completedSessions, activeSession, settings ->
            val now = System.currentTimeMillis()
            val learnedCount = progressList.count { it.totalIndependentRecalls > 0 }
            val masteredCount = progressList.count { it.masteryLevel == MasteryLevel.MASTERED }
            val reviewDueCount = progressList.count { isNameReviewDue(it, now) }

            HomeUiState(
                selectedTrack = track,
                totalTrackCount = track.totalCount,
                learnedCount = learnedCount,
                masteredCount = masteredCount,
                reviewDueCount = reviewDueCount,
                totalCompletedSessions = completedSessions.size,
                currentDailyStreak = settings.currentDailyStreak,
                longestDailyStreak = settings.longestDailyStreak,
                activeSession = activeSession
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    val progressUiState: StateFlow<ProgressUiState> = _selectedTrack.flatMapLatest { track ->
        combine(
            repository.observeLearningProgressForTrack(track),
            repository.observeCompletedSessionsForTrack(track),
            repository.observeRecentCompletedSnapshots(track, limit = 5),
            settingsRepository.settingsFlow,
            repository.observeSpeedBlitzRecordsForTrack(track)
        ) { progressList, completedSessions, recentSnapshots, settings, blitzRuns ->
            val progressMap = progressList.associateBy { it.nameId }
            val trackNames = repository.getNamesForTrack(track)
            val now = System.currentTimeMillis()
            val reviewDueCount = progressMap.values.count { isNameReviewDue(it, now) }
            val masteredCount = progressMap.values.count { it.masteryLevel == MasteryLevel.MASTERED }
            val learningCount = progressMap.values.count { it.masteryLevel == MasteryLevel.LEARNING }
            val totalIndependent = progressMap.values.sumOf { it.totalIndependentRecalls }

            val highestBlitzNames = blitzRuns.maxOfOrNull { it.namesCount } ?: 0
            val bestBlitzScore = blitzRuns.maxOfOrNull { it.score } ?: 0
            val bestBlitzStreak = blitzRuns.maxOfOrNull { it.maxStreak } ?: 0

            val unlocked = completedSessions.size >= 5
            val analyzedSessionCount = minOf(completedSessions.size, 5)
            val snapshotsByNameId = recentSnapshots.groupBy { it.nameId }

            val consistentlyRecalled = if (unlocked) {
                trackNames.mapNotNull { name ->
                    val snaps = snapshotsByNameId[name.nameId].orEmpty()
                    val greenCount = snaps.count { it.recallState == RecallState.GREEN }
                    val missedCount = (analyzedSessionCount - greenCount).coerceAtLeast(0)
                    if (greenCount > 0) {
                        NameAnalyticsEntry(
                            name = name,
                            greenCount = greenCount,
                            missedOrAssistedCount = missedCount,
                            totalSessionsAnalyzed = analyzedSessionCount
                        )
                    } else null
                }.sortedWith(compareByDescending<NameAnalyticsEntry> { it.greenCount }.thenBy { it.name.nameId })
            } else {
                emptyList()
            }

            val frequentlyMissed = if (unlocked) {
                trackNames.mapNotNull { name ->
                    val snaps = snapshotsByNameId[name.nameId].orEmpty()
                    val greenCount = snaps.count { it.recallState == RecallState.GREEN }
                    val missedCount = (analyzedSessionCount - greenCount).coerceAtLeast(0)
                    if (missedCount > 0) {
                        NameAnalyticsEntry(
                            name = name,
                            greenCount = greenCount,
                            missedOrAssistedCount = missedCount,
                            totalSessionsAnalyzed = analyzedSessionCount
                        )
                    } else null
                }.sortedWith(compareByDescending<NameAnalyticsEntry> { it.missedOrAssistedCount }.thenBy { it.name.nameId })
            } else {
                emptyList()
            }

            ProgressUiState(
                selectedTrack = track,
                totalTrackCount = track.totalCount,
                masteredCount = masteredCount,
                learningCount = learningCount,
                reviewDueCount = reviewDueCount,
                totalIndependentRecalls = totalIndependent,
                currentDailyStreak = settings.currentDailyStreak,
                longestDailyStreak = settings.longestDailyStreak,
                highestBlitzNamesIn1Min = highestBlitzNames,
                bestBlitzScoreIn1Min = bestBlitzScore,
                bestBlitzMaxStreak = bestBlitzStreak,
                recentBlitzRuns = blitzRuns.take(5),
                progressByNameId = progressMap,
                completedSessions = completedSessions,
                isAnalyticsUnlocked = unlocked,
                consistentlyRecalledPast5 = consistentlyRecalled,
                frequentlyMissedPast5 = frequentlyMissed
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProgressUiState()
    )

    fun selectTrack(track: MemorizationTrack) {
        if (_selectedTrack.value != track) {
            audioFeedbackManager.stopPronunciation()
            _selectedTrack.value = track
        }
    }

    fun getNamesForCategory(
        category: MasteryCategory,
        progressMap: Map<Int, NameLearningProgressEntity>,
        track: MemorizationTrack = _selectedTrack.value
    ): List<AsmaName> {
        val now = System.currentTimeMillis()
        return repository.getNamesForTrack(track).filter { name ->
            val progress = progressMap[name.nameId]
            when (category) {
                MasteryCategory.MASTERED -> progress?.masteryLevel == MasteryLevel.MASTERED
                MasteryCategory.NEEDS_PRACTICE -> progress?.masteryLevel == MasteryLevel.LEARNING
                MasteryCategory.DUE_REVIEW -> isNameReviewDue(progress, now)
            }
        }
    }

    private fun isNameReviewDue(progress: NameLearningProgressEntity?, now: Long): Boolean {
        if (progress == null) return false
        return progress.masteryLevel == MasteryLevel.REVIEW_DUE ||
            (progress.nextReviewDueAt != null && progress.nextReviewDueAt <= now && progress.totalIndependentRecalls > 0)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateExploreFilter(filter: ExploreFilter) {
        _exploreFilter.value = filter
    }

    fun getNameById(
        nameId: Int,
        track: MemorizationTrack = _selectedTrack.value
    ): AsmaName? = repository.getNameById(nameId, track)

    fun getNamesByIdForTrack(track: MemorizationTrack): Map<Int, AsmaName> =
        repository.getNamesByIdForTrack(track)

    fun observeSessionById(sessionId: Long): Flow<AssessmentSessionEntity?> =
        repository.observeSessionById(sessionId)

    fun observeSnapshotsForSession(sessionId: Long): Flow<List<SessionNameSnapshotEntity>> =
        repository.observeSnapshotsForSession(sessionId)

    fun playPronunciation(
        name: AsmaName,
        track: MemorizationTrack = _selectedTrack.value
    ) {
        audioFeedbackManager.playNamePronunciation(name, track)
    }

    fun stopPronunciation() {
        audioFeedbackManager.stopPronunciation()
    }

    fun setVoiceLanguage(language: VoiceLanguagePreference) {
        viewModelScope.launch { settingsRepository.setVoiceLanguage(language) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setDailyRemindersEnabled(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            settingsRepository.setDailyRemindersEnabled(enabled)
            DailyReminderScheduler.setEnabledFlag(context.applicationContext, enabled)
            if (enabled) {
                DailyReminderScheduler.scheduleNext24HourReminder(context.applicationContext)
            } else {
                DailyReminderScheduler.cancelReminder(context.applicationContext)
            }
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { settingsRepository.setThemePreference(theme) }
    }

    fun setExploreViewMode(mode: ExploreViewMode) {
        viewModelScope.launch { settingsRepository.setExploreViewMode(mode) }
    }

    class Factory(
        private val repository: AsmaRepository,
        private val settingsRepository: UserSettingsRepository,
        private val backupManager: BackupManager,
        private val audioFeedbackManager: AudioFeedbackManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, settingsRepository, backupManager, audioFeedbackManager) as T
        }
    }
}
