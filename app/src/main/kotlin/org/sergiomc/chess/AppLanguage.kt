package org.sergiomc.chess

import android.content.Context
import org.sergiomc.chess.domain.model.PieceType
import java.util.Properties

enum class AppLanguage(val code: String) {
    Spanish("es"),
    English("en");

    companion object {
        private const val PREFS_NAME = "votechess_prefs"
        private const val KEY_LAST_LANGUAGE = "last_language_code"
        private const val KEY_USER_LANGUAGE_PREFIX = "user_language_"

        fun fromCode(code: String?): AppLanguage {
            return when (code?.lowercase()) {
                English.code -> English
                else -> Spanish
            }
        }

        fun saveLastLanguage(context: Context, language: AppLanguage) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_LAST_LANGUAGE, language.code).apply()
        }

        fun getLastLanguage(context: Context): AppLanguage {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val code = prefs.getString(KEY_LAST_LANGUAGE, null) ?: English.code
            return fromCode(code)
        }

        fun saveLanguageForUser(context: Context, email: String, language: AppLanguage) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_USER_LANGUAGE_PREFIX + email, language.code).apply()
        }

        fun getLanguageForUser(context: Context, email: String): AppLanguage? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val code = prefs.getString(KEY_USER_LANGUAGE_PREFIX + email, null) ?: return null
            return fromCode(code)
        }
    }
}

object UiText {
    private var initialized = false
    private val esTexts: MutableMap<String, String> = mutableMapOf()
    private val enTexts: MutableMap<String, String> = mutableMapOf()

