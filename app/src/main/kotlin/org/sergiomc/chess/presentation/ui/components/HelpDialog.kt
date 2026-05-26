package org.sergiomc.chess.presentation.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.sergiomc.chess.AppLanguage

// ─── Data model ──────────────────────────────────────────────────────────────

data class HelpSection(val title: String, val body: String)

// ─── Dialog ──────────────────────────────────────────────────────────────────

@Composable
fun HelpDialog(
    title: String,
    sections: List<HelpSection>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
}

// ─── Help icon button (reusable) ─────────────────────────────────────────────

@Composable
fun HelpIconButton(onClick: () -> Unit, uiLanguage: AppLanguage) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = if (uiLanguage == AppLanguage.Spanish) "Ayuda" else "Help",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Help content per screen ─────────────────────────────────────────────────

object HelpContent {

    fun loginTitle(lang: AppLanguage) =
        if (lang == AppLanguage.Spanish) "Ayuda — Inicio de sesión" else "Help — Login"

    fun loginSections(lang: AppLanguage): List<HelpSection> = if (lang == AppLanguage.Spanish) listOf(
        HelpSection(
            "📧 Email y contraseña",
            "Introduce tu correo y contraseña para acceder a tu cuenta existente. Pulsa 'Entrar'."
        ),
        HelpSection(
            "🆕 Crear usuario",
            "Si aún no tienes cuenta, pulsa 'Crear usuario'. Deberás introducir nombre, apellidos, email y contraseña."
        ),
        HelpSection(
            "🔵 Continuar con Google",
            "Inicia sesión automáticamente con tu cuenta de Google. No necesitas recordar ninguna contraseña."
        ),
        HelpSection(
            "🌐 Selector de idioma",
            "Toca el selector en la parte inferior para cambiar entre Español e Inglés."
        )
    ) else listOf(
        HelpSection(
            "📧 Email and password",
            "Enter your email and password to access your existing account. Tap 'Login'."
        ),
        HelpSection(
            "🆕 Create user",
            "If you don't have an account yet, tap 'Create user'. You'll need to enter your name, last name, email and password."
        ),
        HelpSection(
            "🔵 Continue with Google",
            "Sign in automatically with your Google account. No password needed."
        ),
        HelpSection(
            "🌐 Language selector",
            "Tap the selector at the bottom to switch between Spanish and English."
        )
    )

    // ── HomeScreen ────────────────────────────────────────────────────────────

    fun homeTitle(lang: AppLanguage) =
        if (lang == AppLanguage.Spanish) "Ayuda — Pantalla principal" else "Help — Home screen"

    fun homeSections(lang: AppLanguage): List<HelpSection> = if (lang == AppLanguage.Spanish) listOf(
        HelpSection(
            "📋 Pestaña «Partidas abiertas»",
            "Muestra las partidas online disponibles para unirse. Pulsa en una partida para ver los detalles y unirte a un equipo (Blancas, Negras o Espectador)."
        ),
        HelpSection(
            "🗂 Pestaña «Mis partidas»",
            "Lista todas las partidas en las que participas actualmente. Pulsa en una para entrar al tablero y jugar o votar."
        ),
        HelpSection(
            "➕ Botón «Crear partida»",
            "Crea una nueva partida online. Puedes elegir nombre, modo de desempate, máximo de votos y si es pública o restringida a un equipo."
        ),
        HelpSection(
            "🎮 Botón «Adivinar movimientos»",
            "Abre el modo de entrenamiento: elige un jugador famoso o tus propias partidas e intenta adivinar los movimientos. Puedes elegir adivinar blancas, negras o ambas."
        ),
        HelpSection(
            "🧩 Botón «Posiciones»",
            "Abre el modo de posiciones predefinidas. Elige una categoría y subcategoría, selecciona una posición y juega contra Stockfish desde esa posición."
        ),
        HelpSection(
            "🔄 Botón recargar (barra superior)",
            "Actualiza la lista de partidas abiertas y tus partidas activas."
        ),
        HelpSection(
            "☰ Menú lateral",
            "Accede a tu perfil, historial de monedas, gestión de equipos, ajustes del tablero, pantalla ELO y cierre de sesión."
        )
    ) else listOf(
        HelpSection(
            "📋 «Open games» tab",
            "Shows available online games you can join. Tap a game to see details and join a team (White, Black or Spectator)."
        ),
        HelpSection(
            "🗂 «My games» tab",
            "Lists all games you are currently participating in. Tap one to enter the board and play or vote."
        ),
        HelpSection(
            "➕ «Create game» button",
            "Create a new online game. You can set a name, tiebreak mode, max votes per player and whether it's public or restricted to a team."
        ),
        HelpSection(
            "🎮 «Guess moves» button",
            "Opens training mode: choose a famous player or your own games and try to guess the moves. You can guess as White, Black or both."
        ),
        HelpSection(
            "🧩 «Positions» button",
            "Opens the predefined positions mode. Choose a category and subcategory, select a position and play against Stockfish from that position."
        ),
        HelpSection(
            "🔄 Refresh button (top bar)",
            "Refreshes the list of open games and your active games."
        ),
        HelpSection(
            "☰ Side menu",
            "Access your profile, coin history, team management, board settings, ELO screen and sign out."
        )
    )

