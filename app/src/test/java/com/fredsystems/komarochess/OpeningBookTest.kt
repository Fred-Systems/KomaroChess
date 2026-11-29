package com.fredsystems.komarochess

import com.fredsystems.komarochess.book.OpeningBook
import com.github.bhlangonijr.chesslib.Board
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpeningBookTest {
    private val lines = listOf(
        "E00\tCatalan Opening\t1. d4 Nf6 2. c4 e6 3. g3",
        "E01\tCatalan Closed\t1. d4 Nf6 2. c4 e6 3. g3 d5",
        "A40\tQueen's Pawn\t1. d4 d5",
        "A00\tAmar Opening\t1. Nh3"
    )
    private val book = OpeningBook.fromPgnLines(lines, kotlin.random.Random(7))

    private fun fen(vararg san: String): String = Board().apply { san.forEach { doMove(it) } }.fen

    @Test fun bookSuggestsStartMove() {
        assertEquals("d2d4", book.choose(fen(), listOf("d2d4", "h3"), emptyList(), false))
    }

    @Test fun bookFollowsThePath() {
        val legal = Board().apply { doMove("d4") }.legalMoves().map { it.toString().lowercase() }
        assertEquals("g8f6", book.choose(fen("d4"), legal, emptyList(), false))
    }

    @Test fun bookStopsOutsideItsLines() {
        assertNull(book.choose(fen("e4", "a6"), listOf("e5"), emptyList(), true))
    }

    @Test fun varietyAvoidsTheMostRecentMoveWhenPossible() {
        val legal = Board().apply { doMove("d4") }.legalMoves().map { it.toString().lowercase() }
        val picks = (1..40).map { book.choose(fen("d4"), legal, listOf("g8f6"), true) }
        assert(picks.any { it == "d7d5" }) { "Expected varied book moves, got ${picks.distinct()}" }
    }
}
