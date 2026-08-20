package org.sergiomc.chess.presentation.ui.components.tabs

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.GameMemberItem
import org.sergiomc.chess.domain.model.ParticipatedGameItem
import org.sergiomc.chess.domain.model.OpenGameItem
import kotlinx.coroutines.flow.Flow

@Composable
fun TabbedContent(
    uiLanguage: AppLanguage,
    myParticipatedGames: List<ParticipatedGameItem>,
    openGames: List<OpenGameItem>,
    isLoadingMyGames: Boolean,
    isLoadingOpenGames: Boolean,
    myGamesError: String?,
    onGameClick: (String, String, String) -> Unit,
    onDeleteGame: (String) -> Unit,
    onGetGameMembers: suspend (String) -> List<GameMemberItem> = { emptyList() },
    onJoinGameClick: (String, String, String) -> Unit,
    onFindGameByCodeClick: () -> Unit,
    onOpenMyGame: (gameId: String, team: String) -> Unit = { _, _ -> },
    onUpdateLastLogin: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(UiText.openGamesTitle(uiLanguage), UiText.myGames(uiLanguage))

    // Active no-time-limit games the user is already a member of
    val myActiveNoTimeLimitGames = myParticipatedGames.filter { it.isActive && it.noTimeLimit }

    Column {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> OpenGamesTab(
                uiLanguage = uiLanguage,
                games = openGames,
                isLoading = isLoadingOpenGames,
                myActiveGames = myActiveNoTimeLimitGames,
                onJoinGameClick = { id, code, team ->
                    onUpdateLastLogin()
                    onJoinGameClick(id, code, team)
                },
                onOpenMyGame = { gameId, team ->
                    onUpdateLastLogin()
                    onOpenMyGame(gameId, team)
                },
                onFindGameByCodeClick = onFindGameByCodeClick,
                getGameMembers = onGetGameMembers
            )
            1 -> MyGamesTab(uiLanguage, myParticipatedGames, isLoadingMyGames, myGamesError, { id, team, title ->
                onUpdateLastLogin()
                onGameClick(id, team, title)
            }, onDeleteGame)
        }
    }
}
