package com.example

import android.content.Context
import com.example.audio.AudioFeedbackManager
import com.example.data.backup.BackupManager
import com.example.data.db.AppDatabase
import com.example.data.db.MemorizationTrack
import com.example.data.preferences.UserSettingsRepository
import com.example.data.repository.AsmaAssetLoader
import com.example.data.repository.AsmaRepository
import com.example.recognition.ArabicSpeechRecognitionManager
import com.example.recognition.NameMatcherEngine

/**
 * Simple constructor-injected dependency container for the local-only application.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.getInstance(appContext)
    val assetLoader: AsmaAssetLoader = AsmaAssetLoader(appContext)
    val repository: AsmaRepository = AsmaRepository(
        assetLoader = assetLoader,
        assessmentDao = database.assessmentDao(),
        learningProgressDao = database.learningProgressDao(),
        gameScoreDao = database.gameScoreDao(),
        speedBlitzDao = database.speedBlitzDao()
    )
    val settingsRepository: UserSettingsRepository = UserSettingsRepository(appContext)
    val backupManager: BackupManager = BackupManager(appContext, database)
    val matcherEnginesByTrack: Map<MemorizationTrack, NameMatcherEngine> =
        MemorizationTrack.entries.associateWith { track ->
            NameMatcherEngine(assetLoader.getNamesForTrack(track))
        }
    val matcherEngine: NameMatcherEngine =
        matcherEnginesByTrack.getValue(MemorizationTrack.ALLAH_NAMES)
    val arabicSpeechManager: ArabicSpeechRecognitionManager =
        ArabicSpeechRecognitionManager(appContext)
    val audioFeedbackManager: AudioFeedbackManager = AudioFeedbackManager(appContext)

    fun release() {
        arabicSpeechManager.destroy()
        audioFeedbackManager.release()
    }
}
