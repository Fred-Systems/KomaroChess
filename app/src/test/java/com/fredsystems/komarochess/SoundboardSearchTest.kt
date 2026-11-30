package com.fredsystems.komarochess

import com.fredsystems.komarochess.audio.Clip
import com.fredsystems.komarochess.audio.ClipCategory
import com.fredsystems.komarochess.audio.CommentatorLibrary
import com.fredsystems.komarochess.audio.SoundboardSearch
import com.fredsystems.komarochess.data.ClipPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SoundboardSearchTest {
    private fun clip(id: String, key: String, category: ClipCategory, phrase: String? = null) = Clip(
        id, key, "$key.ogg", File("/tmp/$key.ogg"), category, phrase
    )

    private val libraries = listOf(
        CommentatorLibrary("dmitri", "Dmitri Komarov", listOf(
            clip("dmitri", "e4", ClipCategory.MOVE, "very nice"),
            clip("dmitri", "check", ClipCategory.CHECK, "check!")
        ), true, 100),
        CommentatorLibrary("maurice", "Maurice Ashley", listOf(
            clip("maurice", "O-O", ClipCategory.CASTLING)
        ), true, 100)
    )

    @Test fun searchesByRecordingName() {
        val found = SoundboardSearch.filter(libraries, emptyMap(), "check", "all", null, "ALL")
        assertEquals(1, found.size)
        assertEquals("check", found.first().key)
    }

    @Test fun searchesByPhraseAndCategory() {
        assertEquals(1, SoundboardSearch.filter(libraries, emptyMap(), "very nice", "all", null, "ALL").size)
        assertEquals(1, SoundboardSearch.filter(libraries, emptyMap(), "castling", "all", null, "ALL").size)
    }

    @Test fun searchesByCommentatorName() {
        val found = SoundboardSearch.filter(libraries, emptyMap(), "ashley", "all", null, "ALL")
        assertEquals(1, found.size)
        assertEquals("maurice", found.first().commentatorId)
    }

    @Test fun favoritesFilterUsesIndependentPerCommentatorRatings() {
        val prefs = mapOf(
            "dmitri|e4|e4.ogg" to ClipPreference("dmitri|e4|e4.ogg", rating = 1, favorite = true),
            "maurice|O-O|O-O.ogg" to ClipPreference("maurice|O-O|O-O.ogg", rating = -1)
        )
        val favorites = SoundboardSearch.filter(libraries, prefs, "", "all", null, "FAVORITES")
        assertEquals(1, favorites.size)
        assertEquals("dmitri", favorites.first().commentatorId)
    }

    @Test fun popularAndRecentSortingWorks() {
        val prefs = mapOf(
            "dmitri|e4|e4.ogg" to ClipPreference("dmitri|e4|e4.ogg", playCount = 9, lastPlayedAt = 100),
            "maurice|O-O|O-O.ogg" to ClipPreference("maurice|O-O|O-O.ogg", playCount = 2, lastPlayedAt = 500)
        )
        assertEquals("e4", SoundboardSearch.filter(libraries, prefs, "", "all", null, "POPULAR").first().key)
        assertEquals("O-O", SoundboardSearch.filter(libraries, prefs, "", "all", null, "RECENT").first().key)
    }

    @Test fun allImportedCommentatorsAreVisible() {
        val all = SoundboardSearch.filter(libraries, emptyMap(), "", "all", null, "ALL")
        assertEquals(3, all.size)
        assertTrue(all.map { it.commentatorId }.containsAll(listOf("dmitri", "maurice")))
    }
}
