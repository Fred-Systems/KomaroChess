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
    ): List<Clip> = filterClips(
        libraries.filter { it.installed }.flatMap { it.clips },
        preferences, query, commentator, category, filter
    )

    fun filterClips(
        clips: List<Clip>,
        preferences: Map<String, ClipPreference>,
        query: String,
        commentator: String,
        category: ClipCategory?,
        filter: String
    ): List<Clip> {
        val q = query.trim().lowercase()
        val scoped = clips.filter { clip ->
            val pref = preferences[clip.prefKey]
            (commentator == "all" || clip.commentatorId == commentator) &&
                (category == null || clip.category == category) &&
                (filter != "FAVORITES" || pref?.favorite == true)
        }
        return when {
            q.isNotEmpty() -> SmartSearch.rank(scoped, q) { CommentatorCatalog.nameOf(it) }
            filter == "RECENT" -> scoped.sortedByDescending { preferences[it.prefKey]?.lastPlayedAt ?: 0 }
            filter == "POPULAR" -> scoped.sortedByDescending { preferences[it.prefKey]?.playCount ?: 0 }
            else -> scoped
        }
    }
}
