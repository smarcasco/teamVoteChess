package org.sergiomc.chess

import org.sergiomc.chess.data.PgnParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.sergiomc.chess.domain.model.PgnMove
import java.io.BufferedReader
import java.io.StringReader

class PgnParserTest {

    private val parser = PgnParser()

    @Test
    fun testParseSimplePgn() {
        val pgn = """
            [Event "F/S Return Match"]
            [Site "Belgrade, Serbia JUG"]
            [Date "1992.11.04"]
            [Round "29"]
            [White "Fischer, Robert J."]
            [Black "Spassky, Boris V."]
            [Result "1/2-1/2"]

            1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O Be7 6. Re1 b5 7. Bb3 d6 8. c3
            O-O 9. h3 Nb8 10. d4 Nbd7 11. c4 c6 12. cxb5 axb5 13. Nc3 Bb7 14. Bg5 b4
            15. Nb1 h6 16. Bh4 c5 17. dxe5 Nxe4 18. Bxe7 Qxe7 19. exd6 Qf6 20. Nbd2 Nxd6
            21. Nc4 Nxc4 22. Bxc4 Nb6 23. Ne5 Rae8 24. Bxf7+ Rxf7 25. Nxf7 Rxe1+
            26. Qxe1 Kxf7 27. Qe3 Qg5 28. Qxg5 hxg5 29. b3 Ke6 30. a3 Kd6 31. axb4 cxb4
            32. Ra5 Nd5 33. f3 Bc8 34. Kf2 Bf5 35. Ra7 g6 36. Ra6+ Kc5 37. Ke1 Nf4
            38. g3 Nxh3 39. Kd2 Kb5 40. Rd6 Kc5 41. Ra6 Nf2 42. g4 Bd3 43. Re6 1/2-1/2
        """.trimIndent()

        val reader = BufferedReader(StringReader(pgn))
        val games = parser.parse(reader)

        assertEquals(1, games.size)
        val game = games[0]
        // Title format: "$white vs $black ($date)".trim()
        assertEquals("Fischer, Robert J. vs Spassky, Boris V. (1992.11.04)", game.title)
        assertTrue(game.moves.contains(PgnMove("e4")))
        assertTrue(game.moves.contains(PgnMove("e5")))
        assertEquals("Re6", game.moves.last())
    }

    @Test
    fun testParseMultipleGames() {
        val pgn = """
            [White "Player 1"]
            [Black "Player 2"]
            [Date "2023"]
            [Result "1-0"]

            1. e4 e5 2. d4 1-0

            [White "Player 3"]
            [Black "Player 4"]
            [Date "2024"]
            [Result "0-1"]

            1. d4 d5 0-1
        """.trimIndent()

        val reader = BufferedReader(StringReader(pgn))
        val games = parser.parse(reader)

        assertEquals(2, games.size)
        assertEquals("Player 1 vs Player 2 (2023)", games[0].title)
        assertEquals(listOf("e4", "e5", "d4"), games[0].moves)
        assertEquals("Player 3 vs Player 4 (2024)", games[1].title)
        assertEquals(listOf("d4", "d5"), games[1].moves)
    }

    @Test
    fun testCleanMovesWithCommentsAndVariations() {
        val pgn = "1. e4 e5 {This is a comment} 2. Nf3 (2. f4 d5) 2... Nc6 3. Bb5"
        val reader = BufferedReader(StringReader("[White \"W\"]\n[Black \"B\"]\n[Date \"D\"]\n\n$pgn 1-0"))
        val games = parser.parse(reader)
        
        assertEquals(1, games.size)
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6", "Bb5"), games[0].moves)
    }
}
