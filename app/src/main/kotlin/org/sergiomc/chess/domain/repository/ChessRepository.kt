package org.sergiomc.chess.domain.repository

import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.domain.model.*

interface ChessRepository {
    fun getParticipatedGames(userId: String): Flow<List<ParticipatedGameItem>>
    fun getOpenGames(userTeamIds: List<String> = emptyList()): Flow<List<OpenGameItem>>
    suspend fun createGame(
        name: String,
        team: String,
        voteDurationSec: Int,
        botTeam: String?,
        botLevel: Int? = null,
        restrictedTeamId: String? = null,
        moveSelectionMode: MoveSelectionMode = MoveSelectionMode.RANDOM,
        maxMovesPerPlayer: Int = 1,
        noTimeLimit: Boolean = false,
        blindMode: Boolean = false
    ): Result<CreateGameResponse>
    suspend fun joinGame(gameCode: String, team: String): Result<JoinGameResponse>

    // Game play methods
    fun getGameById(gameId: String): Flow<Result<GameSnapshot>>
    suspend fun submitVote(gameId: String, move: String, voterUid: String? = null): Result<SubmitVoteResponse>
    suspend fun jumpPlayer(gameId: String, userId: String): Result<Unit>
    suspend fun closeVoteRound(gameId: String, force: Boolean = false): Result<Unit>
    suspend fun voteResign(gameId: String): Result<VoteResignResponse>

    suspend fun deleteGame(gameId: String): Result<Unit>
    suspend fun getGameMembers(gameId: String): Result<List<GameMemberItem>>

    fun getGameMoveDescriptions(fen: String): Flow<String?>
    suspend fun saveGameMoveDescription(fen: String, description: String): Result<Unit>
}

data class SubmitVoteResponse(val ok: Boolean, val voteIndex: Int? = null, val maxVotes: Int? = null)
data class VoteResignResponse(val ok: Boolean, val gameFinished: Boolean = false, val winnerTeam: String? = null, val myVote: Boolean = false, val resignCount: Int = 0, val teamSize: Int = 0)

data class GameSnapshot(
    val gameId: String,
    val gameCode: String,
    val fen: String,
    val status: String,
    val turn: String,
    val winner: String?,
    val pgnMoves: List<String>,
    val votes: Map<String, Int>, // move -> voteCount
    val myVote: String?,
    val timeLeftSec: Int,
    val players: Map<String, String>, // uid -> name
    val playerEmails: Map<String, String> = emptyMap(), // uid -> email
    val playerTeams: Map<String, String> = emptyMap(), // uid -> team (white/black)
    val playerJoinedAt: Map<String, Long> = emptyMap(), // uid -> joined timestamp ms
    val currentRoundVotes: Map<String, String> = emptyMap(), // uid -> move
    val roundVotesHistory: List<RoundVoteHistoryItem> = emptyList(),
    val voteRound: Int = 0,
    val createdBy: String = "",
    val voteDeadlineMs: Long? = null,
    val whiteTeamId: String? = null,
    val blackTeamId: String? = null,
    val whitePlayerId: String? = null,
    val blackPlayerId: String? = null,
    val botTeam: String?,
    val botLevel: Int?,
    val moveSelectionMode: MoveSelectionMode = MoveSelectionMode.RANDOM,
    val selectionCandidates: List<String> = emptyList(),
    val maxMovesPerPlayer: Int = 1,
    val resignVotesWhite: List<String> = emptyList(),
    val resignVotesBlack: List<String> = emptyList(),
    val skippedPlayers: List<String> = emptyList(),
    val noTimeLimit: Boolean = false,
    val blindMode: Boolean = false
)


data class CreateGameResponse(val gameId: String, val gameCode: String?)
data class JoinGameResponse(val gameId: String, val playerTeam: String)
