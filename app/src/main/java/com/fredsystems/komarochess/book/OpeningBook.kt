package com.fredsystems.komarochess.book

import android.content.Context
import com.github.bhlangonijr.chesslib.Board
import kotlin.random.Random

class OpeningBook(private val random: Random = Random.Default) {
    private val tree = mutableMapOf<String, MutableMap<String, Int>>()
    private val fenToPrefix = mutableMapOf<String, String>()

    constructor(context: Context, random: Random = Random.Default) : this(random) {
        val lines = mutableListOf<String>()
        listOf("a", "b", "c", "d", "e").forEach { file ->
            runCatching {
                context.assets.open("book/$file.tsv").bufferedReader().use { reader ->
                    reader.readLine()
                    reader.lineSequence().forEach { lines += it }
                }
            }
        }
        load(lines)
    }

    companion object {
        fun fromPgnLines(lines: List<String>, random: Random = Random.Default): OpeningBook =
            OpeningBook(random).apply { load(lines) }
    }

    private val sanNoise = Regex("\\d+\\.|\\.\\.\\.|1-0|0-1|1/2-1/2|\\*")

    fun load(lines: List<String>) {
        lines.forEach { line ->
            val cols = line.split('\t')
            if (cols.size < 3) return@forEach
            val board = Board()
            val path = mutableListOf<String>()
            fenToPrefix.putIfAbsent(positionKey(board.fen), "")
            sanNoise.replace(cols[2], "").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                .forEach { san ->
                    if (!board.doMove(san)) return@forEach
                    val uci = board.backup.last().move.toString().lowercase()
                    path += uci
                    val prefix = path.dropLast(1).joinToString(" ")
                    val children = tree.getOrPut(prefix) { mutableMapOf() }
                    children[uci] = (children[uci] ?: 0) + 1
                    fenToPrefix.putIfAbsent(positionKey(board.fen), path.joinToString(" "))
                }
        }
    }

    private fun positionKey(fen: String) = fen.split(' ').take(4).joinToString(" ")

    fun size() = tree.size

    fun choose(fen: String, legalUci: List<String>, recent: List<String>, variety: Boolean, randomness: Float = 0.5f): String? {
        val prefix = fenToPrefix[positionKey(fen)] ?: return null
        val children = tree[prefix] ?: return null
        val candidates = children.filter { it.key in legalUci }
        if (candidates.isEmpty()) return null
        val top = candidates.values.maxOrNull() ?: return null
        val best = candidates.filter { it.value >= maxOf(1, (top * 0.55).toInt()) }
        if (!variety || best.size == 1) return best.maxByOrNull { it.value }?.key
        val weighted = best.map { (uci, count) ->
            var weight = Math.pow(count.toDouble(), (1.0 - randomness.coerceIn(0f, 1f) * 0.95).coerceIn(0.05, 1.0))
            if (uci in recent.takeLast(4)) weight *= 0.35
            uci to weight
        }
        val total = weighted.sumOf { it.second }
        var roll = random.nextDouble(total)
        weighted.forEach { (uci, weight) ->
            if (roll <= 0.0 && roll + weight > 0.0) return uci
            roll -= weight
        }
        return weighted.last().first
    }
}