    private val fallbackTexts: Map<String, String> = mapOf(
        "language_name.es" to "Español",
        "language_name.en" to "English",
        "piece_pawn" to "Pawn",
        "piece_knight" to "Knight",
        "piece_bishop" to "Bishop",
        "piece_rook" to "Rook",
        "piece_queen" to "Queen",
        "piece_king" to "King",
        "never" to "Never",
        "guess_hint" to "Hint: %s at %s",
        "email" to "Email",
        "password" to "Password",
        "new_password" to "New password",
        "new_password_hint" to "Leave blank to keep current password",
        "current_password" to "Current password",
        "confirm_password" to "Confirm password",
        "change_password" to "Change password",
        "change_password_title" to "Change password",
        "login" to "Login",
        "anonymous_access" to "Anonymous Access",
        "create_user" to "Create User",
        "modify_user" to "Modify User",
        "modify_user_title" to "Modify User",
        "save_changes" to "Save Changes",
        "language" to "Language",
        "register_title" to "User Register",
        "valid_email" to "Please enter a valid email",
        "password_length" to "Password must be at least 6 characters",
        "name" to "Name",
        "last_name" to "Last Name",
        "clear" to "Clear",
        "cancel" to "Cancel",
        "logged_user" to "Logged user: %s",
        "create_game" to "Create Game",
        "find_game" to "Find Game",
        "joining_game" to "Joining game...",
        "game_code_label" to "Game code",
        "join_team_label" to "Team",
        "team_white" to "White",
        "team_black" to "Black",
        "team_spectator" to "Spectator",
        "logout" to "Logout",
        "logout_question" to "Do you want to log out?",
        "recover_password_title" to "Recover Password",
        "recover_password_question" to "Do you want to recover your password?",
        "recover_password_yes" to "Yes, recover",
        "recover_password_sent" to "We have sent you an email to recover your password.",
        "register_success" to "User created successfully. Check your email to verify it.",
        "register_success_title" to "Registration complete!",
        "email_not_verified_title" to "Email not verified",
        "email_not_verified" to "Your email is not verified. Check your inbox or request a new verification email.",
        "resend_verification" to "Resend email",
        "verification_email_sent" to "Verification email sent. Check your inbox.",
        "login_need_fields" to "Enter email and password to sign in.",
        "auth_invalid_email" to "Email format is invalid.",
        "auth_user_not_found" to "No account exists with this email.",
        "auth_bad_credentials" to "Invalid credentials",
        "auth_wrong_password" to "Email or password is incorrect.",
        "auth_user_disabled" to "This account is disabled.",
        "auth_email_in_use" to "There is already an account with this email.",
        "auth_weak_password" to "Password is too weak. Use at least 6 characters.",
        "auth_too_many_requests" to "Too many attempts. Please wait and try again.",
        "auth_network" to "No internet connection. Check your network and try again.",
        "auth_operation_not_allowed" to "Email/password sign-in is not enabled in Firebase. Enable it in Authentication > Sign-in method.",
        "auth_operation_not_allowed_anonymous" to "Anonymous access is not enabled in Firebase. Enable it in Authentication > Sign-in method.",
        "auth_login_default" to "Could not sign in. Please try again.",
        "auth_register_default" to "Could not create account. Please try again.",
        "auth_verify_email_sent" to "We sent a verification email to %s. Verify it before signing in.",
        "auth_email_not_verified" to "Your email is not verified yet. Check your inbox and try again.",
        "auth_anonymous_default" to "Could not sign in anonymously. Please try again.",
        "reset_password" to "Reset Password",
        "turn_white" to "Turn: White",
        "turn_black" to "Turn: Black",
        "check" to "Check!",
        "checkmate_winner" to "Checkmate! %s wins",
        "side_white" to "White",
        "side_black" to "Black",
        "undo" to "Undo",
        "reset" to "Reset",
        "exit" to "Exit",
        "settings" to "Settings",
        "board_settings" to "Board Settings",
        "creating_game" to "Creating game...",
        "online_game" to "Online game",
        "game_code" to "Game code: %s",
        "game_name" to "Game: %s",
        "game_name_label" to "Game name (optional)",
        "game_name_placeholder" to "e.g. Tournament match",
        "game_name_no_name" to "NO NAME",
        "my_games_col_name" to "Name",
        "piece_size" to "Piece size: %s sp",
        "white_pieces_color" to "White pieces color",
        "black_pieces_color" to "Black pieces color",
        "light_squares" to "Light squares",
        "dark_squares" to "Dark squares",
        "close" to "Close",
        "create_game_error" to "Could not create game. Please try again.",
        "join_game_need_code" to "Enter a game code.",
        "join_game_invalid_code" to "Game code format is invalid.",
        "join_game_not_found" to "Game not found.",
        "join_game_closed" to "This game is no longer active.",
        "join_game_auth_required" to "You must be signed in to join a game.",
        "join_game_error" to "Could not join game. Please try again.",
        "online_round" to "Round: %s",
        "your_team" to "Your team: %s",
        "last_move" to "Last move: %s",
        "time_remaining" to "Time left: %s s",
        "vote_wait_turn" to "It is not your team turn.",
        "vote_wait_opponent" to "Waiting for players in the opposite team.",
        "vote_spectator_blocked" to "Spectators cannot vote.",
        "vote_already_submitted" to "You already voted in this round.",
        "vote_view_after_vote" to "You can see team votes after you vote.",
        "team_votes" to "Team votes",
        "team_votes_no_others" to "No votes from other teammates yet.",
        "round_votes_history" to "Round vote history",
        "round_votes_history_empty" to "No move history available for this game.",
        "round_votes_history_no_votes" to "No votes recorded in this round.",
        "round_votes_history_round" to "Round %s: %s",
        "online_sync_error" to "Could not sync game state.",
        "creator_controls" to "Creator controls",
        "round_controls" to "Round controls",
        "members" to "Members",
        "members_title" to "Game Members",
        "members_white" to "White",
        "members_black" to "Black",
        "members_none" to "No players",
        "members_pending" to "pending",
        "round_duration" to "Round duration: %s s",
        "next_vote_duration" to "Next round duration: %s s",
        "game_not_started" to "Game has not started yet.",
        "start_game" to "Start game",
        "starting_game" to "Starting game...",
        "start_game_need_teams" to "At least one player is required on both teams to start.",
        "game_started" to "Game started. Round 1 is now open.",
        "refresh" to "Refresh",
        "refreshing" to "Refreshing...",
        "refresh_updated" to "Game updated.",
        "refresh_waiting_start" to "Waiting for creator to start the game.",
        "close_round" to "Close round",
        "closing_round" to "Closing round...",
        "close_round_not_ready" to "Voting is still open.",
        "close_round_creator_only" to "Only the game creator can close the round.",
        "close_round_closer_only" to "Only the assigned player for this team can close the round.",
        "close_round_closer_missing" to "No player assigned yet to close this team round.",
        "close_round_error" to "Could not close round. Please try again.",
        "game_finished_title" to "END OF GAME",
        "game_finished_winner" to "%s team wins",
        "game_finished_draw" to "Game ended in a draw",
        "game_finished_draw_with_reason" to "Game ended in a draw (%s)",
        "game_finished_members" to "Winning team members:",
        "draw_reason_stalemate" to "stalemate",
        "draw_reason_threefold_repetition" to "threefold repetition",
        "draw_reason_insufficient_material" to "insufficient material",
        "draw_reason_fifty_move" to "fifty-move rule",
        "draw_reason_draw" to "draw",
        "round_closed_with_move" to "Round closed. Selected move: %s",
        "round_closed_without_move" to "Round closed. No votes this round.",
        "round_closed_no_votes_forfeit" to "Round closed without votes. The team to move loses the game.",
        "vote_submitted" to "Vote submitted: %s",
        "vote_submitted_multi" to "Vote %d of %d submitted: %s",
        "vote_error" to "Could not submit vote. Please try again.",
        "user_update_success" to "User profile updated.",
        "user_update_error" to "Could not update user profile. Please try again.",
        "user_update_password_error" to "Could not change password. Sign in again and retry.",
        "password_change_need_fields" to "Fill in all password fields.",
        "password_change_mismatch" to "New password and confirmation do not match.",
        "password_change_wrong_current" to "Current password is incorrect.",
        "password_change_success" to "Password updated successfully.",
        "password_change_error" to "Could not change password. Please try again.",
        "password_change_not_available" to "Password change is only available for email accounts.",
        "bot_opponent" to "Bot opponent",
        "bot_game_label" to "Bot game (bot: %s)",
        "bot_turn_creator_label" to "Bot's turn - move the bot",
        "join_game_bot_team" to "You cannot join as the bot team.",
        "start_game_need_human_team" to "At least one player is required on your team to start.",
        "bot_member" to "\uD83E\uDD16 Bot",
        "bot_level_label" to "Bot Level",
        "bot_level_1" to "Level 1 - Very Easy",
        "bot_level_2" to "Level 2 - Easy",
        "bot_level_3" to "Level 3 - Medium",
        "bot_level_4" to "Level 4 - Hard",
        "bot_level_5" to "Level 5 - Professional",
        "mode_vs_humans_random" to "Vs Humans (random tie-break)",
        "mode_vs_humans_opponent" to "Vs Humans (opponent selects tie-break)",
        "mode_vs_bot" to "Vs Bot",
        "history_live" to "Live",
        "history_round_label" to "Round %s",
        "history_round_votes_title" to "Round %s votes",
        "my_games_title" to "My games",
        "my_games_loading" to "Loading games...",
        "my_games_empty" to "No games found.",
        "my_games_error" to "Could not load your games.",
        "my_active_games_title" to "Active games",
        "my_active_games_empty" to "No active games.",
        "my_games_col_code" to "Game code",
        "my_games_col_date" to "Date",
        "my_games_col_result" to "Result",
        "my_games_result_active" to "In progress",
        "my_games_result_draw" to "Draw",
        "my_games_result_win" to "Win",
        "my_games_result_lose" to "Loss",
        "my_games_result_winner_team" to "Winner: %s",
        "messages" to "Messages",
        "messages_title" to "Messages",
        "messages_from" to "User",
        "messages_subject" to "Subject",
        "messages_empty" to "No messages.",
        "messages_new" to "New message",
        "messages_delete" to "Delete",
        "messages_reply" to "Reply",
        "messages_delete_confirm" to "Delete selected messages?",
        "messages_delete_error" to "Could not delete messages. Please try again.",
        "messages_compose_to" to "Recipient (email)",
        "messages_compose_user_not_found" to "No user found with that email.",
        "messages_compose_body" to "Message",
        "messages_compose_send" to "Send",
        "messages_compose_sending" to "Sending...",
        "messages_send_error" to "Could not send message.",
        "messages_load_error" to "Could not load messages.",
        "team_chat" to "Team Chat",
        "team_chat_title" to "Chat - %s",
        "team_chat_placeholder" to "Write a message...",
        "team_chat_send" to "Send",
        "team_chat_sending" to "Sending...",
        "team_chat_empty" to "No messages yet.",
        "team_chat_error" to "Could not send message.",
        "team_chat_me" to "Me",
        "open_games_title" to "Open games",
        "open_games_loading" to "Searching games...",
        "open_games_empty" to "No open games available.",
        "open_games_error" to "Could not load open games.",
        "open_games_col_name" to "Name",
        "open_games_col_code" to "Code",
        "guess_moves" to "Guess moves",
        "guess_moves_desc" to "Load your own PGN file to analyze or guess moves.",
        "play" to "Play",
        "guess_mode_title" to "Guess moves",
        "guess_mode_score" to "Correct: %d, Wrong: %d",
        "guess_mode_progress" to "Move %d of %d",
        "guess_mode_progress_no_total" to "Move %d",
        "guess_mode_correct" to "Correct! (%s)",
        "guess_mode_wrong" to "Incorrect: %s",
        "guess_mode_retry_title" to "Incorrect move",
        "guess_mode_retry_message" to "Do you want to try again?",
        "guess_mode_retry_yes" to "Yes",
        "guess_mode_retry_no" to "No, show solution",
        "guess_mode_failed_info" to "The correct move was %s.",
        "guess_mode_played" to "Played: %s",
        "select_pgn" to "Select PGN",
        "premium_title" to "Premium Required",
        "premium_message" to "This feature requires a Premium subscription.",
        "premium_features" to "Upgrade to Premium to see solutions for more than 10 moves and unlock all visual themes.",
        "premium_buy_button" to "Buy Premium",
        "coins_label" to "Coins: %d",
        "buy_coins" to "Buy Coins",
        "watch_ad_coins" to "Watch Ad for 50 Coins",
        "coin_pack_1" to "1,000 Coins (1€)",
        "coin_pack_2" to "15,000 Coins (10€)",
        "coin_pack_3" to "100,000 Coins (50€)",
        "cost_create_game" to "Create Game (20 coins)",
        "cost_join_game" to "Join Game (5 coins)",
        "cost_guess_mode" to "Guess Mode (10 coins)",
        "insufficient_coins" to "Insufficient coins. You need %d coins.",
        "confirm_action_cost" to "This action will cost %d coins. Do you want to continue?",
        "temp_premium_unlock" to "Try Premium for 1 hour",
        "temp_premium_active" to "Trial active – expires in %s",
        "temp_premium_expired" to "Trial has expired",
        "guess_limit_reached" to "Daily limit reached: 3 games per day for free users.",
        "upload_pgn" to "Open PGN file",
        "loading_pgn" to "Loading PGN...",
        "premium_limit_online_games" to "Free users can only have 3 active games they created.",
        "num_games" to "Games found: %d",
        "game_number_label" to "Game number (1-%d)",
        "guess_mode_guess_white" to "Guess moves for White",
        "guess_mode_guess_black" to "Guess moves for Black",
        "guess_mode_guess_both" to "Guess moves for Both",
        "free_play" to "FREE PLAY",
        "attention" to "Attention",
        "join" to "Join",
        "confirm" to "Confirm",
        "create_game_title" to "Create New Game",
        "vote_duration" to "Vote Duration",
        "select_team" to "Select Team",
        "guess_mode_subtitle" to "Guess the next move from famous games",
        "guess_mode_options" to "Guess Mode Options",
        "select_guess_side" to "Select side to guess:",
        "side_both" to "Both",
        "num_moves" to "%d moves",
        "join_game_already_in" to "You are already a member of this game.",
        "join_game_team_full" to "This team is already full.",
        "manage_users" to "Manage Users",
        "user_details_title" to "User Details",
        "user_details_email" to "Email",
        "user_details_name" to "Name",
        "user_details_last_name" to "Last Name",
        "user_details_premium" to "Premium",
        "user_details_last_login" to "Last Login",
        "user_details_creation_date" to "Creation Date",
        "user_details_know_questions" to "Questions",
        "user_details_answer_questions" to "Answers",
        "yes" to "YES",
        "no" to "NO",
        "manage_teams" to "Manage Teams",
        "teams_title" to "Teams",
        "my_teams" to "My Teams",
        "public_teams" to "Public Teams",
        "create_team" to "Create Team",
        "team_name_label" to "Team Name",
        "team_public" to "Public",
        "team_private" to "Private",
        "team_join" to "Join Team",
        "team_request_to_join" to "Request to Join",
        "team_leave" to "Leave Team",
        "team_leave_confirm" to "Are you sure you want to leave this team?",
        "delete_team" to "Delete Team",
        "delete_team_confirm" to "Are you sure you want to delete this team? This action cannot be undone.",
        "leave_game" to "Leave Game",
        "leave_game_confirm" to "Are you sure you want to leave this game?",
        "leave_game_warning" to "Warning: If you are the last member of your team, the team will forfeit.",
        "team_requests" to "Requests",
        "accept_invitation" to "Accept Invitation",
        "reject_invitation" to "Reject Invitation",
        "invite_member" to "Invite Member",
        "user_email_label" to "User Email",
        "go_to_live" to "Go to Live",
        "premium_team_limit" to "Only premium users can belong to multiple teams.",
        "vote_must_vote_to_see" to "You must vote to see your teammates' votes",
        "vote_must_cast_all" to "You must cast all your votes to see others' votes",
        "your_votes_progress" to "Your votes: %d/%d",
        "no_votes_yet" to "No votes yet",
        "billing_error_canceled" to "The user canceled the purchase operation",
        "billing_error_generic" to "Purchase error: %s",
        "max_moves_per_player" to "Moves per player",
        "elo_title" to "ELO Ranking",
        "elo_col_elo" to "ELO",
        "elo_col_name" to "Name",
        "elo_col_group" to "Group",
        "elo_add" to "Add player",
        "elo_edit" to "Edit player",
        "elo_delete" to "Delete",
        "elo_delete_confirm" to "Remove \"%s\" from the ranking?",
        "elo_name_label" to "Player name",
        "elo_elo_label" to "ELO",
        "elo_empty" to "No players yet. Tap + to add one.",
        "elo_manage_groups" to "Manage groups",
        "elo_add_group" to "Add group",
        "elo_group_name_label" to "Group name",
        "elo_no_group" to "No group",
        "elo_delete_group" to "Delete group",
        "elo_delete_group_confirm" to "Delete group \"%s\"?",
        "elo_all" to "All",
        "elo_subgroup" to "Subgroup",
        "elo_no_parent" to "Top-level group (no parent)",
        "elo_subgroup_of" to "Subgroup of",
        "elo_search_label" to "Search player...",
        "app_subtitle" to "Simple Chess with Voting",
        "game_description" to "Game Description",
        "move_description_title" to "Move Description",
        "edit" to "Edit",
        "modify" to "Modify",
        "coin_history_title" to "Coin History",
        "coin_history_empty" to "No coin movements yet.",
        "coin_history_amount" to "Amount",
        "coin_history_balance" to "Balance",
        "coin_history_concept" to "Concept",
        "coin_history_date" to "Date",
        "no_time_limit" to "No time limit",
        "disable_drag" to "Disable drag",
        "move_illegal_unreachable" to "Illegal move (unreachable square)",
        "move_illegal_would_check" to "Illegal move (would leave king in check)",
        "blind_game" to "Blind game",
        "help_title_login" to "Help — Login",
        "help_title_home" to "Help — Home screen",
        "help_title_online" to "Help — Online game",
        "help_title_guess" to "Help — Guess moves",
        "help_title_bot" to "Help — Play against Stockfish",
        "help_title_free" to "Help — Free play",
        "help_title_elo" to "Help — ELO screen",
        "help_title_story" to "Help — Story mode",
        "help_story_sec1_title" to "What is Story mode?",
        "help_story_sec1_body" to "In this mode you follow a story narrated through chess. Each move has a description shown before you play your turn.",
        "help_story_sec2_title" to "How to play",
        "help_story_sec2_body" to "Read the move description and tap Accept. Then make the correct move on the board. If you make a mistake you will receive a hint and can try again.",
        "help_story_sec3_title" to "Protagonist names",
        "help_story_sec3_body" to "You can assign custom names to the white and black pieces. Descriptions will automatically replace \"white\" and \"black\" with the chosen names.",
        "help_story_sec4_title" to "End of story",
        "help_story_sec4_body" to "When a move has no correct move defined it marks the end of the story. The description will show \"THE END\" when finished.",
        "help_story_sec5_title" to "Description button",
        "help_story_sec5_body" to "If you missed the description, you can re-open it by tapping the info icon at the top."
    )

