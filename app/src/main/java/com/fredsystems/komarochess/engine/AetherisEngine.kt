package com.fredsystems.komarochess.engine

import android.content.Context
import com.fredsystems.aetheris.engine.NativeEngine
import java.io.File

object AetherisEngine {
    @Volatile private var initialized = false

    suspend fun initialize(context: Context) {
        if (initialized) return
        runCatching {
            val dir = File(context.filesDir, "nnue")
            dir.mkdirs()
            val weights = File(dir, "weights.bin")
            if (!weights.exists() || weights.length() < 100_000) {
                context.assets.open("nnue/weights.bin").use { input ->
                    weights.outputStream().use { input.copyTo(it) }
                }
            }
            NativeEngine.initialize()
            NativeEngine.setNnue(weights.absolutePath)
        }
        initialized = true
    }

    fun bestMove(fen: String, depth: Int, timeMs: Int): String = NativeEngine.searchPositionConfigured(
        fen,
        depth.coerceIn(1, 20),
        timeMs.coerceIn(100, 10_000),
        50, 50, 50, 50, 50, 2, 0
    )

    fun evaluate(fen: String): Int = runCatching { NativeEngine.evaluateFen(fen) }.getOrDefault(0)
}
