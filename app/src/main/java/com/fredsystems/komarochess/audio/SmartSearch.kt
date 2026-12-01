package com.fredsystems.komarochess.audio

import kotlin.math.abs

object SmartSearch {
    private fun normalize(s: String) = s.lowercase()
        .replace(Regex("[^a-z0-9+#\\- ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun distance(a: String, b: String): Int {
        if (abs(a.length - b.length) > 3) return 99
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            for (j in 0..b.length) prev[j] = cur[j]
        }
        return prev[b.length]
    }

    fun score(clip: Clip, query: String, commentatorName: String): Int {
        val q = normalize(query)
        if (q.isEmpty()) return 1
        val text = normalize(clip.searchText + " " + commentatorName)
        if (text.contains(q)) return 100
        val tokens = q.split(' ').filter { it.length >= 2 }
        if (tokens.isEmpty()) return 0
        var total = 0
        tokens.forEach { token ->
            val words = text.split(' ')
            val exact = words.any { it == token }
            val prefix = words.any { it.startsWith(token) && it.length > token.length }
            val containsAny = words.any { it.contains(token) }
            val typo = words.any { it.length >= 4 && distance(it, token) <= 2 }
            total += when {
                exact -> 40
                prefix -> 25
                containsAny -> 15
                typo -> 8
                else -> -20
            }
        }
        return total
    }

    fun rank(clips: List<Clip>, query: String, nameOf: (String) -> String): List<Clip> {
        if (query.isBlank()) return clips
        return clips.mapNotNull { clip ->
            val s = score(clip, query, nameOf(clip.commentatorId))
            if (s > 0) clip to s else null
        }.sortedByDescending { it.second }.map { it.first }
    }
}
