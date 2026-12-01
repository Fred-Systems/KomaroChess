package com.fredsystems.komarochess.chess

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.move.Move

object SanGenerator {
    fun generate(board: Board, move: Move): String {
        val piece = board.getPiece(move.from)
        val type = piece.name.substringAfter('_')
        val isPawn = type == "PAWN"
        val capture = board.getPiece(move.to) != Piece.NONE ||
            (isPawn && move.from.file != move.to.file && board.getEnPassant() == move.to)
        val sb = StringBuilder()

        if (type == "KING" && kotlin.math.abs(move.from.ordinal - move.to.ordinal) == 2) {
            sb.append(if (move.to.ordinal > move.from.ordinal) "O-O" else "O-O-O")
        } else {
            if (!isPawn) sb.append(letter(type))
            if (!isPawn) {
                val rivals = board.legalMoves().filter {
                    it.to == move.to && it.from != move.from && board.getPiece(it.from).name.endsWith(type)
                }
                when {
                    rivals.isEmpty() -> Unit
                    rivals.none { it.from.file == move.from.file } -> sb.append(move.from.file.notation.lowercase())
                    rivals.none { it.from.rank == move.from.rank } -> sb.append(move.from.rank.notation)
                    else -> sb.append(move.from.file.notation.lowercase()).append(move.from.rank.notation)
                }
            } else if (capture) {
                sb.append(move.from.file.notation.lowercase())
            }
            if (capture) sb.append('x')
            sb.append(move.to.toString().lowercase())
            if (move.promotion != Piece.NONE) {
                sb.append('=').append(letter(move.promotion.name.substringAfter('_')))
            }
        }
        if (board.doMove(move)) {
            if (board.isMated()) sb.append('#') else if (board.isKingAttacked()) sb.append('+')
            board.undoMove()
        }
        return sb.toString()
    }

    private fun letter(type: String) = when (type) {
        "KNIGHT" -> 'N'
        "KING" -> 'K'
        "QUEEN" -> 'Q'
        "ROOK" -> 'R'
        "BISHOP" -> 'B'
        "PAWN" -> 'P'
        else -> type.firstOrNull() ?: '?'
    }
}
