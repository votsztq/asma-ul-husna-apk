package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.data.db.MemorizationTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * 100% offline bundled audio player reading directly from APK assets via [android.content.res.AssetFileDescriptor]:
 * - `assets/audio/asma_ul_husna/001.mp3..099.mp3`
 * - `assets/audio/asma_un_nabi/001.mp3..099.mp3`
 * - `assets/audio/surahs/001.mp3..114.mp3`
 *
 * Eliminates device TextToSpeech variance completely while providing instant playback,
 * overlap prevention, and graceful fallback.
 */
class BundledAudioPlayer(
    private val context: Context,
    private val onFallbackChime: () -> Unit
) {
    private val _playingNameId = MutableStateFlow<Int?>(null)
    val playingNameId: StateFlow<Int?> = _playingNameId.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null

    fun playItemAudio(track: MemorizationTrack, nameId: Int) {
        stop()

        val fileName = String.format(Locale.US, "%03d.mp3", nameId)
        val assetPath = "audio/${track.audioFolder}/$fileName"

        runCatching {
            context.assets.openFd(assetPath).use { afd ->
                _playingNameId.value = nameId
                val player = MediaPlayer()
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                player.setOnCompletionListener { mp ->
                    _playingNameId.value = null
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                }
                player.setOnErrorListener { mp, _, _ ->
                    _playingNameId.value = null
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    onFallbackChime()
                    true
                }
                player.prepare()
                player.start()
                mediaPlayer = player
            }
        }.onFailure {
            _playingNameId.value = null
            onFallbackChime()
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        }
        mediaPlayer = null
        _playingNameId.value = null
    }

    fun release() {
        stop()
    }
}
