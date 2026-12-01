package com.fredsystems.komarochess.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File

class MoveSoundPlayer(private val context: Context) {
    private val pool: SoundPool? = runCatching {
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    }.getOrNull()
    private val ids = mutableMapOf<String, Int>()
    private val loaded = mutableSetOf<Int>()
    private var currentPack = ""

    init {
        runCatching {
            pool?.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded += sampleId }
        }
        setPack("classic")
    }

    fun setPack(packId: String) {
        if (packId == currentPack) return
        currentPack = packId
        ids.clear()
        loaded.clear()
        val userDir = File(context.filesDir, "soundpacks/lichess-standard")
        listOf("move", "capture", "check").forEach { event ->
            runCatching {
                val userNames = when (event) {
                    "move" -> listOf("move.mp3", "move.wav")
                    "capture" -> listOf("capture.mp3", "capture.wav")
                    else -> listOf("check.mp3", "check.wav")
                }
                val userFile = if (packId == "lichess_user") userNames.map { File(userDir, it) }.firstOrNull { it.exists() } else null
                if (userFile != null) {
                    pool?.load(userFile.absolutePath, 1)?.let { ids[event] = it }
                } else {
                    val folder = if (packId in setOf("classic", "aetheris", "wood", "digital", "soft")) packId else "classic"
                    context.assets.openFd("sounds/$folder/$event.wav").use { fd ->
                        pool?.load(fd, 1)?.let { ids[event] = it }
                    }
                }
            }
        }
    }

    fun play(event: String, volume: Float) {
        if (volume <= 0f) return
        val id = ids[event] ?: ids["move"] ?: return
        if (id !in loaded) return
        val v = volume.coerceIn(0f, 1f)
        runCatching { pool?.play(id, v, v, 1, 0, 1f) }
    }

    fun release() {
        runCatching { pool?.release() }
    }
}