    // ── ChessScreen — Online mode ─────────────────────────────────────────────

    fun chessOnlineTitle(lang: AppLanguage) =
        if (lang == AppLanguage.Spanish) "Ayuda — Partida online" else "Help — Online game"

    fun chessOnlineSections(lang: AppLanguage): List<HelpSection> = if (lang == AppLanguage.Spanish) listOf(
        HelpSection(
            "⚙ Icono de información (barra superior)",
            "Muestra u oculta el panel de información: votos actuales, temporizador y botones de acción."
        ),
        HelpSection(
            "💬 Chat de equipo",
            "Abre el chat exclusivo de tu equipo (Blancas o Negras). Coordínate con tus compañeros."
        ),
        HelpSection(
            "👥 Miembros",
            "Muestra todos los jugadores de la partida agrupados por equipo."
        ),
        HelpSection(
            "🗳 Votos",
            "Muestra el historial de votos de la ronda actual agrupados por movimiento."
        ),
        HelpSection(
            "♟ Cómo votar",
            "Mueve una pieza en el tablero para emitir tu voto. El movimiento más votado por tu equipo se jugará automáticamente al acabar el tiempo o cuando todos hayan votado."
        ),
        HelpSection(
            "⏱ Temporizador",
            "Tiempo restante para cerrar la ronda. Cuando llega a 0 se juega el movimiento ganador."
        ),
        HelpSection(
            "◀ ▶ Navegación por historial",
            "Usa las flechas para revisar movimientos anteriores de la partida. Pulsa «En vivo» para volver al movimiento actual."
        )
    ) else listOf(
        HelpSection(
            "⚙ Info icon (top bar)",
            "Shows or hides the info panel: current votes, timer and action buttons."
        ),
        HelpSection(
            "💬 Team chat",
            "Opens your team's exclusive chat (White or Black). Coordinate with your teammates."
        ),
        HelpSection(
            "👥 Members",
            "Shows all players in the game grouped by team."
        ),
        HelpSection(
            "🗳 Votes",
            "Shows the current round's vote history grouped by move."
        ),
        HelpSection(
            "♟ How to vote",
            "Move a piece on the board to cast your vote. The move with the most votes from your team will be played automatically when time runs out or everyone has voted."
        ),
        HelpSection(
            "⏱ Timer",
            "Remaining time to close the round. When it reaches 0, the winning move is played."
        ),
        HelpSection(
            "◀ ▶ History navigation",
            "Use the arrows to review previous moves. Tap 'Live' to return to the current move."
        )
    )

    // ── ChessScreen — Guess mode ──────────────────────────────────────────────

    fun chessGuessTitle(lang: AppLanguage) =
        if (lang == AppLanguage.Spanish) "Ayuda — Adivinar movimientos" else "Help — Guess moves"

