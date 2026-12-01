package com.fredsystems.komarochess.audio

import com.fredsystems.komarochess.data.ClipPreference

object SoundboardSearch {
    fun filter(
        libraries: List<CommentatorLibrary>,
        preferences: Map<String, ClipPreference>,
        query: String,
        commentator: String,
        category: ClipCategory?,
        filter: String
    ): List<Clip> {
        val q = query.trim().lowercase()
        val scoped = libraries.filter { it.installed }.flatMap { it.clips }.filter { clip ->
            val pref = preferences[clip.prefKey]
            (commentator == "all" || clip.commentatorId == commentator) &&
                (category == null || clip.category == category) &&
                (filter != "FAVORITES" || pref?.favorite == true)
        }
        val result = if (q.isEmpty()) scoped else SmartSearch.rank(scoped, q) { CommentatorCatalog.nameOf(it) }
        return when (filter) {
            "RECENT" -> result.sortedByDescending { preferences[it.prefKey]?.lastPlayedAt ?: 0 }
            "POPULAR" -> result.sortedByDescending { preferences[it.prefKey]?.playCount ?: 0 }
            else -> result
        }
    }
}
