package com.fredsystems.komarochess.engine

import android.content.Context
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

enum class StockfishLevel(
    val label: String,
    val description: String,
    val skill: Int,
    val elo: Int,
    val depth: Int,
    val timeMs: Int
) {
    L1("Beginner", "Learns the moves", 0, 600, 2, 200),
    L2("Novice", "Relaxed club player", 2, 900, 3, 350),
    L3("Casual", "Weekend player", 5, 1200, 4, 550),
    L4("Club", "Regular tournament player", 8, 1500, 5, 800),
    L5("Strong", "Solid and tactical", 11, 1800, 7, 1200),
    L6("Master", "Sharp calculation", 15, 2100, 9, 2000),
    L7("Grandmaster", "Deep and unforgiving", 18, 2400, 12, 3500),
    L8("Extreme", "Full strength", 20, 2850, 20, 6000),
    L9("Grandmaster", "Deep tournament calculation", 20, 2900, 24, 9000),
    L10("Super Grandmaster", "Elite-level depth", 20, 3000, 28, 12000),
    L11("World Champion", "Maximum practical strength", 20, 3100, 32, 16000),
    L12("Maximum", "No time limit compromise", 20, 3200, 40, 22000);

    companion object {
        fun of(value: Int) = entries.getOrNull(value - 1) ?: L4
    }
}

class StockfishEngine(private val context: Context) {
    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private val output = LinkedBlockingQueue<String>()
    private val recent = ArrayDeque<String>()
    private var ready = false
    private var currentLevel = StockfishLevel.L4

    fun isInstalled(): Boolean = binary()?.exists() == true

    private fun binary(): File? {
        val dir = File(context.applicationInfo.nativeLibraryDir)
        val file = File(dir, "libstockfish.so")
        return file.takeIf { it.exists() }
    }

    private fun start(level: StockfishLevel) {
        val bin = binary() ?: error("Stockfish binary is missing from this installation")
        runCatching { Runtime.getRuntime().exec(arrayOf("chmod", "755", bin.absolutePath)).waitFor() }
        val p = ProcessBuilder(bin.absolutePath)
            .directory(bin.parentFile)
            .redirectErrorStream(true)
            .start()
        process = p
        writer = BufferedWriter(OutputStreamWriter(p.outputStream))
        Thread {
            try {
                BufferedReader(InputStreamReader(p.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        synchronized(recent) {
                            recent.addLast(line!!)
                            if (recent.size > 40) recent.removeFirst()
                        }
                        output.offer(line)
                    }
                }
            } catch (_: Exception) { } finally { output.offer("__UCI_EOF__") }
        }.apply { isDaemon = true; name = "Komaro-UCI" }.start()
        send("uci")
        await("uciok", 5000)
        configure(level)
        send("isready")
        await("readyok", 5000)
        ready = true
        currentLevel = level
    }

    private fun configure(level: StockfishLevel) {
        send("setoption name UCI_LimitStrength value true")
        send("setoption name UCI_Elo value ${level.elo}")
        send("setoption name Skill Level value ${level.skill}")
        send("setoption name Threads value 1")
        send("setoption name Hash value 64")
    }

    private fun send(line: String) {
        writer?.apply { write(line); newLine(); flush() }
    }

    private fun await(prefix: String, timeoutMs: Long): String? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val line = output.poll(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS) ?: continue
            if (line == "__UCI_EOF__") { output.offer(line); return null }
            if (line.startsWith(prefix)) return line
        }
        return null
    }

    private fun nextLine(timeoutMs: Long): String? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val line = output.poll(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS) ?: continue
            if (line == "__UCI_EOF__") { output.offer(line); return null }
            return line
        }
        return null
    }

    private fun prepare(level: StockfishLevel) {
        val alive = process?.isAlive == true
        if (!alive || !ready) {
            stop()
            start(level)
        } else if (level != currentLevel) {
            configure(level)
            send("isready")
            await("readyok", 5000)
            currentLevel = level
        }
        send("ucinewgame")
        send("isready")
        await("readyok", 5000)
    }

    @Synchronized
    fun bestMove(fen: String, level: StockfishLevel): String {
        prepare(level)
        send("position fen $fen")
        val budget = level.timeMs.toLong() + 12_000L
        send("go depth ${level.depth} movetime ${level.timeMs}")
        val deadline = System.currentTimeMillis() + budget
        while (System.currentTimeMillis() < deadline) {
            val line = nextLine(deadline - System.currentTimeMillis()) ?: break
            if (line.startsWith("bestmove ")) {
                val move = line.trim().split(Regex("\\s+")).getOrNull(1).orEmpty()
                if (move.length >= 4 && move != "(none)") return move
                break
            }
        }
        val tail = synchronized(recent) { recent.takeLast(8).joinToString(" | ") }
        error("Stockfish returned no move. Output: $tail")
    }

    @Synchronized
    fun analyze(fen: String, depth: Int, timeMs: Int): Int {
        prepare(StockfishLevel.L8)
        send("setoption name Skill Level value 20")
        send("setoption name UCI_LimitStrength value false")
        send("position fen $fen")
        send("go depth $depth movetime $timeMs")
        val deadline = System.currentTimeMillis() + timeMs + 12_000L
        var score = 0
        while (System.currentTimeMillis() < deadline) {
            val line = nextLine(deadline - System.currentTimeMillis()) ?: break
            if (line.startsWith("info") && line.contains(" score cp ")) {
                val part = line.substringAfter(" score cp ").substringBefore(' ')
                score = part.toIntOrNull() ?: score
            }
            if (line.startsWith("bestmove ")) break
        }
        return score
    }

    fun stop() {
        runCatching { send("quit") }
        runCatching { writer?.close() }
        process?.destroy()
        process = null
        writer = null
        output.clear()
        ready = false
    }
}
