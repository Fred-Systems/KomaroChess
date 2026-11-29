package com.fredsystems.komarochess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class QueueItem(val file: File, val volume: Float, val prefKey: String? = null)

class AudioQueueController(private val context: Context, private val onCompleted: (String?) -> Unit = {}) {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying
    private val queue = ArrayDeque<QueueItem>()
    private var player: MediaPlayer? = null
    private var paused = false

    fun enqueue(item: QueueItem) {
        queue.addLast(item)
        if (player == null && !paused) next()
    }

    fun playNow(item: QueueItem) {
        stop()
        queue.addLast(item)
        next()
    }

    fun clearQueue() {
        queue.clear()
    }

    fun stop() {
        queue.clear()
        player?.runCatching {
            setOnCompletionListener(null)
            if (isPlaying) stop()
            release()
        }
        player = null
        paused = false
        _isPlaying.value = false
    }

    fun pause() {
        if (player?.isPlaying == true) {
            runCatching { player?.pause() }
            paused = true
            _isPlaying.value = false
        }
    }

    fun resume() {
        if (paused) {
            runCatching { player?.start() }
            paused = false
            _isPlaying.value = true
        } else next()
    }

    private fun next() {
        val item = queue.removeFirstOrNull()
        if (item == null) {
            _isPlaying.value = false
            return
        }
        if (!item.file.exists()) {
            next()
            return
        }
        player?.runCatching { release() }
        val mp = MediaPlayer()
        player = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(item.file.absolutePath)
            mp.setVolume(item.volume, item.volume)
            mp.setOnPreparedListener { runCatching { it.start() }; _isPlaying.value = true }
            mp.setOnCompletionListener {
                _isPlaying.value = false
                onCompleted(item.prefKey)
                player = null
                if (!paused) next()
            }
            mp.setOnErrorListener { _, _, _ ->
                _isPlaying.value = false
                player = null
                next()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            player = null
            next()
        }
    }

    fun release() = stop()
}
