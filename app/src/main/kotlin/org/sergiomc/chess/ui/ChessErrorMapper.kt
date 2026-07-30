package org.sergiomc.chess.ui

import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText

object ChessErrorMapper {
    fun getErrorMessage(errorCode: String?, uiLanguage: AppLanguage): String {
        return when (errorCode) {
            "ERR_MAX_VOTES_REACHED" -> t(uiLanguage, "err_max_votes_reached")
            "ERR_GAME_NOT_ACTIVE" -> t(uiLanguage, "err_game_not_active")
            "ERR_CANNOT_JOIN_BOT_TEAM" -> t(uiLanguage, "err_cannot_join_bot_team")
            "ERR_SPECTATOR_CANNOT_VOTE" -> t(uiLanguage, "err_spectator_cannot_vote")
            "ERR_NO_PLAYERS_IN_OPPOSITE_TEAM" -> t(uiLanguage, "err_no_players_in_opposite_team")
            "ERR_GAME_ALREADY_STARTED" -> t(uiLanguage, "err_game_already_started")
            "ERR_GAME_NOT_STARTED" -> t(uiLanguage, "err_game_not_started")
            "ERR_TIMER_NOT_ACTIVE" -> t(uiLanguage, "err_timer_not_active")
            "ERR_NO_VOTES_TO_CLOSE" -> t(uiLanguage, "err_no_votes_to_close")
            "ERR_VOTE_ROUND_CLOSED" -> t(uiLanguage, "err_vote_round_closed")
            "ERR_SPECTATOR_CANNOT_RESIGN" -> t(uiLanguage, "err_spectator_cannot_resign")
            "ERR_NOT_YOUR_TEAM_TURN" -> t(uiLanguage, "err_not_your_team_turn")
            "ERR_NOT_OPPONENT_TEAM" -> t(uiLanguage, "err_not_opponent_team")
            "ERR_NEED_PLAYERS_IN_BOTH_TEAMS" -> t(uiLanguage, "err_need_players_in_both_teams")
            "ERR_GAME_NOT_JOINABLE" -> t(uiLanguage, "err_game_not_joinable")
            "ERR_VOTING_STILL_OPEN" -> t(uiLanguage, "err_voting_still_open")
            else -> errorCode ?: t(uiLanguage, "error_generic")
        }
    }

    private fun t(uiLanguage: AppLanguage, key: String): String {
        return UiText.t(uiLanguage, key)
    }
}
