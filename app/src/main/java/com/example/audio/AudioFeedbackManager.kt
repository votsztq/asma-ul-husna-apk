package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import com.example.data.db.MemorizationTrack
import com.example.data.model.AsmaName
import kotlinx.coroutines.flow.StateFlow

/**
 * 100% offline audio engine providing:
 * 1. Gentle confirmation chime (res/raw/chime_confirm.wav) via SoundPool.
 * 2. Authentic bundled offline audio pronunciation playback via [BundledAudioPlayer]
 *    (compiled directly into the APK under `assets/audio/<track>/001.mp3..114.mp3` with zero TTS).
 */
class AudioFeedbackManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private var chimeSoundId: Int = 0
    private var chimeLoaded: Boolean = false

    private val bundledAudioPlayer = BundledAudioPlayer(
        context = context.applicationContext,
        onFallbackChime = ::playConfirmationChime
    )

    val playingNameId: StateFlow<Int?> = bundledAudioPlayer.playingNameId

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attrs)
            .build().apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0 && sampleId == chimeSoundId) {
                        chimeLoaded = true
                    }
                }
                chimeSoundId = load(context, R.raw.chime_confirm, 1)
            }
    }

    fun playConfirmationChime() {
        if (chimeLoaded && chimeSoundId != 0) {
            soundPool?.play(chimeSoundId, 0.55f, 0.55f, 1, 0, 1f)
        }
    }

    fun playNamePronunciation(
        name: AsmaName,
        track: MemorizationTrack = MemorizationTrack.ALLAH_NAMES
    ) {
        bundledAudioPlayer.playItemAudio(track = track, nameId = name.nameId)
    }

    fun stopPronunciation() {
        bundledAudioPlayer.stop()
    }

    fun release() {
        bundledAudioPlayer.release()
        runCatching {
            soundPool?.release()
            soundPool = null
        }
    }
}
