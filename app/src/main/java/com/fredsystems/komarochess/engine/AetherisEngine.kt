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

    fun bestMove(
        fen: String,
        depth: Int,
        timeMs: Int,
        params: IntArray = intArrayOf(50, 50, 50, 50, 50)
    ): String {
        ensureInitialized()
        return runCatching {
            val p = if (params.size >= 5) params else intArrayOf(50, 50, 50, 50, 50)
            NativeEngine.setParams(p[0], p[1], p[2], p[3], p[4], 2)
            NativeEngine.searchPosition(fen, depth.coerceIn(1, 20), timeMs.coerceIn(100, 12_000))
        }.getOrDefault("")
    }

    fun analysis(fen: String, depth: Int = 8, timeMs: Int = 1500, count: Int = 3): String {
        ensureInitialized()
        return runCatching { NativeEngine.analyzeFen(fen, depth, timeMs, count, 0) }.getOrDefault("")
    }

    fun evaluate(fen: String): Int {
        ensureInitialized()
        return runCatching { NativeEngine.evaluateFen(fen) }.getOrDefault(0)
    }
}