    @Suppress("unused")
    fun init(context: Context) {
        if (initialized) return
        esTexts.putAll(loadProperties(context, "i18n/messages_es.properties"))
        enTexts.putAll(loadProperties(context, "i18n/messages_en.properties"))
        initialized = true
    }

    private fun loadProperties(context: Context, path: String): Map<String, String> {
        return try {
            val props = Properties()
            context.assets.open(path).use { props.load(it.reader(Charsets.UTF_8)) }
            props.entries.associate { (k, v) -> k.toString() to v.toString() }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun t(uiLanguage: AppLanguage, key: String, vararg args: Any): String {
        val value = when (uiLanguage) {
            AppLanguage.Spanish -> esTexts[key] ?: fallbackTexts[key] ?: key
            AppLanguage.English -> enTexts[key] ?: fallbackTexts[key] ?: key
        }
        return if (args.isNotEmpty()) {
            try {
                String.format(java.util.Locale.ROOT, value, *args)
            } catch (e: java.util.IllegalFormatException) {
                android.util.Log.e("UiText", "Format error key='$key' value='$value': ${e.message}")
                value
            }
        } else value
    }

    fun back(uiLanguage: AppLanguage): String = t(uiLanguage, "back")
    fun home(uiLanguage: AppLanguage): String = t(uiLanguage, "home")
    fun premium(uiLanguage: AppLanguage): String = t(uiLanguage, "premium")
    fun none(uiLanguage: AppLanguage): String = t(uiLanguage, "none")
    fun never(uiLanguage: AppLanguage): String = t(uiLanguage, "never")
    fun bot(uiLanguage: AppLanguage): String = t(uiLanguage, "bot")
    fun chessGame(uiLanguage: AppLanguage): String = t(uiLanguage, "chess_game")
    fun gameCodeShort(uiLanguage: AppLanguage, code: String): String = t(uiLanguage, "game_code_short", code)
    fun goToLive(uiLanguage: AppLanguage): String = t(uiLanguage, "go_to_live")
    fun blindGame(uiLanguage: AppLanguage): String = t(uiLanguage, "blind_game")

    fun languageName(language: AppLanguage, uiLanguage: AppLanguage): String {
        val key = if (language == AppLanguage.English) "language_name.en" else "language_name.es"
        return t(uiLanguage, key)
    }

    fun email(uiLanguage: AppLanguage): String =
        t(uiLanguage, "email")

    fun password(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password")

    fun newPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "new_password")

    fun newPasswordHint(uiLanguage: AppLanguage): String =
        t(uiLanguage, "new_password_hint")

    fun currentPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "current_password")

    fun confirmPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "confirm_password")

