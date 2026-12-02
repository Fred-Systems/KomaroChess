package com.fredsystems.komarochess

import com.fredsystems.komarochess.audio.Clip
import com.fredsystems.komarochess.audio.ClipCategory
import com.fredsystems.komarochess.audio.CommentarySelector
import com.fredsystems.komarochess.audio.CommentatorLibrary
import com.fredsystems.komarochess.audio.MoveContext
import com.fredsystems.komarochess.data.AppSettings
import com.fredsystems.komarochess.data.ClipPreference
import com.fredsystems.komarochess.data.CommentaryMode
import com.fredsystems.komarochess.engine.StockfishLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CommentarySelectorTest {
    private fun lib(id: String, vararg keys: String) = CommentatorLibrary(
        id = id,
        name = id,
        clips = keys.map { Clip(id, it, "$it.ogg", File("/tmp/$it.ogg"), ClipCategorizer.categorize(it)) },
        installed = true,
        bytes = 100
    )
    private object ClipCategorizer {
        fun categorize(key: String) = ClipCategory.OTHER
    }

    @Test fun checkContextPrefersCheckClip() {
        val keys = CommentarySelector(emptyMap()).candidateKeys(
            MoveContext(san = "Qh5+", uci = "d1h5", isCheck = true)
        )
        assertTrue("check" in keys.map { it.first })
        assertEquals(true, keys.first { it.first == "check" }.second >= 4f)
    }

    @Test fun ratedDownClipIsRarelyChosen() {
        val library = lib("dmitri", "e4", "misc")
        val prefs = mapOf("dmitri|e4|e4.ogg" to ClipPreference("dmitri|e4|e4.ogg", rating = -1))
        val selector = CommentarySelector(prefs, kotlin.random.Random(1))
        val counts = (1..300).groupingBy {
            selector.choose(library, MoveContext("e4", "e2e4"), emptyList())?.key
        }.eachCount()
        assertTrue("misc should dominate after thumbs down", (counts["misc"] ?: 0) > (counts["e4"] ?: 0))
    }

    @Test fun immediateRepeatIsAvoided() {
        val library = lib("dmitri", "e4", "misc")
        val selector = CommentarySelector(emptyMap(), kotlin.random.Random(2))
        val pick = selector.choose(library, MoveContext("e4", "e2e4"), listOf("e4", "e4"))
        assertNotNull(pick)
        assertEquals("misc", pick!!.key)
    }

    @Test fun castlingKeysDistinguishShortAndLong() {
        val selector = CommentarySelector(emptyMap())
        val shortKeys = selector.candidateKeys(MoveContext("O-O", "e1g1", isCastle = true)).map { it.first }
        val longKeys = selector.candidateKeys(MoveContext("O-O-O", "e1c1", isCastle = true)).map { it.first }
        assert(shortKeys.contains("O-O") && !shortKeys.contains("O-O-O"))
        assert(longKeys.contains("O-O-O") && !longKeys.contains("O-O"))
    }

    @Test fun silentModeSelectsNobody() {
        val s = AppSettings(commentaryMode = CommentaryMode.SILENT)
        assertEquals(null, CommentarySelector.chooseCommentator(s, listOf("dmitri"), 0))
    }

    @Test fun rotationCyclesThroughEnabledVoices() {
        val s = AppSettings(commentaryMode = CommentaryMode.ROTATION, enabledCommentators = setOf("dmitri", "maurice"))
        assertEquals("dmitri", CommentarySelector.chooseCommentator(s, listOf("dmitri", "maurice"), 0))
        assertEquals("maurice", CommentarySelector.chooseCommentator(s, listOf("dmitri", "maurice"), 1))
    }

    @Test fun stockfishLevelsAreDistinctAndOrdered() {
        val levels = StockfishLevel.entries
        assertEquals(12, levels.size)
        assertTrue(levels.zipWithNext().all { (a, b) -> a.skill <= b.skill && a.elo < b.elo })
        assertEquals(StockfishLevel.L4, StockfishLevel.of(4))
    }
}
