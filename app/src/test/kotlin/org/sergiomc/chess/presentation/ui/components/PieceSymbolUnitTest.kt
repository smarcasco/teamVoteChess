package org.sergiomc.chess.presentation.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import org.sergiomc.chess.domain.model.Piece
import org.sergiomc.chess.domain.model.PieceColor
import org.sergiomc.chess.domain.model.PieceType

class PieceSymbolUnitTest {
    @Test
    fun `pieceSymbol returns white glyphs for white pieces`() {
        val king = Piece(PieceColor.White, PieceType.King)
        val queen = Piece(PieceColor.White, PieceType.Queen)
        val rook = Piece(PieceColor.White, PieceType.Rook)
        val bishop = Piece(PieceColor.White, PieceType.Bishop)
        val knight = Piece(PieceColor.White, PieceType.Knight)
        val pawn = Piece(PieceColor.White, PieceType.Pawn)

        assertEquals("\u2654", pieceSymbol(king))
        assertEquals("\u2655", pieceSymbol(queen))
        assertEquals("\u2656", pieceSymbol(rook))
        assertEquals("\u2657", pieceSymbol(bishop))
        assertEquals("\u2658", pieceSymbol(knight))
        assertEquals("\u2659", pieceSymbol(pawn))
    }

    @Test
    fun `pieceSymbol returns black glyphs for black pieces`() {
        val king = Piece(PieceColor.Black, PieceType.King)
        val queen = Piece(PieceColor.Black, PieceType.Queen)
        val rook = Piece(PieceColor.Black, PieceType.Rook)
        val bishop = Piece(PieceColor.Black, PieceType.Bishop)
        val knight = Piece(PieceColor.Black, PieceType.Knight)
        val pawn = Piece(PieceColor.Black, PieceType.Pawn)

        assertEquals("\u265A", pieceSymbol(king))
        assertEquals("\u265B", pieceSymbol(queen))
        assertEquals("\u265C", pieceSymbol(rook))
        assertEquals("\u265D", pieceSymbol(bishop))
        assertEquals("\u265E", pieceSymbol(knight))
        assertEquals("\u265F", pieceSymbol(pawn))
    }
}