    fun chessGuessSections(lang: AppLanguage): List<HelpSection> = if (lang == AppLanguage.Spanish) listOf(
        HelpSection(
            "🎯 Objetivo",
            "Intenta reproducir los movimientos reales de la partida. El jugador elegido hace sus jugadas automáticamente; tú debes adivinar las del otro bando."
        ),
        HelpSection(
            "✅ Movimiento correcto",
            "Si aciertas el movimiento, la partida avanza al siguiente."
        ),
        HelpSection(
            "❌ Movimiento incorrecto",
            "Se muestra la evaluación de Stockfish tras tu error. Puedes ver la solución o intentarlo de nuevo. Cada intento fallido se acumula en la lista de errores de esa posición."
        ),
        HelpSection(
            "⚠️ Botón de errores",
            "Aparece en la barra superior cuando has cometido algún error en la posición actual. Pulsa para ver la lista de movimientos fallados con dos evaluaciones: la de tu jugada y la del movimiento real de la partida. Al acertar el movimiento, la lista se borra automáticamente."
        ),
        HelpSection(
            "💾 Guardar progreso",
            "Pulsa el icono de guardar para continuar la partida más tarde desde donde la dejaste."
        ),
        HelpSection(
            "♔/♚ Evaluación de Stockfish",
            "Muestra quién tiene ventaja: ♔ = blancas mejor, ♚ = negras mejor, = posición equilibrada. El número indica la ventaja en peones."
        ),
        HelpSection(
            "◀ ▶ Navegación",
            "Puedes retroceder para revisar movimientos anteriores sin perder tu progreso."
        ),
        HelpSection(
            "🤖 Jugar contra la máquina",
            "Desde cualquier posición puedes iniciar una partida libre contra Stockfish con el nivel que elijas."
        )
    ) else listOf(
        HelpSection(
            "🎯 Goal",
            "Try to reproduce the real moves of the game. The chosen player's moves are played automatically; you must guess the other side's moves."
        ),
        HelpSection(
            "✅ Correct move",
            "If you guess correctly, the game advances to the next move."
        ),
        HelpSection(
            "❌ Wrong move",
            "Stockfish's evaluation of your error is shown. You can see the solution or try again. Every failed attempt is accumulated in the error list for that position."
        ),
        HelpSection(
            "⚠️ Errors button",
            "Appears in the top bar when you have made mistakes on the current position. Tap it to see the list of failed moves with two evaluations each: your move's eval and the actual game move's eval. When you guess correctly, the list is automatically cleared."
        ),
        HelpSection(
            "💾 Save progress",
            "Tap the save icon to continue the game later from where you left off."
        ),
        HelpSection(
            "♔/♚ Stockfish evaluation",
            "Shows who has the advantage: ♔ = White is better, ♚ = Black is better, = balanced position. The number indicates the advantage in pawns."
        ),
        HelpSection(
            "◀ ▶ Navigation",
            "You can go back to review previous moves without losing your progress."
        ),
        HelpSection(
            "🤖 Play against the bot",
            "From any position you can start a free game against Stockfish at the level you choose."
        )
    )

    // ── ChessScreen — Bot / Position mode ────────────────────────────────────

    fun chessBotTitle(lang: AppLanguage) =
        if (lang == AppLanguage.Spanish) "Ayuda — Jugar contra Stockfish" else "Help — Play against Stockfish"

    fun chessBotSections(lang: AppLanguage): List<HelpSection> {
        return if (lang == AppLanguage.Spanish) {
            listOf(
                HelpSection(
                    "🤖 Modo bot",
                    "Jugas contra Stockfish. Haz tu movimiento tocando una pieza y eligiendo la casilla de destino."
                ),
                HelpSection(
                    "📊 Nivel de dificultad",
                    "El nivel 1 es el más fácil (Principiante) y el nivel 5 el más difícil (Experto)."
                ),
                HelpSection(
                    "♔/♚ Evaluación",
                    "Muestra la ventaja en tiempo real. ♔ = blancas mejor, ♚ = negras mejor."
                ),
                HelpSection(
                    "◀ ▶ Navegación",
                    "Puedes revisar movimientos anteriores durante la partida."
                )
            )
        } else {
            listOf(
                HelpSection(
                    "🤖 Bot mode",
                    "You play against Stockfish. Make your move by tapping a piece and choosing the destination square."
                ),
                HelpSection(
                    "📊 Difficulty level",
                    "Level 1 is the easiest (Beginner) and level 5 the hardest (Expert)."
                ),
                HelpSection(
                    "♔/♚ Evaluation",
                    "Shows the advantage in real time. ♔ = White is better, ♚ = Black is better."
                ),
                HelpSection(
                    "◀ ▶ Navigation",
                    "You can review previous moves during the game."
                )
            )
        }
    }
    // ── ChessScreen — Free play (local sandbox) ─────────────────────────────────

