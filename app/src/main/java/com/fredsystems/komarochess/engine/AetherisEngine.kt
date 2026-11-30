package com.fredsystems.komarochess.engine

import com.fredsystems.aetheris.engine.NativeEngine

object AetherisEngine {
    @Volatile private var initialized = false

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            runCatching { NativeEngine.initialize() }
            initialized = true
        }
    }

    fun bestMove(fen: String, depth: Int, timeMs: Int): String {
        ensureInitialized()
        return runCatching {
            NativeEngine.searchPositionConfigured(
                fen,
                depth.coerceIn(1, 20),
                timeMs.coerceIn(100, 10_000),
                50, 50, 50, 50, 50, 2, 0
            )
        }.getOrDefault("")
    }

    fun evaluate(fen: String): Int {
        ensureInitialized()
        return runCatching { NativeEngine.evaluateFen(fen) }.getOrDefault(0)
    }
}
