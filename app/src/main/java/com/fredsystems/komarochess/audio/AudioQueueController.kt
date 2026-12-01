package com.fredsystems.komarochess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.fredsystems.komarochess.data.CommentaryQueueMode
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
    var mode: CommentaryQueueMode = CommentaryQueueMode.WAIT
    private var pendingCompletion: (() -> Unit)? = null

    fun enqueue(item: QueueItem) {
        when {
            mode == CommentaryQueueMode.INTERRUPT && player != null -> {
                queue.clear()
                clearPlayer()
            }
            mode == CommentaryQueueMode.LATEST && player != null -> queue.clear()
        }
        queue.addLast(item)
        if (player == null && !paused) next()
    }

    fun playNow(item: QueueItem, onDone: (() -> Unit)? = null) {
        clearPlayer()
        pendingCompletion = onDone
        queue.clear()
        queue.addLast(item)
        next()
    }

    fun clearQueue() {
        queue.clear()
    }

    private fun clearPlayer() {
        player?.runCatching {
            setOnCompletionListener(null)
            setOnErrorListener(null)
            if (isPlaying) stop()
            release()
        }
        player = null
        _isPlaying.value = false
    }

    fun stop() {
        queue.clear()
        clearPlayer()
        paused = false
        val done = pendingCompletion
        pendingCompletion = null
        done?.invoke()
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
        } else if (player == null) next()
    }

    private fun finishCurrent(prefKey: String?) {
        clearPlayer()
        onCompleted(prefKey)
        val done = pendingCompletion
        pendingCompletion = null
        done?.invoke()
        if (!paused) next()
    }

    private fun next() {
        val item = queue.removeFirstOrNull()
        if (item == null) {
            clearPlayer()
            return
        }
        if (!item.file.exists()) {
            next()
            return
        }
        clearPlayer()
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
            mp.setOnCompletionListener { finishCurrent(item.prefKey) }
            mp.setOnErrorListener { _, _, _ ->
                clearPlayer()
                val done = pendingCompletion
                pendingCompletion = null
                done?.invoke()
                next()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            clearPlayer()
            next()
        }
    }

    fun release() = stop()
}
