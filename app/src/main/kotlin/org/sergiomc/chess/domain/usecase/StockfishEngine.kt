package org.sergiomc.chess.domain.usecase

import android.content.Context
import com.ni75.stockfish.Stockfish
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StockfishEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val stockfish = Stockfish()

    suspend fun getBestMove(fen: String, level: Int): String? = withContext(Dispatchers.Default) {
        try {
            stockfish.start()
            stockfish.sendCommand("uci")
            stockfish.sendCommand("setoption name Skill Level value $level")
            stockfish.sendCommand("position fen $fen")
            
            // Skill level 0-20. 
            // We can adjust thinking time based on level if needed, but simple "go depth" or "go movetime" works.
            val moveTime = (level * 50).coerceAtLeast(100) 
            stockfish.sendCommand("go movetime $moveTime")

            var bestMove: String? = null
            while (true) {
                val line = stockfish.readLine() ?: break
                if (line.startsWith("bestmove")) {
                    val parts = line.split(" ")
                    if (parts.size >= 2) {
                        bestMove = parts[1]
                    }
                    break
                }
            }
            stockfish.stop()
            bestMove
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