    fun chessFreeTitle(lang: AppLanguage) =
        if (lang == AppLanguage.Spanish) "Ayuda — Modo libre" else "Help — Free play"

    fun chessFreeSections(lang: AppLanguage): List<HelpSection> = if (lang == AppLanguage.Spanish) listOf(
        HelpSection(
            "¿Qué es Modo libre?",
            "Modo local donde juegas solo: los movimientos no se guardan en la nube, nadie puede unirse y no hay votaciones."
        ),
        HelpSection(
            "Mover libremente",
            "Puedes mover cualquier pieza de ambos bandos en cualquier momento. No hay límite de tiempo; el usuario decide cuándo mover."
        ),
        HelpSection(
            "Evaluar posición",
            "Pulsa 'Analizar' para obtener la evaluación de Stockfish de la posición actual."
        ),
        HelpSection(
            "Jugar contra la máquina",
            "Puedes iniciar una partida local contra Stockfish desde la posición actual. Esto también es local y no se guarda en Firestore."
        ),
        HelpSection(
            "Sin chat ni votos",
            "Los botones de chat y votos están deshabilitados en este modo porque no hay jugadores remotos ni rondas de votación."
        )
    ) else listOf(
        HelpSection(
            "What is Free play?",
            "Local sandbox where you play alone: moves are not saved to the cloud, nobody can join and there are no votes."
        ),
        HelpSection(
            "Move freely",
            "You can move any piece for both sides at any time. There is no time limit; you move when you want."
        ),
        HelpSection(
            "Evaluate position",
            "Tap 'Analyze' to get Stockfish evaluation for the current position."
        ),
        HelpSection(
            "Play vs engine",
            "You can start a local game against Stockfish from the current position. This is local and not saved to Firestore."
        ),
        HelpSection(
            "No chat or votes",
            "Chat and votes buttons are disabled in this mode because there are no remote players or voting rounds."
        )
    )

    // ── EloScreen ─────────────────────────────────────────────────────────────

    fun eloTitle(lang: AppLanguage) =
        if (lang == AppLanguage.Spanish) "Ayuda — Pantalla ELO" else "Help — ELO screen"

    fun eloSections(lang: AppLanguage): List<HelpSection> = if (lang == AppLanguage.Spanish) listOf(
        HelpSection(
            "📊 ¿Qué es esta pantalla?",
            "Gestor de clasificación ELO local. Puedes registrar jugadores con su puntuación ELO y organizarlos en grupos y subgrupos."
        ),
        HelpSection(
            "➕ Añadir jugador",
            "Pulsa el botón «+» para crear un nuevo jugador. Introduce nombre, ELO inicial, grupo y comentarios opcionales."
        ),
        HelpSection(
            "✏ Editar jugador",
            "Toca el icono de editar en la fila del jugador para modificar sus datos o cambiarle de grupo."
        ),
        HelpSection(
            "🗑 Eliminar jugador",
            "Toca el icono de borrar y confirma para eliminar un jugador de la lista."
        ),
        HelpSection(
            "📁 Grupos y subgrupos",
            "Pulsa el icono de carpeta en la barra superior para gestionar grupos. Puedes crear grupos y subgrupos para organizar a los jugadores por categoría, nivel, etc."
        ),
        HelpSection(
            "🔍 Filtros y búsqueda",
            "Usa el desplegable de grupos para filtrar jugadores. El campo de búsqueda filtra por nombre en tiempo real."
        )
    ) else listOf(
        HelpSection(
            "📊 What is this screen?",
            "Local ELO rating manager. You can register players with their ELO score and organize them into groups and subgroups."
        ),
        HelpSection(
            "➕ Add player",
            "Tap the '+' button to create a new player. Enter name, initial ELO, group and optional comments."
        ),
        HelpSection(
            "✏ Edit player",
            "Tap the edit icon on the player row to modify their data or change their group."
        ),
        HelpSection(
            "🗑 Delete player",
            "Tap the delete icon and confirm to remove a player from the list."
        ),
        HelpSection(
            "📁 Groups and subgroups",
            "Tap the folder icon in the top bar to manage groups. You can create groups and subgroups to organize players by category, level, etc."
        ),
        HelpSection(
            "🔍 Filters and search",
            "Use the group dropdown to filter players. The search field filters by name in real time."
        )
    )
}

