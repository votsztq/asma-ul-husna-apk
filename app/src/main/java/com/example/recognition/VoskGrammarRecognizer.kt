package com.example.recognition

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

/**
 * Offline grammar-constrained Vosk recognizer (`com.alphacephei:vosk-android:0.3.47`).
 * Constrains recognition strictly to the un-recalled Names in the active session via `grammarJson`.
 */
class VoskGrammarRecognizer(private val context: Context) : RecognitionListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var model: Model? = null
    private var speechService: SpeechService? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<SpeechEvent> = _events.asSharedFlow()

    fun isModelAvailable(): Boolean = resolveModelDir() != null

    fun startListening(unrecalledPhrases: List<String>) {
        if (unrecalledPhrases.isEmpty()) return
        val modelDir = resolveModelDir()
        if (modelDir == null) {
            _events.tryEmit(
                SpeechEvent.StartError(
                    "Offline Vosk model not found. Using standard Arabic voice."
                )
            )
            return
        }

        scope.launch {
            runCatching {
                stopListeningInternal()
                val loadedModel = model ?: Model(modelDir.absolutePath).also { model = it }
                val grammarJson = buildGrammarJson(unrecalledPhrases)
                val recognizer = Recognizer(loadedModel, SAMPLE_RATE, grammarJson)
                val service = SpeechService(recognizer, SAMPLE_RATE)
                speechService = service
                _isListening.value = true
                service.startListening(this@VoskGrammarRecognizer)
            }.onFailure { err ->
                _isListening.value = false
                _events.tryEmit(
                    SpeechEvent.StartError(
                        err.message ?: "Failed to start offline Vosk recognizer."
                    )
                )
            }
        }
    }

    fun stopListening() {
        stopListeningInternal()
    }

    fun destroy() {
        stopListeningInternal()
        runCatching { model?.close() }
        model = null
    }

    private fun stopListeningInternal() {
        _isListening.value = false
        runCatching {
            speechService?.stop()
            speechService?.shutdown()
        }
        speechService = null
    }

    override fun onPartialResult(hypothesis: String?) {
        val text = extractText(hypothesis, "partial")
        if (text.isNotBlank()) {
            _events.tryEmit(SpeechEvent.PartialOrFinalCandidates(listOf(text), isFinal = false))
        }
    }

    override fun onResult(hypothesis: String?) {
        val text = extractText(hypothesis, "text")
        if (text.isNotBlank()) {
            _events.tryEmit(SpeechEvent.PartialOrFinalCandidates(listOf(text), isFinal = true))
        }
    }

    override fun onFinalResult(hypothesis: String?) {
        val text = extractText(hypothesis, "text")
        if (text.isNotBlank()) {
            _events.tryEmit(SpeechEvent.PartialOrFinalCandidates(listOf(text), isFinal = true))
        }
    }

    override fun onError(exception: Exception?) {
        _isListening.value = false
        _events.tryEmit(
            SpeechEvent.StartError(exception?.message ?: "Offline Vosk recognition error.")
        )
    }

    override fun onTimeout() {
        _isListening.value = false
    }

    private fun resolveModelDir(): File? {
        val candidates = listOfNotNull(
            File(context.filesDir, "vosk-model-ar"),
            context.getExternalFilesDir(null)?.let { File(it, "vosk-model-ar") }
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
    }

    private fun buildGrammarJson(phrases: List<String>): String {
        val cleaned = phrases
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        return JSONArray(cleaned).toString()
    }

    private fun extractText(json: String?, key: String): String {
        if (json.isNullOrBlank()) return ""
        return runCatching { JSONObject(json).optString(key, "").trim() }.getOrDefault("")
    }

    companion object {
        private const val SAMPLE_RATE = 16000.0f
    }
}
