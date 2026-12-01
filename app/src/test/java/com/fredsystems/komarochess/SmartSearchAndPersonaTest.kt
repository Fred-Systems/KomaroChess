package com.fredsystems.komarochess

import com.fredsystems.komarochess.audio.Clip
import com.fredsystems.komarochess.audio.ClipCategory
import com.fredsystems.komarochess.audio.SmartSearch
import com.fredsystems.komarochess.engine.Personalities
import com.fredsystems.komarochess.engine.StockfishLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SmartSearchAndPersonaTest {
    private fun clip(key: String, phrase: String? = null) = Clip(
        "dmitri", key, "$key.ogg", File("/tmp/$key.ogg"),
        ClipCategory.MOVE, phrase
    )
    private val clips = listOf(
        clip("e4", "a strong pawn push"),
        clip("Nf3", "developing the knight"),
        clip("check", "careful, check!")
    )
    private val names = mapOf("dmitri" to "Dmitri Komarov")

    @Test fun exactAndTokenSearch() {
        assertEquals("e4", SmartSearch.rank(clips, "e4") { names[it]!! }.first().key)
        assertEquals("Nf3", SmartSearch.rank(clips, "knight") { names[it]!! }.first().key)
    }

    @Test fun typoSearch() {
        val found = SmartSearch.rank(clips, "chek") { names[it]!! }
        assertTrue(found.isNotEmpty())
        assertEquals("check", found.first().key)
    }

    @Test fun multiTokenRanking() {
        val found = SmartSearch.rank(clips, "pawn push") { names[it]!! }
        assertEquals("e4", found.first().key)
    }

    @Test fun commentatorNameSearch() {
        assertEquals(3, SmartSearch.rank(clips, "Komarov") { names[it]!! }.size)
    }

    @Test fun personalitiesHaveDistinctStylesAndElos() {
        val list = Personalities.all
        assertTrue(list.size >= 12)
        assertEquals(12, list.distinctBy { it.id }.size)
        assertTrue(list.first { it.id == "tal" }.aggression > list.first { it.id == "capablanca" }.aggression)
        assertTrue(list.first { it.id == "capablanca" }.solidity > list.first { it.id == "tal" }.solidity)
        assertEquals(12, StockfishLevel.entries.size)
        assertEquals("World Champion", StockfishLevel.L11.label)
    }
}
