package com.fredsystems.komarochess

import com.fredsystems.komarochess.chess.SanGenerator
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessRulesTest {
    private fun moveFor(b: Board, from: Square, to: Square, promoChar: Char? = null): Move {
        val promo = if (promoChar == null) Piece.NONE else {
            val white = b.sideToMove == Side.WHITE
            when (promoChar.lowercaseChar()) {
                'q' -> if (white) Piece.WHITE_QUEEN else Piece.BLACK_QUEEN
                'r' -> if (white) Piece.WHITE_ROOK else Piece.BLACK_ROOK
                'b' -> if (white) Piece.WHITE_BISHOP else Piece.BLACK_BISHOP
                else -> if (white) Piece.WHITE_KNIGHT else Piece.BLACK_KNIGHT
            }
        }
        return b.legalMoves().first { it.from == from && it.to == to && it.promotion == promo }
    }

    private fun apply(b: Board, uci: String) {
        val from = Square.valueOf(uci.substring(0, 2).uppercase())
        val to = Square.valueOf(uci.substring(2, 4).uppercase())
        val m = moveFor(b, from, to, uci.getOrNull(4))
        assertTrue("Illegal move $uci", b.doMove(m))
    }

    private fun position(vararg uci: String): Board = Board().apply { uci.forEach { apply(this, it) } }

    @Test fun startingPositionHasTwentyLegalMoves() = assertEquals(20, Board().legalMoves().size)

    @Test fun castlingSan() {
        val b = position("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6")
        assertEquals("O-O", SanGenerator.generate(b, moveFor(b, Square.E1, Square.G1)))
    }

    @Test fun enPassantIsLegal() {
        val b = position("e2e4", "a7a6", "e4e5", "d7d5")
        assertTrue(b.legalMoves().any { it.toString().equals("e5d6", true) })
    }

    @Test fun promotionIsLegal() {
        val b = Board().apply { loadFromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1") }
        assertTrue(b.doMove(moveFor(b, Square.A7, Square.A8, 'q')))
        assertEquals(Piece.WHITE_QUEEN, b.getPiece(Square.A8))
    }

    @Test fun checkmateIsDetected() {
        assertTrue(position("f2f3", "e7e5", "g2g4", "d8h4").isMated())
    }

    @Test fun sanIncludesCapture() {
        val b = position("e2e4", "d7d5")
        assertEquals("exd5", SanGenerator.generate(b, moveFor(b, Square.E4, Square.D5)))
    }

    @Test fun knightSanUsesN() {
        val b = position("e2e4", "e7e5")
        assertEquals("Nf3", SanGenerator.generate(b, moveFor(b, Square.G1, Square.F3)))
        val c = position("g1f3", "e7e5", "g2g3")
        assertEquals("Nc6", SanGenerator.generate(c, moveFor(c, Square.B8, Square.C6)))
    }

    @Test fun illegalMoveIsRejected() {
        val b = Board()
        assertTrue(b.legalMoves().none { it.toString().equals("e2e5", true) })
    }
}