    fun changePassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "change_password")

    fun changePasswordTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "change_password_title")

    fun login(uiLanguage: AppLanguage): String =
        t(uiLanguage, "login")

    fun anonymousAccess(uiLanguage: AppLanguage): String =
        t(uiLanguage, "anonymous_access")

    fun createUser(uiLanguage: AppLanguage): String =
        t(uiLanguage, "create_user")

    fun modifyUser(uiLanguage: AppLanguage): String =
        t(uiLanguage, "modify_user")

    fun modifyUserTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "modify_user_title")

    fun saveChanges(uiLanguage: AppLanguage): String =
        t(uiLanguage, "save_changes")

    fun language(uiLanguage: AppLanguage): String =
        t(uiLanguage, "language")

    fun selectLanguage(uiLanguage: AppLanguage): String =
        t(uiLanguage, "language")

    fun registerTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "register_title")

    fun register(uiLanguage: AppLanguage): String =
        t(uiLanguage, "register_title")

    fun validEmail(uiLanguage: AppLanguage): String =
        t(uiLanguage, "valid_email")

    fun passwordLength(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_length")

    fun authPasswordTooShort(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_length")

    fun name(uiLanguage: AppLanguage): String =
        t(uiLanguage, "name")

    fun lastName(uiLanguage: AppLanguage): String =
        t(uiLanguage, "last_name")

    fun clear(uiLanguage: AppLanguage): String =
        t(uiLanguage, "clear")

    fun cancel(uiLanguage: AppLanguage): String =
        t(uiLanguage, "cancel")

    fun loggedUser(uiLanguage: AppLanguage, username: String): String =
        t(uiLanguage, "logged_user", username)

    fun createGame(uiLanguage: AppLanguage): String =
        t(uiLanguage, "create_game")

    fun findGame(uiLanguage: AppLanguage): String =
        t(uiLanguage, "find_game")

    fun joiningGame(uiLanguage: AppLanguage): String =
        t(uiLanguage, "joining_game")

    fun gameCodeLabel(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_code_label")

    fun joinTeamLabel(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_team_label")

    fun teamName(uiLanguage: AppLanguage, team: String): String {
        return when (team.lowercase()) {
            "white" -> t(uiLanguage, "team_white")
            "black" -> t(uiLanguage, "team_black")
            else -> t(uiLanguage, "team_spectator")
        }
    }

    fun logout(uiLanguage: AppLanguage): String =
        t(uiLanguage, "logout")

    fun logoutQuestion(uiLanguage: AppLanguage): String =
        t(uiLanguage, "logout_question")

    fun recoverPasswordTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "recover_password_title")

    fun recoverPasswordQuestion(uiLanguage: AppLanguage): String =
        t(uiLanguage, "recover_password_question")

    fun recoverPasswordYes(uiLanguage: AppLanguage): String =
        t(uiLanguage, "recover_password_yes")

    fun recoverPasswordSent(uiLanguage: AppLanguage): String =
        t(uiLanguage, "recover_password_sent")

    fun registerSuccess(uiLanguage: AppLanguage): String =
        t(uiLanguage, "register_success")

    fun registerSuccessTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "register_success_title")

    fun emailNotVerifiedTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "email_not_verified_title")

    fun emailNotVerified(uiLanguage: AppLanguage): String =
        t(uiLanguage, "email_not_verified")

    fun resendVerification(uiLanguage: AppLanguage): String =
        t(uiLanguage, "resend_verification")

    fun verificationEmailSent(uiLanguage: AppLanguage): String =
        t(uiLanguage, "verification_email_sent")

    fun loginNeedFields(uiLanguage: AppLanguage): String =
        t(uiLanguage, "login_need_fields")

    fun authInvalidEmail(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_invalid_email")

    fun authUserNotFound(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_user_not_found")

    fun authWrongPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_wrong_password")

    fun authUserDisabled(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_user_disabled")

    fun authEmailInUse(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_email_in_use")

    fun authInvalidCredentials(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_wrong_password")

    fun authBadCredentials(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_bad_credentials")

    fun resetPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "reset_password")

    fun authWeakPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_weak_password")

    fun authTooManyRequests(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_too_many_requests")

    fun authNetwork(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_network")

    fun authNetworkError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_network")

    fun authOperationNotAllowed(uiLanguage: AppLanguage, isAnonymous: Boolean): String {
        return if (isAnonymous) {
            t(uiLanguage, "auth_operation_not_allowed_anonymous")
        } else {
            t(uiLanguage, "auth_operation_not_allowed")
        }
    }

    fun authLoginDefault(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_login_default")

    fun authLoginError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_login_default")

    fun authRegisterDefault(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_register_default")

    fun authVerifyEmailSent(uiLanguage: AppLanguage, email: String): String =
        t(uiLanguage, "auth_verify_email_sent", email)

    fun authEmailNotVerified(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_email_not_verified")

    fun authRegisterError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_register_default")

    fun authAnonymousDefault(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_anonymous_default")

    fun turn(uiLanguage: AppLanguage): String =
        t(uiLanguage, "turn")

    fun turnWhite(uiLanguage: AppLanguage): String =
        t(uiLanguage, "turn_white")

    fun turnBlack(uiLanguage: AppLanguage): String =
        t(uiLanguage, "turn_black")

    fun check(uiLanguage: AppLanguage): String =
        t(uiLanguage, "check")

    fun checkmateWinner(uiLanguage: AppLanguage, whiteWins: Boolean): String {
        val winner = if (whiteWins) t(uiLanguage, "side_white") else t(uiLanguage, "side_black")
        return t(uiLanguage, "checkmate_winner", winner)
    }

    fun undo(uiLanguage: AppLanguage): String =
        t(uiLanguage, "undo")

    fun reset(uiLanguage: AppLanguage): String =
        t(uiLanguage, "reset")

    fun exit(uiLanguage: AppLanguage): String =
        t(uiLanguage, "exit")

    fun settings(uiLanguage: AppLanguage): String =
        t(uiLanguage, "settings")

    fun boardSettings(uiLanguage: AppLanguage): String =
        t(uiLanguage, "board_settings")

    fun creatingGame(uiLanguage: AppLanguage): String =
        t(uiLanguage, "creating_game")

    fun onlineGame(uiLanguage: AppLanguage): String =
        t(uiLanguage, "online_game")

    fun gameCode(uiLanguage: AppLanguage, code: String): String =
        t(uiLanguage, "game_code", code)

    fun gameName(uiLanguage: AppLanguage, name: String): String =
        t(uiLanguage, "game_name", name)

    fun gameNameLabel(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_name_label")

    fun gameNamePlaceholder(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_name_placeholder")

    fun gameNameNoName(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_name_no_name")

    fun pieceSize(uiLanguage: AppLanguage, percentage: Int): String =
        t(uiLanguage, "piece_size", percentage)

    fun whitePiecesColor(uiLanguage: AppLanguage): String =
        t(uiLanguage, "white_pieces_color")

    fun blackPiecesColor(uiLanguage: AppLanguage): String =
        t(uiLanguage, "black_pieces_color")

    fun lightSquares(uiLanguage: AppLanguage): String =
        t(uiLanguage, "light_squares")

    fun darkSquares(uiLanguage: AppLanguage): String =
        t(uiLanguage, "dark_squares")

    fun showCoordinates(uiLanguage: AppLanguage): String =
        t(uiLanguage, "show_coordinates")

    fun disableDrag(uiLanguage: AppLanguage): String =
        t(uiLanguage, "disable_drag")

    fun close(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close")

    fun createGameError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "create_game_error")

    fun joinGameNeedCode(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_need_code")

    fun joinGameInvalidCode(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_invalid_code")

    fun joinGameNotFound(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_not_found")

    fun joinGameClosed(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_closed")

    fun joinGameNotActive(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_closed")

    fun joinGameAlreadyIn(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_already_in")

    fun joinGameTeamFull(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_team_full")

    fun joinGameAuthRequired(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_auth_required")

    fun joinGameError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_error")

    fun chessRoundLabel(uiLanguage: AppLanguage, round: Int): String {
        if (round <= 0) return "$round"
        val chessMove = (round + 1) / 2
        val team = if (round % 2 == 1) "white" else "black"
        return "$chessMove ${teamName(uiLanguage, team)}"
    }

    fun onlineRound(uiLanguage: AppLanguage, round: Int): String =
        t(uiLanguage, "online_round", chessRoundLabel(uiLanguage, round))

    fun yourTeam(uiLanguage: AppLanguage, team: String): String =
        t(uiLanguage, "your_team", team)

    fun lastMove(uiLanguage: AppLanguage, move: String): String =
        t(uiLanguage, "last_move", move)

    fun timeRemaining(uiLanguage: AppLanguage, seconds: Long): String {
        if (seconds <= 0L) return if (uiLanguage == AppLanguage.Spanish) "Finalizado" else "Finished"
        val d = seconds / 86400
        val h = (seconds % 86400) / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        
        val parts = mutableListOf<String>()
        if (d > 0) parts.add("${d}d")
        if (h > 0) parts.add("${h}h")
        if (m > 0) parts.add("${m}m")
        if (s > 0 || parts.isEmpty()) parts.add("${s}s")
        
        return parts.joinToString(" ")
    }

    fun voteWaitTurn(uiLanguage: AppLanguage): String =
        t(uiLanguage, "vote_wait_turn")

    fun voteWaitOpponent(uiLanguage: AppLanguage): String =
        t(uiLanguage, "vote_wait_opponent")

    fun voteSpectatorBlocked(uiLanguage: AppLanguage): String =
        t(uiLanguage, "vote_spectator_blocked")

    fun voteAlreadySubmitted(uiLanguage: AppLanguage): String =
        t(uiLanguage, "vote_already_submitted")

    fun voteViewAfterVote(uiLanguage: AppLanguage): String =
        t(uiLanguage, "vote_view_after_vote")

    fun teamVotes(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_votes")

    fun teamVotesNoOthers(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_votes_no_others")

    fun roundVotesHistory(uiLanguage: AppLanguage): String =
        t(uiLanguage, "round_votes_history")

    fun roundVotesHistoryEmpty(uiLanguage: AppLanguage): String =
        t(uiLanguage, "round_votes_history_empty")

    fun roundVotesHistoryNoVotes(uiLanguage: AppLanguage): String =
        t(uiLanguage, "round_votes_history_no_votes")

    fun roundVotesHistoryRound(uiLanguage: AppLanguage, round: Int, move: String): String =
        t(uiLanguage, "round_votes_history_round", chessRoundLabel(uiLanguage, round), move)

    fun onlineSyncError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "online_sync_error")

    fun creatorControls(uiLanguage: AppLanguage): String =
        t(uiLanguage, "creator_controls")

    fun roundControls(uiLanguage: AppLanguage): String =
        t(uiLanguage, "round_controls")

    fun members(uiLanguage: AppLanguage): String =
        t(uiLanguage, "members")

    fun membersTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "members_title")

    fun membersWhite(uiLanguage: AppLanguage): String =
        t(uiLanguage, "members_white")

    fun membersBlack(uiLanguage: AppLanguage): String =
        t(uiLanguage, "members_black")

    fun membersNone(uiLanguage: AppLanguage): String =
        t(uiLanguage, "members_none")

    fun roundDuration(uiLanguage: AppLanguage, seconds: Int): String =
        t(uiLanguage, "round_duration", seconds)

    fun nextVoteDuration(uiLanguage: AppLanguage, seconds: Int): String =
        t(uiLanguage, "next_vote_duration", seconds)

    fun gameNotStarted(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_not_started")

    fun startGame(uiLanguage: AppLanguage): String =
        t(uiLanguage, "start_game")

    fun startingGame(uiLanguage: AppLanguage): String =
        t(uiLanguage, "starting_game")

    fun startGameNeedTeams(uiLanguage: AppLanguage): String =
        t(uiLanguage, "start_game_need_teams")

    fun gameStarted(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_started")

    fun refresh(uiLanguage: AppLanguage): String =
        t(uiLanguage, "refresh")

    fun refreshing(uiLanguage: AppLanguage): String =
        t(uiLanguage, "refreshing")

    fun refreshUpdated(uiLanguage: AppLanguage): String =
        t(uiLanguage, "refresh_updated")

    fun refreshWaitingStart(uiLanguage: AppLanguage): String =
        t(uiLanguage, "refresh_waiting_start")

    fun closeRound(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round")

    fun closingRound(uiLanguage: AppLanguage): String =
        t(uiLanguage, "closing_round")

    fun closeRoundNotReady(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round_not_ready")

    fun closeRoundCreatorOnly(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round_creator_only")

    fun closeRoundCloserOnly(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round_closer_only")

    fun closeRoundCloserMissing(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round_closer_missing")

    fun closeRoundError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round_error")

    fun gameFinishedTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_finished_title")

    fun gameFinishedWinner(uiLanguage: AppLanguage, team: String): String =
        t(uiLanguage, "game_finished_winner", team)

    fun gameFinishedDraw(uiLanguage: AppLanguage, drawReason: String? = null): String {
        val reasonLabel = when (drawReason) {
            "stalemate" -> t(uiLanguage, "draw_reason_stalemate")
            "threefold_repetition" -> t(uiLanguage, "draw_reason_threefold_repetition")
            "insufficient_material" -> t(uiLanguage, "draw_reason_insufficient_material")
            "fifty_move" -> t(uiLanguage, "draw_reason_fifty_move")
            "draw" -> t(uiLanguage, "draw_reason_draw")
            else -> null
        }
        return if (reasonLabel.isNullOrBlank()) {
            t(uiLanguage, "game_finished_draw")
        } else {
            t(uiLanguage, "game_finished_draw_with_reason", reasonLabel)
        }
    }

    fun gameFinishedMembers(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_finished_members")

    fun roundClosedWithMove(uiLanguage: AppLanguage, move: String): String =
        t(uiLanguage, "round_closed_with_move", move)

    fun roundClosedWithoutMove(uiLanguage: AppLanguage): String =
        t(uiLanguage, "round_closed_without_move")

    fun roundClosedNoVotesForfeit(uiLanguage: AppLanguage): String =
        t(uiLanguage, "round_closed_no_votes_forfeit")

    fun roundClosedNoMoveTeamForfeit(uiLanguage: AppLanguage, team: String): String =
        t(uiLanguage, "round_closed_no_move_team_forfeit", team)

    fun voteSubmitted(uiLanguage: AppLanguage, move: String): String =
        t(uiLanguage, "vote_submitted", move)

    fun voteSubmittedMulti(uiLanguage: AppLanguage, index: Int, max: Int, move: String): String =
        t(uiLanguage, "vote_submitted_multi", index, max, move)

    fun voteAlreadyVotedMove(uiLanguage: AppLanguage): String =
        t(uiLanguage, "vote_already_voted_move")

    fun voteSubmitError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "vote_error")

    fun closeRoundWaitTimer(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round_not_ready")

    fun closeRoundSuccess(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close_round_success")

    fun userUpdateSuccess(uiLanguage: AppLanguage): String =
        t(uiLanguage, "user_update_success")

    fun gameFinishedYouWin(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_finished_you_win")

    fun gameFinishedYouLose(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_finished_you_lose")

    fun gameFinishedWinningTeam(uiLanguage: AppLanguage): String =
        t(uiLanguage, "game_finished_members")

    fun userUpdateError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "user_update_error")

    fun userUpdatePasswordError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "user_update_password_error")

    fun passwordChangeNeedFields(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_need_fields")

    fun passwordChangeMismatch(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_mismatch")

    fun authPasswordsNoMatch(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_mismatch")

    fun passwordChangeWrongCurrent(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_wrong_current")

    fun authWrongOldPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_wrong_current")

    fun passwordChangeSuccess(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_success")

    fun authPasswordChanged(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_success")

    fun passwordChangeError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_error")

    fun authPasswordChangeError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_error")

    fun passwordChangeNotAvailable(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password_change_not_available")

    fun colorName(key: String, uiLanguage: AppLanguage): String {
        return t(uiLanguage, "color.$key")
    }

    fun botOpponent(uiLanguage: AppLanguage): String =
        t(uiLanguage, "bot_opponent")

    fun botGameLabel(uiLanguage: AppLanguage, botTeamName: String): String =
        t(uiLanguage, "bot_game_label", botTeamName)

    fun botTurnCreatorLabel(uiLanguage: AppLanguage): String =
        t(uiLanguage, "bot_turn_creator_label")

    fun joinGameBotTeam(uiLanguage: AppLanguage): String =
        t(uiLanguage, "join_game_bot_team")

    fun startGameNeedHumanTeam(uiLanguage: AppLanguage): String =
        t(uiLanguage, "start_game_need_human_team")

    fun botMember(uiLanguage: AppLanguage): String =
        t(uiLanguage, "bot_member")

    fun botLevelLabel(uiLanguage: AppLanguage): String = t(uiLanguage, "bot_level_label")
    fun botLevelName(uiLanguage: AppLanguage, level: Int): String = t(uiLanguage, "bot_level_$level")
    fun modeVsHumansRandom(uiLanguage: AppLanguage): String = t(uiLanguage, "mode_vs_humans_random")
    fun modeVsHumansOpponent(uiLanguage: AppLanguage): String = t(uiLanguage, "mode_vs_humans_opponent")
    fun modeVsBot(uiLanguage: AppLanguage): String = t(uiLanguage, "mode_vs_bot")

    fun historyLive(uiLanguage: AppLanguage): String =
        t(uiLanguage, "history_live")

    fun historyRoundLabel(uiLanguage: AppLanguage, round: Int): String =
        t(uiLanguage, "history_round_label", chessRoundLabel(uiLanguage, round))

    fun historyRoundVotesTitle(uiLanguage: AppLanguage, round: Int): String =
        t(uiLanguage, "history_round_votes_title", chessRoundLabel(uiLanguage, round))

    fun myGamesTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_title")

    fun myActiveGamesTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_active_games_title")

    fun myActiveGamesEmpty(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_active_games_empty")

    fun myGamesLoading(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_loading")

    fun myGamesEmpty(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_empty")

    fun myGamesError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_error")

    fun myGamesColCode(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_col_code")

    fun myGamesColName(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_col_name")

    fun myGamesColDate(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_col_date")

    fun myGamesColResult(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_col_result")

    fun myGamesResultActive(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_result_active")

    fun myGamesResultDraw(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_result_draw")

    fun myGamesResultWin(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_result_win")

    fun myGamesResultLose(uiLanguage: AppLanguage): String =
        t(uiLanguage, "my_games_result_lose")

    fun myGamesResultWinnerTeam(uiLanguage: AppLanguage, team: String): String =
        t(uiLanguage, "my_games_result_winner_team", team)

    fun messages(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages")

    fun messagesTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_title")

    fun messagesFrom(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_from")

    fun messagesSubject(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_subject")

    fun messagesEmpty(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_empty")

    fun messagesLoadError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_load_error")

    fun messagesNew(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_new")

    fun messagesDelete(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_delete")

    fun messagesReply(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_reply")

    fun messagesDeleteConfirm(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_delete_confirm")

    fun messagesDeleteError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_delete_error")

    fun messagesComposeTo(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_compose_to")

    fun messagesComposeUserNotFound(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_compose_user_not_found")

    fun messagesComposeBody(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_compose_body")

    fun messagesComposeSend(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_compose_send")

    fun messagesComposeSending(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_compose_sending")

    fun messagesSendError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "messages_send_error")

    fun teamChat(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_chat")

    fun teamChatTitle(uiLanguage: AppLanguage, team: String): String =
        t(uiLanguage, "team_chat_title", teamName(uiLanguage, team))

    fun teamChatPlaceholder(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_chat_placeholder")

    fun teamChatSend(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_chat_send")

    fun teamChatSending(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_chat_sending")

    fun teamChatEmpty(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_chat_empty")

    fun teamChatError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_chat_error")

    fun teamChatMe(uiLanguage: AppLanguage): String =
        t(uiLanguage, "team_chat_me")

    fun openGamesTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "open_games_title")

    fun openGamesLoading(uiLanguage: AppLanguage): String =
        t(uiLanguage, "open_games_loading")

    fun openGamesEmpty(uiLanguage: AppLanguage): String =
        t(uiLanguage, "open_games_empty")

    fun openGamesError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "open_games_error")

    fun openGamesColName(uiLanguage: AppLanguage): String =
        t(uiLanguage, "open_games_col_name")

    fun openGamesColCode(uiLanguage: AppLanguage): String =
        t(uiLanguage, "open_games_col_code")

    fun guessMovesDesc(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_moves_desc")
    fun guessMoves(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_moves")
    fun play(uiLanguage: AppLanguage): String = t(uiLanguage, "play")

    fun pieceName(uiLanguage: AppLanguage, type: PieceType): String {
        val key = when (type) {
            PieceType.Pawn -> "piece_pawn"
            PieceType.Knight -> "piece_knight"
            PieceType.Bishop -> "piece_bishop"
            PieceType.Rook -> "piece_rook"
            PieceType.Queen -> "piece_queen"
            PieceType.King -> "piece_king"
        }
        return t(uiLanguage, key)
    }

    fun guessHint(uiLanguage: AppLanguage, pieceType: PieceType, square: String): String {
        return t(uiLanguage, "guess_hint", pieceName(uiLanguage, pieceType), square)
    }

    fun selectTeam(uiLanguage: AppLanguage): String =
        t(uiLanguage, "select_team")

    fun guessModeTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_title")

    fun guessModeScore(uiLanguage: AppLanguage, correct: Int, wrong: Int): String =
        t(uiLanguage, "guess_mode_score", correct, wrong)

    fun guessModeProgress(uiLanguage: AppLanguage, current: Int, total: Int?): String =
        if (total != null) t(uiLanguage, "guess_mode_progress", current, total)
        else t(uiLanguage, "guess_mode_progress_no_total", current)

    fun guessCorrect(uiLanguage: AppLanguage, move: String): String =
        t(uiLanguage, "guess_mode_correct", move)

    fun guessWrong(uiLanguage: AppLanguage, move: String): String =
        t(uiLanguage, "guess_mode_wrong", move)

    fun guessModeRetryTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_retry_title")
    fun guessModeRetryMessage(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_retry_message")
    fun guessModeRetryYes(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_retry_yes")
    fun guessModeRetryNo(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_retry_no")
    fun guessModeFailedInfo(uiLanguage: AppLanguage, move: String): String =
        t(uiLanguage, "guess_mode_failed_info", move)

    fun guessModePlayed(uiLanguage: AppLanguage, move: String): String =
        t(uiLanguage, "guess_mode_played", move)

    fun guessModeFinished(uiLanguage: AppLanguage, correct: Int, wrong: Int): String =
        t(uiLanguage, "guess_mode_finished", correct, wrong)

    fun guessModeResult(uiLanguage: AppLanguage, result: String): String {
        val key = when {
            result.contains("1-0") -> "guess_mode_result_white_win"
            result.contains("0-1") -> "guess_mode_result_black_win"
            else -> "guess_mode_result_draw"
        }
        return t(uiLanguage, key)
    }

    fun guessModeGuessWhite(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_guess_white")
    fun guessModeGuessBlack(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_guess_black")
    fun guessModeGuessBoth(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_guess_both")
    fun guessModeGuessWinning(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_guess_winning")

    fun selectPgn(uiLanguage: AppLanguage): String =
        t(uiLanguage, "select_pgn")

    fun pgnError(uiLanguage: AppLanguage): String =
        t(uiLanguage, "pgn_error")

    fun noMovesFound(uiLanguage: AppLanguage): String =
        t(uiLanguage, "no_moves_found")

    fun teamWhite(uiLanguage: AppLanguage): String = t(uiLanguage, "team_white")
    fun teamBlack(uiLanguage: AppLanguage): String = t(uiLanguage, "team_black")
    fun noMembers(uiLanguage: AppLanguage): String = t(uiLanguage, "members_none")
    fun membersPending(uiLanguage: AppLanguage): String = t(uiLanguage, "members_pending")
    fun noVotes(uiLanguage: AppLanguage): String = t(uiLanguage, "round_votes_history_no_votes")
    fun noVotesHistory(uiLanguage: AppLanguage): String = t(uiLanguage, "round_votes_history_empty")
    fun historyRoundMove(uiLanguage: AppLanguage, round: Int, move: String): String = roundVotesHistoryRound(uiLanguage, round, move)
    fun historyRoundTeam(uiLanguage: AppLanguage, team: String): String = t(uiLanguage, "your_team", team)
    fun historyRoundTotalVotes(uiLanguage: AppLanguage, count: Int): String = t(uiLanguage, "history_round_total_votes", count)
    fun historyRound(uiLanguage: AppLanguage, round: Int): String = historyRoundLabel(uiLanguage, round)
    fun historyClose(uiLanguage: AppLanguage): String = t(uiLanguage, "close")
    fun exitGame(uiLanguage: AppLanguage): String = t(uiLanguage, "exit")
    fun whitePieceColor(uiLanguage: AppLanguage): String = t(uiLanguage, "white_pieces_color")
    fun blackPieceColor(uiLanguage: AppLanguage): String = t(uiLanguage, "black_pieces_color")
    fun lightSquareColor(uiLanguage: AppLanguage): String = t(uiLanguage, "light_squares")
    fun darkSquareColor(uiLanguage: AppLanguage): String = t(uiLanguage, "dark_squares")

    fun premiumTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "premium_title")
    fun premiumMessage(uiLanguage: AppLanguage): String = t(uiLanguage, "premium_message")
    fun premiumFeatures(uiLanguage: AppLanguage): String = t(uiLanguage, "premium_features")
    fun premiumBuyButton(uiLanguage: AppLanguage): String = t(uiLanguage, "premium_buy_button")

    fun coinsLabel(uiLanguage: AppLanguage, coins: Int): String = t(uiLanguage, "coins_label", coins)
    fun buyCoins(uiLanguage: AppLanguage): String = t(uiLanguage, "buy_coins")
    fun watchAdCoins(uiLanguage: AppLanguage): String = t(uiLanguage, "watch_ad_coins")
    fun coinPack1(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_pack_1")
    fun coinPack2(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_pack_2")
    fun coinPack3(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_pack_3")
    fun costCreateGame(uiLanguage: AppLanguage): String = t(uiLanguage, "cost_create_game")
    fun costJoinGame(uiLanguage: AppLanguage): String = t(uiLanguage, "cost_join_game")
    fun costGuessMode(uiLanguage: AppLanguage): String = t(uiLanguage, "cost_guess_mode")
    fun insufficientCoins(uiLanguage: AppLanguage, cost: Int): String = t(uiLanguage, "insufficient_coins", cost)
    fun confirmActionCost(uiLanguage: AppLanguage, cost: Int): String = t(uiLanguage, "confirm_action_cost", cost)

    fun tempPremiumUnlock(uiLanguage: AppLanguage): String = t(uiLanguage, "temp_premium_unlock")
    fun tempPremiumActive(uiLanguage: AppLanguage, remaining: String): String = t(uiLanguage, "temp_premium_active", remaining)
    fun tempPremiumExpired(uiLanguage: AppLanguage): String = t(uiLanguage, "temp_premium_expired")
    fun guessLimitReached(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_limit_reached")
    fun uploadPgn(uiLanguage: AppLanguage): String = t(uiLanguage, "upload_pgn")
    fun loadingPgn(uiLanguage: AppLanguage): String = t(uiLanguage, "loading_pgn")
    fun premiumLimitOnlineGames(uiLanguage: AppLanguage): String = t(uiLanguage, "premium_limit_online_games")
    fun numGames(uiLanguage: AppLanguage, n: Int): String = t(uiLanguage, "num_games", n)
    fun gameNumberLabel(uiLanguage: AppLanguage, max: Int): String = t(uiLanguage, "game_number_label", max)

    fun freePlay(uiLanguage: AppLanguage): String = t(uiLanguage, "free_play")
    fun loadOfflineGames(uiLanguage: AppLanguage): String = t(uiLanguage, "load_offline_games")
    fun selectWhitePlayer(uiLanguage: AppLanguage): String = t(uiLanguage, "select_white_player")
    fun selectBlackPlayer(uiLanguage: AppLanguage): String = t(uiLanguage, "select_black_player")
    fun selectGame(uiLanguage: AppLanguage): String = t(uiLanguage, "select_game")
    fun offlineMode(uiLanguage: AppLanguage): String = t(uiLanguage, "offline_mode")

    fun attention(uiLanguage: AppLanguage): String = t(uiLanguage, "attention")
    fun join(uiLanguage: AppLanguage): String = t(uiLanguage, "join")
    fun confirm(uiLanguage: AppLanguage): String = t(uiLanguage, "confirm")
    fun createGameTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "create_game_title")
    fun voteDuration(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_duration")
    fun guessModeSubtitle(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_subtitle")
    fun myGames(uiLanguage: AppLanguage): String = t(uiLanguage, "my_games_title")
    fun noGamesYet(uiLanguage: AppLanguage): String = t(uiLanguage, "my_games_empty")
    fun movesCount(uiLanguage: AppLanguage, count: Int): String = t(uiLanguage, "num_moves", count)
    fun guessModeOptions(uiLanguage: AppLanguage): String = t(uiLanguage, "guess_mode_options")
    fun selectGuessSide(uiLanguage: AppLanguage): String = t(uiLanguage, "select_guess_side")
    fun both(uiLanguage: AppLanguage): String = t(uiLanguage, "side_both")
    fun guessModeLoadPgn(uiLanguage: AppLanguage): String = t(uiLanguage, "upload_pgn")

    fun white(uiLanguage: AppLanguage): String = t(uiLanguage, "team_white")
    fun black(uiLanguage: AppLanguage): String = t(uiLanguage, "team_black")
    fun unknown(uiLanguage: AppLanguage): String = t(uiLanguage, "unknown")

    fun manageUsers(uiLanguage: AppLanguage): String = t(uiLanguage, "manage_users")
    fun userDetailsTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_title")
    fun userDetailsEmail(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_email")
    fun userDetailsName(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_name")
    fun userDetailsLastName(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_last_name")
    fun userDetailsPremium(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_premium")
    fun userDetailsLastLogin(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_last_login")
    fun userDetailsCreationDate(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_creation_date")
    fun userDetailsKnowQuestions(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_know_questions")
    fun userDetailsAnswerQuestions(uiLanguage: AppLanguage): String = t(uiLanguage, "user_details_answer_questions")
    fun yes(uiLanguage: AppLanguage): String = t(uiLanguage, "yes")
    fun no(uiLanguage: AppLanguage): String = t(uiLanguage, "no")
    fun manageTeams(uiLanguage: AppLanguage): String = t(uiLanguage, "manage_teams")
    fun teamsTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "teams_title")
    fun myTeams(uiLanguage: AppLanguage): String = t(uiLanguage, "my_teams")
    fun publicTeams(uiLanguage: AppLanguage): String = t(uiLanguage, "public_teams")
    fun createTeam(uiLanguage: AppLanguage): String = t(uiLanguage, "create_team")
    fun teamNameLabel(uiLanguage: AppLanguage): String = t(uiLanguage, "team_name_label")
    fun teamPublic(uiLanguage: AppLanguage): String = t(uiLanguage, "team_public")
    fun teamPrivate(uiLanguage: AppLanguage): String = t(uiLanguage, "team_private")
    fun teamJoin(uiLanguage: AppLanguage): String = t(uiLanguage, "team_join")
    fun teamRequestToJoin(uiLanguage: AppLanguage): String = t(uiLanguage, "team_request_to_join")
    fun teamLeave(uiLanguage: AppLanguage): String = t(uiLanguage, "team_leave")
    fun teamLeaveConfirm(uiLanguage: AppLanguage): String = t(uiLanguage, "team_leave_confirm")
    fun deleteTeam(uiLanguage: AppLanguage): String = t(uiLanguage, "delete_team")
    fun deleteTeamConfirm(uiLanguage: AppLanguage): String = t(uiLanguage, "delete_team_confirm")
    fun leaveGame(uiLanguage: AppLanguage): String = t(uiLanguage, "leave_game")
    fun leaveGameConfirm(uiLanguage: AppLanguage): String = t(uiLanguage, "leave_game_confirm")
    fun leaveGameWarning(uiLanguage: AppLanguage): String = t(uiLanguage, "leave_game_warning")
    fun teamRequests(uiLanguage: AppLanguage): String = t(uiLanguage, "team_requests")
    fun acceptInvitation(uiLanguage: AppLanguage): String = t(uiLanguage, "accept_invitation")
    fun rejectInvitation(uiLanguage: AppLanguage): String = t(uiLanguage, "reject_invitation")
    fun inviteMember(uiLanguage: AppLanguage): String = t(uiLanguage, "invite_member")
    fun userEmailLabel(uiLanguage: AppLanguage): String = t(uiLanguage, "user_email_label")
    fun premiumTeamLimit(uiLanguage: AppLanguage): String = t(uiLanguage, "premium_team_limit")
    fun spectator(uiLanguage: AppLanguage): String = t(uiLanguage, "team_spectator")
    fun viewer(uiLanguage: AppLanguage): String = t(uiLanguage, "team_spectator")
    fun voteMustVoteToSee(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_must_vote_to_see")
    fun mustCastAllVotes(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_must_cast_all")
    fun yourVotesProgress(uiLanguage: AppLanguage, current: Int, total: Int): String = t(uiLanguage, "your_votes_progress", current, total)
    fun noVotesYet(uiLanguage: AppLanguage): String = t(uiLanguage, "no_votes_yet")
    fun billingErrorCanceled(uiLanguage: AppLanguage): String = t(uiLanguage, "billing_error_canceled")
    fun billingErrorGeneric(uiLanguage: AppLanguage, error: String): String = t(uiLanguage, "billing_error_generic", error)

    fun maxMovesPerPlayer(uiLanguage: AppLanguage): String = t(uiLanguage, "max_moves_per_player")

    fun featureInDevelopment(uiLanguage: AppLanguage): String = t(uiLanguage, "feature_in_development")

    fun backToGuess(uiLanguage: AppLanguage): String = t(uiLanguage, "back_to_guess")
    fun exitPosition(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Salir de la posición" else "Exit position"
    fun backToHistory(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Volver al historial" else "Back to history"
    fun playFromHere(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Jugar aquí" else "Play here"

    fun voteResign(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_resign")
    fun voteResignConfirmTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_resign_confirm_title")
    fun voteResignConfirmMessage(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_resign_confirm_message")
    fun voteResignCount(uiLanguage: AppLanguage, count: Int, total: Int): String = t(uiLanguage, "vote_resign_count", count, total)
    fun voteResignVoted(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_resign_voted")
    fun voteResignError(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_resign_error")
    fun voteResignCancel(uiLanguage: AppLanguage): String = t(uiLanguage, "vote_resign_cancel")

    fun eloTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_title")
    fun eloColElo(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_col_elo")
    fun eloColName(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_col_name")
    fun eloColGroup(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_col_group")
    fun eloAdd(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_add")
    fun eloEdit(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_edit")
    fun eloDelete(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_delete")
    fun eloDeleteConfirm(uiLanguage: AppLanguage, name: String): String = t(uiLanguage, "elo_delete_confirm", name)
    fun eloNameLabel(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_name_label")
    fun eloEloLabel(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_elo_label")
    fun eloEmpty(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_empty")
    fun eloManageGroups(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_manage_groups")
    fun eloAddGroup(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_add_group")
    fun eloGroupNameLabel(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_group_name_label")
    fun eloNoGroup(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_no_group")
    fun eloDeleteGroup(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_delete_group")
    fun eloDeleteGroupConfirm(uiLanguage: AppLanguage, name: String): String = t(uiLanguage, "elo_delete_group_confirm", name)
    fun eloAll(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_all")
    fun eloSubGroup(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_subgroup")
    fun eloNoParent(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_no_parent")
    fun eloSubGroupOf(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_subgroup_of")
    fun eloSearchLabel(uiLanguage: AppLanguage): String = t(uiLanguage, "elo_search_label")
    fun appSubtitle(uiLanguage: AppLanguage): String = t(uiLanguage, "app_subtitle")

    fun gameDescription(uiLanguage: AppLanguage): String = t(uiLanguage, "game_description")
    fun moveDescriptionTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "move_description_title")
    fun modify(uiLanguage: AppLanguage): String = t(uiLanguage, "modify")
    fun moveDescription(uiLanguage: AppLanguage, san: String): String =
        if (uiLanguage == AppLanguage.Spanish) "Descripción de la jugada $san"
        else "Description for move $san"
    fun edit(uiLanguage: AppLanguage): String = t(uiLanguage, "edit")

    fun coinHistoryTitle(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_history_title")
    fun coinHistoryEmpty(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_history_empty")
    fun coinHistoryAmount(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_history_amount")
    fun coinHistoryBalance(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_history_balance")
    fun coinHistoryConcept(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_history_concept")
    fun coinHistoryDate(uiLanguage: AppLanguage): String = t(uiLanguage, "coin_history_date")

    fun saveTeacher(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Guardar Profesor" else "Save Teacher"
    fun deleteTeacher(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Eliminar profesor" else "Delete Teacher"
    fun teacherEmailLabel(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Email del profesor" else "Teacher email"
    fun teacherNotFound(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "El profesor no existe" else "Teacher does not exist"
    fun searchTeacher(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Buscar" else "Search"
    fun clearSearch(uiLanguage: AppLanguage): String = if (uiLanguage == AppLanguage.Spanish) "Limpiar" else "Clear"

    fun noTimeLimit(uiLanguage: AppLanguage): String = t(uiLanguage, "no_time_limit")

    fun moveBrilliant(uiLanguage: AppLanguage): String = t(uiLanguage, "move_brilliant")
    fun moveGreat(uiLanguage: AppLanguage): String = t(uiLanguage, "move_great")
    fun moveBest(uiLanguage: AppLanguage): String = t(uiLanguage, "move_best")
    fun moveExcellent(uiLanguage: AppLanguage): String = t(uiLanguage, "move_excellent")
    fun moveGood(uiLanguage: AppLanguage): String = t(uiLanguage, "move_good")
    fun moveInaccuracy(uiLanguage: AppLanguage): String = t(uiLanguage, "move_inaccuracy")
    fun moveMistake(uiLanguage: AppLanguage): String = t(uiLanguage, "move_mistake")
    fun moveBlunder(uiLanguage: AppLanguage): String = t(uiLanguage, "move_blunder")
    fun notStarted(uiLanguage: AppLanguage): String = t(uiLanguage, "game_status_not_started")

    fun moveIllegalUnreachable(uiLanguage: AppLanguage): String = t(uiLanguage, "move_illegal_unreachable")
    fun moveIllegalWouldCheck(uiLanguage: AppLanguage): String = t(uiLanguage, "move_illegal_would_check")
    fun gameStatus(status: String?, uiLanguage: AppLanguage): String = when (status) {
        "pending" -> t(uiLanguage, "game_status_pending")
        "active" -> t(uiLanguage, "game_status_active")
        "finished" -> t(uiLanguage, "game_status_finished")
        else -> ""
    }
}
