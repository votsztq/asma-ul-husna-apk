package com.example.recognition

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class SpeechEvent {
    data class PartialOrFinalCandidates(val candidates: List<String>, val isFinal: Boolean) : SpeechEvent()
    data class StartError(val message: String) : SpeechEvent()
}

/**
 * Native Android SpeechRecognizer configured for Arabic (`ar-SA`) with:
 * - Listeners attached BEFORE calling startListening().
 * - Partial results enabled (`EXTRA_PARTIAL_RESULTS = true`, `EXTRA_MAX_RESULTS = 5`) for instant matching.
 * - 3-second rolling phrase buffer combining previous partial/cycle transcripts with current candidates
 *   so multi-word compound names (e.g. Dhul-Jalali wal-Ikram, Malik-ul-Mulk) match even across brief pauses.
 * - Brief, safe suppression of Android's system recognition start/end beeps (STREAM_NOTIFICATION &
 *   STREAM_SYSTEM only — never muting STREAM_MUSIC) with guaranteed restoration.
 * - Seamless 250ms auto-restart loop whenever a recognition cycle stops while Speak Mode is active.
 */
class ArabicSpeechRecognitionManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var speechRecognizer: SpeechRecognizer? = null
    private var shouldKeepListening = false
    private var isRestartScheduled = false
    private var systemStreamsMutedByUs = false

    // 3-second rolling phrase buffer for multi-word names across partial/final boundaries
    private var rollingFragment: String = ""
    private var rollingTimestampMs: Long = 0L

    private val unmuteSafetyRunnable = Runnable { restoreSystemStreamsIfMuted() }

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<SpeechEvent> = _events.asSharedFlow()

    fun clearRollingBuffer() {
        rollingFragment = ""
        rollingTimestampMs = 0L
    }

    fun startListening() {
        mainHandler.post {
            shouldKeepListening = true
            isRestartScheduled = false
            clearRollingBuffer()
            mainHandler.removeCallbacksAndMessages(null)
            ensureListenerAttachedAndStart()
        }
    }

    fun stopListening() {
        mainHandler.post {
            shouldKeepListening = false
            isRestartScheduled = false
            clearRollingBuffer()
            _isListening.value = false
            _rmsLevel.value = 0f
            mainHandler.removeCallbacksAndMessages(null)
            muteSystemBeepStreamsBriefly()
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            }
            mainHandler.postDelayed(unmuteSafetyRunnable, 220L)
        }
    }

    fun destroy() {
        mainHandler.post {
            shouldKeepListening = false
            isRestartScheduled = false
            clearRollingBuffer()
            _isListening.value = false
            _rmsLevel.value = 0f
            mainHandler.removeCallbacksAndMessages(null)
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            restoreSystemStreamsIfMuted()
        }
    }

    private fun buildBufferedCandidates(rawCandidates: List<String>): List<String> {
        if (rawCandidates.isEmpty()) return emptyList()
        val now = SystemClock.elapsedRealtime()
        val prev = if (now - rollingTimestampMs <= ROLLING_BUFFER_WINDOW_MS) {
            rollingFragment.trim()
        } else {
            ""
        }

        val combined = LinkedHashSet<String>()
        for (c in rawCandidates) {
            val trimmed = c.trim()
            if (trimmed.isNotEmpty()) {
                combined.add(trimmed)
                if (prev.isNotEmpty() &&
                    !trimmed.equals(prev, ignoreCase = true) &&
                    !trimmed.startsWith(prev, ignoreCase = true)
                ) {
                    combined.add("$prev $trimmed")
                }
            }
        }

        val top = rawCandidates.first().trim()
        if (top.isNotEmpty()) {
            rollingFragment = top
            rollingTimestampMs = now
        }

        return combined.toList()
    }

    private fun ensureListenerAttachedAndStart() {
        try {
            if (speechRecognizer == null) {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                recognizer.setRecognitionListener(createListener())
                speechRecognizer = recognizer
            }
            beginSingleArabicCycle()
        } catch (e: Exception) {
            shouldKeepListening = false
            _isListening.value = false
            restoreSystemStreamsIfMuted()
            _events.tryEmit(
                SpeechEvent.StartError(e.localizedMessage ?: e.javaClass.simpleName)
            )
        }
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
            mainHandler.removeCallbacks(unmuteSafetyRunnable)
            mainHandler.postDelayed(unmuteSafetyRunnable, 160L)
        }

        override fun onBeginningOfSpeech() {
            _isListening.value = true
            restoreSystemStreamsIfMuted()
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _rmsLevel.value = 0f
            if (shouldKeepListening) {
                muteSystemBeepStreamsBriefly()
            }
        }

        override fun onError(error: Int) {
            _rmsLevel.value = 0f
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    if (shouldKeepListening) {
                        scheduleAutoRestart(250L)
                    } else {
                        _isListening.value = false
                        restoreSystemStreamsIfMuted()
                    }
                }

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    shouldKeepListening = false
                    _isListening.value = false
                    restoreSystemStreamsIfMuted()
                    _events.tryEmit(SpeechEvent.StartError("Microphone permission denied"))
                }

                else -> {
                    if (shouldKeepListening && error == SpeechRecognizer.ERROR_AUDIO) {
                        recreateAndRestart(300L)
                    } else {
                        shouldKeepListening = false
                        _isListening.value = false
                        restoreSystemStreamsIfMuted()
                        _events.tryEmit(SpeechEvent.StartError("${errorLabel(error)} ($error)"))
                    }
                }
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partials = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (partials.isNotEmpty()) {
                val enriched = buildBufferedCandidates(partials)
                _events.tryEmit(SpeechEvent.PartialOrFinalCandidates(enriched, isFinal = false))
            }
        }

        override fun onResults(results: Bundle?) {
            val finals = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (finals.isNotEmpty()) {
                val enriched = buildBufferedCandidates(finals)
                _events.tryEmit(SpeechEvent.PartialOrFinalCandidates(enriched, isFinal = true))
            }
            if (shouldKeepListening) {
                scheduleAutoRestart(250L)
            } else {
                _isListening.value = false
                restoreSystemStreamsIfMuted()
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun scheduleAutoRestart(delayMs: Long) {
        if (isRestartScheduled) return
        isRestartScheduled = true
        mainHandler.removeCallbacksAndMessages(null)
        muteSystemBeepStreamsBriefly()
        mainHandler.postDelayed({
            isRestartScheduled = false
            if (shouldKeepListening) {
                beginSingleArabicCycle()
            } else {
                restoreSystemStreamsIfMuted()
            }
        }, delayMs)
    }

    private fun recreateAndRestart(delayMs: Long) {
        mainHandler.removeCallbacksAndMessages(null)
        muteSystemBeepStreamsBriefly()
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        mainHandler.postDelayed({
            if (shouldKeepListening) {
                ensureListenerAttachedAndStart()
            } else {
                restoreSystemStreamsIfMuted()
            }
        }, delayMs)
    }

    private fun beginSingleArabicCycle() {
        val recognizer = speechRecognizer ?: return
        muteSystemBeepStreamsBriefly()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, ARABIC_LOCALE)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, ARABIC_LOCALE)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
        }
        try {
            recognizer.startListening(intent)
            _isListening.value = true
            mainHandler.removeCallbacks(unmuteSafetyRunnable)
            mainHandler.postDelayed(unmuteSafetyRunnable, 450L)
        } catch (e: Exception) {
            shouldKeepListening = false
            _isListening.value = false
            restoreSystemStreamsIfMuted()
            _events.tryEmit(
                SpeechEvent.StartError(e.localizedMessage ?: e.javaClass.simpleName)
            )
        }
    }

    private fun muteSystemBeepStreamsBriefly() {
        if (systemStreamsMutedByUs) return
        val am = audioManager ?: return
        runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_MUTE, 0)
            am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_MUTE, 0)
            systemStreamsMutedByUs = true
        }
    }

    private fun restoreSystemStreamsIfMuted() {
        if (!systemStreamsMutedByUs) return
        val am = audioManager ?: return
        runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_UNMUTE, 0)
            am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_UNMUTE, 0)
            systemStreamsMutedByUs = false
        }
    }

    private fun errorLabel(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
        SpeechRecognizer.ERROR_NETWORK -> "Network unavailable"
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
        SpeechRecognizer.ERROR_SERVER -> "Speech service error"
        SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "Speech service disconnected"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "Arabic not supported"
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Arabic pack unavailable"
        SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> "Too many requests"
        else -> "Speech error"
    }

    companion object {
        const val ARABIC_LOCALE = "ar-SA"
        const val ROLLING_BUFFER_WINDOW_MS = 3000L
    }
}
