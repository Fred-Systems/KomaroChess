package com.fredsystems.komarochess.audio

import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.ClipPreference
import kotlin.random.Random
import kotlin.math.pow

data class MoveContext(
    val san: String,
    val uci: String,
    val isCapture: Boolean = false,
    val isCheck: Boolean = false,
    val isCheckmate: Boolean = false,
    val isCastle: Boolean = false,
    val isPromotion: Boolean = false,
    val isGameStart: Boolean = false,
    val isGameEnd: Boolean = false,
    val endState: String = "",
    val isOpening: Boolean = false,
    val ply: Int = 1,
    val evaluationSwingCp: Int = 0,
    val fenBefore: String = "",
    val fenAfter: String = ""
)

data class CommentaryLogEntry(
    val ply: Int,
    val san: String,
    val commentatorId: String,
    val label: String,
    val clip: Clip,
    val fenBefore: String,
    val fenAfter: String,
    val at: Long = System.currentTimeMillis()
)

class CommentarySelector(
    private val preferences: Map<String, ClipPreference>,
    private val random: Random = Random.Default
) {
    fun candidateKeys(ctx: MoveContext): List<Pair<String, Float>> {
        val san = ctx.san.replace(Regex("[#+]"), "").trim()
        val out = mutableListOf<Pair<String, Float>>()
        fun add(key: String, weight: Float) {
            if (key.isNotBlank()) out += key to weight
        }
        when {
            ctx.isGameEnd -> {
                when (ctx.endState) {
                    "checkmate" -> add("checkmate", 8f)
                    "stalemate", "draw" -> add("draw", 8f)
                    "resign" -> add("resign", 8f)
                    "timeout", "time out" -> add("flag", 8f)
                }
                add("signoff", 3f)
            }
            ctx.isCheckmate -> { add("checkmate", 8f); add(san, 5f) }
            ctx.isCheck -> { add("check", 5f); add(san, 5f) }
            ctx.isCastle -> {
                val destination = ctx.uci.getOrNull(2)?.lowercaseChar()
                val short = destination == 'g'
                add(if (short) "O-O" else "O-O-O", 8f)
                add("castle", 1f)
            }
            ctx.isCapture -> {
                add(san, 6f)
                val piece = san.firstOrNull()?.takeIf { it in "KQRBN" }?.toString().orEmpty()
                add("${piece}x", 2.5f)
                add("x", 2f)
            }
            ctx.isPromotion -> { add(san, 5f); add("long", 0.8f) }
            ctx.isOpening && ctx.ply <= 12 -> { add(san, 5f); add("start", 1f) }
            else -> add(san, 5f)
        }
        add("excellent", 0.7f)
        add("brilliant", 0.5f)
        add("blunder", 0.5f)
        add("mistake", 0.5f)
        add("misc", 0.8f)
        add("fill", 0.6f)
        return out
    }

    fun choose(library: CommentatorLibrary, ctx: MoveContext, recentKeys: List<String>): Clip? {
        if (library.clips.isEmpty()) return null
        val weighted = mutableListOf<Pair<Clip, Float>>()
        candidateKeys(ctx).forEach { (key, base) ->
            val group = library.clipsByKey[key].orEmpty()
            val usable = if (group.any { it.singleOnly }) listOf(group.first()) else group
            usable.forEach { clip ->
                val pref = preferences[clip.prefKey]
                var weight = base
                when (pref?.rating) {
                    1 -> weight *= 3f
                    -1 -> weight *= 0.1f
                }
                if (pref?.favorite == true) weight *= 1.5f
                val repeats = recentKeys.count { it == clip.key }
                if (repeats > 0) weight *= (0.12f).pow(repeats.toFloat())
                weighted += clip to weight
            }
        }
        if (weighted.isEmpty()) return null
        val total = weighted.sumOf { it.second.toDouble() }
        var roll = random.nextDouble(total)
        for ((clip, weight) in weighted) {
            roll -= weight
            if (roll <= 0.0) return clip
        }
        return weighted.last().first
    }

    companion object {
        fun chooseCommentator(settings: AppSettings, enabled: List<String>, rotationIndex: Int): String? {
            val pool = enabled.filter { it in settings.enabledCommentators }
            if (pool.isEmpty()) return null
            return when (settings.commentaryMode) {
                com.fredsystems.komarochess.data.CommentaryMode.SILENT -> null
                com.fredsystems.komarochess.data.CommentaryMode.SINGLE ->
                    if (settings.selectedCommentator in pool) settings.selectedCommentator else pool.firstOrNull()
                com.fredsystems.komarochess.data.CommentaryMode.RANDOM -> pool.random()
                com.fredsystems.komarochess.data.CommentaryMode.ROTATION -> pool[rotationIndex % pool.size]
            }
        }
    }
}
