package org.sergiomc.chess

import android.content.Context
import java.util.Properties

enum class AppLanguage(val code: String) {
    Spanish("es"),
    English("en");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return when (code?.lowercase()) {
                English.code -> English
                else -> Spanish
            }
        }
    }
}

object UiText {
    private var initialized = false
    private val esTexts: MutableMap<String, String> = mutableMapOf()
    private val enTexts: MutableMap<String, String> = mutableMapOf()

    private val fallbackTexts: Map<String, String> = mapOf(
        "language_name.es" to "Espanol",
        "language_name.en" to "English",
        "email" to "Email",
        "password" to "Password",
        "login" to "Login",
        "anonymous_access" to "Anonymous Access",
        "create_user" to "Create User",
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
        "logout" to "Logout",
        "logout_question" to "Do you want to log out?",
        "recover_password_title" to "Recover Password",
        "recover_password_question" to "Do you want to recover your password?",
        "recover_password_yes" to "Yes, recover",
        "recover_password_sent" to "We have sent you an email to recover your password.",
        "login_need_fields" to "Enter email and password to sign in.",
        "auth_invalid_email" to "Email format is invalid.",
        "auth_user_not_found" to "No account exists with this email.",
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
        "auth_anonymous_default" to "Could not sign in anonymously. Please try again.",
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
        "piece_size" to "Piece size: %s sp",
        "white_pieces_color" to "White pieces color",
        "black_pieces_color" to "Black pieces color",
        "light_squares" to "Light squares",
        "dark_squares" to "Dark squares",
        "close" to "Close"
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
            context.assets.open(path).use { props.load(it) }
            props.entries.associate { (k, v) -> k.toString() to v.toString() }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun t(uiLanguage: AppLanguage, key: String, vararg args: Any): String {
        val value = when (uiLanguage) {
            AppLanguage.Spanish -> esTexts[key] ?: fallbackTexts[key] ?: key
            AppLanguage.English -> enTexts[key] ?: fallbackTexts[key] ?: key
        }
        return if (args.isNotEmpty()) String.format(value, *args) else value
    }

    fun languageName(language: AppLanguage, uiLanguage: AppLanguage): String {
        val key = if (language == AppLanguage.English) "language_name.en" else "language_name.es"
        return t(uiLanguage, key)
    }

    fun email(uiLanguage: AppLanguage): String =
        t(uiLanguage, "email")

    fun password(uiLanguage: AppLanguage): String =
        t(uiLanguage, "password")

    fun login(uiLanguage: AppLanguage): String =
        t(uiLanguage, "login")

    fun anonymousAccess(uiLanguage: AppLanguage): String =
        t(uiLanguage, "anonymous_access")

    fun createUser(uiLanguage: AppLanguage): String =
        t(uiLanguage, "create_user")

    fun language(uiLanguage: AppLanguage): String =
        t(uiLanguage, "language")

    fun registerTitle(uiLanguage: AppLanguage): String =
        t(uiLanguage, "register_title")

    fun validEmail(uiLanguage: AppLanguage): String =
        t(uiLanguage, "valid_email")

    fun passwordLength(uiLanguage: AppLanguage): String =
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

    fun authWeakPassword(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_weak_password")

    fun authTooManyRequests(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_too_many_requests")

    fun authNetwork(uiLanguage: AppLanguage): String =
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

    fun authRegisterDefault(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_register_default")

    fun authAnonymousDefault(uiLanguage: AppLanguage): String =
        t(uiLanguage, "auth_anonymous_default")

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

    fun pieceSize(uiLanguage: AppLanguage, size: Int): String =
        t(uiLanguage, "piece_size", size)

    fun whitePiecesColor(uiLanguage: AppLanguage): String =
        t(uiLanguage, "white_pieces_color")

    fun blackPiecesColor(uiLanguage: AppLanguage): String =
        t(uiLanguage, "black_pieces_color")

    fun lightSquares(uiLanguage: AppLanguage): String =
        t(uiLanguage, "light_squares")

    fun darkSquares(uiLanguage: AppLanguage): String =
        t(uiLanguage, "dark_squares")

    fun close(uiLanguage: AppLanguage): String =
        t(uiLanguage, "close")

    fun colorName(key: String, uiLanguage: AppLanguage): String {
        return t(uiLanguage, "color.$key")
    }
}


