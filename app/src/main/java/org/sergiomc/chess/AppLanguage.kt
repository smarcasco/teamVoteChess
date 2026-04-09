package org.sergiomc.chess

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
    fun languageName(language: AppLanguage, uiLanguage: AppLanguage): String {
        return when (language) {
            AppLanguage.Spanish -> if (uiLanguage == AppLanguage.English) "Spanish" else "Espanol"
            AppLanguage.English -> if (uiLanguage == AppLanguage.English) "English" else "Ingles"
        }
    }

    fun email(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Email" else "Correo electronico"

    fun password(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Password" else "Contrasena"

    fun login(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Login" else "Logarse"

    fun anonymousAccess(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Anonymous Access" else "Acceso Anonimo"

    fun createUser(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Create User" else "Crear usuario"

    fun language(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Language" else "Idioma"

    fun registerTitle(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "User Register" else "Registro de usuario"

    fun validEmail(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Please enter a valid email" else "Introduce un correo valido"

    fun passwordLength(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Password must be at least 6 characters" else "La contrasena debe tener al menos 6 caracteres"

    fun name(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Name" else "Nombre"

    fun lastName(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Last Name" else "Apellidos"

    fun clear(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Clear" else "Limpiar"

    fun cancel(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Cancel" else "Cancelar"

    fun loggedUser(uiLanguage: AppLanguage, username: String): String =
        if (uiLanguage == AppLanguage.English) "Logged user: $username" else "Usuario logado: $username"

    fun createGame(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Create Game" else "Crear Partida"

    fun findGame(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Find Game" else "Buscar Partida"

    fun logout(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Logout" else "Cerrar sesion"

    fun logoutQuestion(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Do you want to log out?" else "Quieres cerrar sesion?"

    fun recoverPasswordTitle(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Recover Password" else "Recuperar contrasena"

    fun recoverPasswordQuestion(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Do you want to recover your password?" else "Quieres recuperar la contrasena?"

    fun recoverPasswordYes(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Yes, recover" else "Si, recuperar"

    fun recoverPasswordSent(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) {
            "We have sent you an email to recover your password."
        } else {
            "Te hemos enviado un correo para recuperar la contrasena."
        }

    fun loginNeedFields(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Enter email and password to sign in." else "Introduce correo y contrasena para iniciar sesion."

    fun authInvalidEmail(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Email format is invalid." else "El correo no tiene un formato valido."

    fun authUserNotFound(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "No account exists with this email." else "No existe ninguna cuenta con ese correo."

    fun authWrongPassword(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Email or password is incorrect." else "El correo o la contrasena no son correctos."

    fun authUserDisabled(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "This account is disabled." else "Esta cuenta esta desactivada."

    fun authEmailInUse(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "There is already an account with this email." else "Ya existe una cuenta registrada con ese correo."

    fun authWeakPassword(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Password is too weak. Use at least 6 characters." else "La contrasena es demasiado debil. Usa al menos 6 caracteres."

    fun authTooManyRequests(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Too many attempts. Please wait and try again." else "Has hecho demasiados intentos. Espera un momento e intentalo otra vez."

    fun authNetwork(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "No internet connection. Check your network and try again." else "No hay conexion a internet. Revisa tu red e intentalo de nuevo."

    fun authOperationNotAllowed(uiLanguage: AppLanguage, isAnonymous: Boolean): String {
        return if (uiLanguage == AppLanguage.English) {
            if (isAnonymous) {
                "Anonymous access is not enabled in Firebase. Enable it in Authentication > Sign-in method."
            } else {
                "Email/password sign-in is not enabled in Firebase. Enable it in Authentication > Sign-in method."
            }
        } else {
            if (isAnonymous) {
                "El acceso anonimo no esta habilitado en Firebase. Activalo en Authentication > Sign-in method."
            } else {
                "El acceso con correo y contrasena no esta habilitado en Firebase. Activalo en Authentication > Sign-in method."
            }
        }
    }

    fun authLoginDefault(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Could not sign in. Please try again." else "No se pudo iniciar sesion. Intentalo de nuevo."

    fun authRegisterDefault(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Could not create account. Please try again." else "No se pudo crear la cuenta. Intentalo de nuevo."

    fun authAnonymousDefault(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Could not sign in anonymously. Please try again." else "No se pudo acceder como anonimo. Intentalo de nuevo."

    fun turnWhite(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Turn: White" else "Turno: Blancas"

    fun turnBlack(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Turn: Black" else "Turno: Negras"

    fun check(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Check!" else "Jaque!"

    fun checkmateWinner(uiLanguage: AppLanguage, whiteWins: Boolean): String {
        return if (uiLanguage == AppLanguage.English) {
            "Checkmate! ${if (whiteWins) "White" else "Black"} wins"
        } else {
            "Jaque mate! ${if (whiteWins) "Blancas" else "Negras"} ganan"
        }
    }

    fun undo(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Undo" else "Deshacer"

    fun reset(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Reset" else "Reiniciar"

    fun settings(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Settings" else "Ajustes"

    fun boardSettings(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Board Settings" else "Ajustes del tablero"

    fun pieceSize(uiLanguage: AppLanguage, size: Int): String =
        if (uiLanguage == AppLanguage.English) "Piece size: $size sp" else "Tamano de las piezas: $size sp"

    fun whitePiecesColor(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "White pieces color" else "Color piezas blancas"

    fun blackPiecesColor(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Black pieces color" else "Color piezas negras"

    fun lightSquares(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Light squares" else "Casillas claras"

    fun darkSquares(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Dark squares" else "Casillas oscuras"

    fun close(uiLanguage: AppLanguage): String =
        if (uiLanguage == AppLanguage.English) "Close" else "Cerrar"

    fun colorName(key: String, uiLanguage: AppLanguage): String {
        return when (key) {
            "white" -> if (uiLanguage == AppLanguage.English) "White" else "Blanco"
            "ivory" -> if (uiLanguage == AppLanguage.English) "Ivory" else "Marfil"
            "gold" -> if (uiLanguage == AppLanguage.English) "Gold" else "Dorado"
            "gray" -> if (uiLanguage == AppLanguage.English) "Gray" else "Gris"
            "black" -> if (uiLanguage == AppLanguage.English) "Black" else "Negro"
            "blue" -> if (uiLanguage == AppLanguage.English) "Blue" else "Azul"
            "brown" -> if (uiLanguage == AppLanguage.English) "Brown" else "Marron"
            "classic_light" -> if (uiLanguage == AppLanguage.English) "Classic Light" else "Clasico claro"
            "sand" -> if (uiLanguage == AppLanguage.English) "Sand" else "Arena"
            "light_blue" -> if (uiLanguage == AppLanguage.English) "Light Blue" else "Azul claro"
            "light_gray" -> if (uiLanguage == AppLanguage.English) "Light Gray" else "Gris claro"
            "classic_dark" -> if (uiLanguage == AppLanguage.English) "Classic Dark" else "Clasico oscuro"
            "dark_gray" -> if (uiLanguage == AppLanguage.English) "Dark Gray" else "Gris oscuro"
            else -> key
        }
    }
}


