package fr.skyle.escapy.ui.screen.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.topappbar.ESTopAppBar
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameSummary
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_retry
import fr.skyle.escapy.resources.history_empty
import fr.skyle.escapy.resources.history_title
import fr.skyle.escapy.resources.home_games_failed
import fr.skyle.escapy.ui.core.game.GameCell
import fr.skyle.escapy.ui.screen.history.ui.HistoryViewModel.HistoryUIState
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun HistoryScreen(
    uiState: HistoryUIState,
    onBackClicked: () -> Unit,
    onGameClicked: (gameId: String) -> Unit,
    onRetryClicked: () -> Unit,
) {
    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        topBar = {
            ESTopAppBar(
                title = stringResource(Res.string.history_title),
                onBackClick = onBackClicked,
            )
        },
    ) { padding ->
        when (uiState) {
            HistoryUIState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                ESProgressIndicator(
                    style = ESProgressIndicatorDefaults.Style.PRIMARY,
                    size = ESProgressIndicatorDefaults.Size.LARGE,
                )
            }

            // The games could not be read: saying there is none would make the user believe them lost
            HistoryUIState.Failed -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(ESTheme.spacing.l),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ESText(
                        text = stringResource(Res.string.home_games_failed),
                        style = ESTheme.typography.body,
                        color = ESTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                    ESButton(
                        text = stringResource(Res.string.action_retry),
                        onClick = onRetryClicked,
                        style = ESButtonDefaults.Style.SECONDARY,
                        size = ESButtonDefaults.Size.MEDIUM,
                    )
                }
            }

            is HistoryUIState.Loaded -> if (uiState.games.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(ESTheme.spacing.l),
                    // Where the list will be, read from the top as it will be
                    contentAlignment = Alignment.TopStart,
                ) {
                    ESText(
                        text = stringResource(Res.string.history_empty),
                        style = ESTheme.typography.body,
                        color = ESTheme.colors.textSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(ESTheme.spacing.l),
                    verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s),
                ) {
                    items(items = uiState.games, key = { game -> game.gameId }) { game ->
                        GameCell(game = game, onClick = { onGameClicked(game.gameId) })
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewHistoryScreen() {
    ESTheme {
        HistoryScreen(
            uiState = HistoryUIState.Loaded(
                games = listOf(
                    previewGame(id = "manor", title = "Le manoir", isMaster = true, result = GameResult.WON),
                    previewGame(id = "cellar", title = "La cave", isMaster = false, result = GameResult.TIME_UP),
                ),
            ),
            onBackClicked = {},
            onGameClicked = {},
            onRetryClicked = {},
        )
    }
}

@Preview
@Composable
private fun PreviewHistoryScreenEmpty() {
    ESTheme {
        HistoryScreen(
            uiState = HistoryUIState.Loaded(games = emptyList()),
            onBackClicked = {},
            onGameClicked = {},
            onRetryClicked = {},
        )
    }
}

private fun previewGame(id: String, title: String, isMaster: Boolean, result: GameResult): GameSummary =
    GameSummary(
        gameId = id,
        title = title,
        isMaster = isMaster,
        // A deleted game master keeps no name
        masterUsername = if (isMaster) "Skyle" else "",
        masterAvatarId = 3,
        status = GameStatus.FINISHED,
        durationMinutes = 60,
        playerCount = 4,
        result = result,
        finishedAt = Instant.parse("2026-12-10T21:30:00Z"),
    )
