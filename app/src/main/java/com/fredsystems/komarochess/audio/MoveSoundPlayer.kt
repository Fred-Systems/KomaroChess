package com.fredsystems.komarochess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class MoveSoundPlayer(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val ids = mutableMapOf<String, Int>()
    private val loaded = mutableSetOf<Int>()

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded += sampleId }
        listOf("move", "capture", "check").forEach { name ->
            runCatching {
                context.assets.openFd("sounds/$name.wav").use { fd ->
                    ids[name] = pool.load(fd, 1)
                }
            }
        }
    }

    fun play(event: String, volume: Float) {
        if (volume <= 0f) return
        val id = ids[event] ?: ids["move"] ?: return
        if (id !in loaded) return
        val v = volume.coerceIn(0f, 1f)
        pool.play(id, v, v, 1, 0, 1f)
    }

    fun release() = pool.release()
}
