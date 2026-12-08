package fr.skyle.escapy.ui.screen.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.codefield.ESCodeField
import fr.skyle.escapy.designsystem.core.codefield.ESCodeFieldDefaults
import fr.skyle.escapy.designsystem.core.icon.ESIcon
import fr.skyle.escapy.designsystem.core.icon.ESIconDefaults
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.snackbar.ESSnackbarState
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameLimits
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameSummary
import fr.skyle.escapy.domain.validation.GameRules
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_create_game
import fr.skyle.escapy.resources.action_discover_premium
import fr.skyle.escapy.resources.action_game_history
import fr.skyle.escapy.resources.action_join
import fr.skyle.escapy.resources.action_my_scenarios
import fr.skyle.escapy.resources.action_retry
import fr.skyle.escapy.resources.action_scan_qr_code
import fr.skyle.escapy.resources.field_join_code
import fr.skyle.escapy.resources.home_background
import fr.skyle.escapy.resources.home_games_failed
import fr.skyle.escapy.resources.home_games_full_free
import fr.skyle.escapy.resources.home_games_full_premium
import fr.skyle.escapy.resources.home_join_code_help
import fr.skyle.escapy.resources.home_join_title
import fr.skyle.escapy.resources.home_my_games
import fr.skyle.escapy.resources.home_no_games
import fr.skyle.escapy.resources.home_welcome
import fr.skyle.escapy.resources.home_welcome_anonymous
import fr.skyle.escapy.resources.ic_arrow_forward
import fr.skyle.escapy.resources.ic_history
import fr.skyle.escapy.resources.ic_key
import fr.skyle.escapy.resources.ic_menu_book
import fr.skyle.escapy.resources.ic_person
import fr.skyle.escapy.resources.ic_qr_code_scanner
import fr.skyle.escapy.resources.ic_workspace_premium
import fr.skyle.escapy.resources.profile_title
import fr.skyle.escapy.ui.core.error.message
import fr.skyle.escapy.ui.core.game.GameCell
import fr.skyle.escapy.ui.core.premium.PremiumBadge
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeGames
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeUIState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomeScreen(
    joinCode: String,
    uiState: HomeUIState,
    snackbarState: ESSnackbarState,
    onProfileClicked: () -> Unit,
    onJoinCodeChanged: (String) -> Unit,
    onJoinClicked: () -> Unit,
    onScanClicked: () -> Unit,
    onCreateGameClicked: () -> Unit,
    onPremiumClicked: () -> Unit,
    onScenariosClicked: () -> Unit,
    onHistoryClicked: () -> Unit,
    onGameClicked: (gameId: String) -> Unit,
    onGamesRetryClicked: () -> Unit,
) {
    val isJoinCodeComplete = GameRules.isJoinCodeComplete(joinCode)

    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        background = { HomeBackground() },
        // No bar: the welcome says where the user is, the way to the profile beside it
        snackbarState = snackbarState,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = ESTheme.spacing.l,
                    top = ESTheme.spacing.s,
                    end = ESTheme.spacing.l,
                    bottom = ESTheme.spacing.l,
                ),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = ESTheme.spacing.s),
                ) {
                    Welcome(username = uiState.username)

                    if (uiState.isPremium) {
                        Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                        PremiumBadge()
                    }
                }

                Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

                ESIconButton(
                    icon = painterResource(Res.drawable.ic_menu_book),
                    contentDescription = stringResource(Res.string.action_my_scenarios),
                    onClick = onScenariosClicked,
                    style = ESIconButtonDefaults.Style.STANDARD,
                    size = ESIconButtonDefaults.Size.MEDIUM,
                )

                ESIconButton(
                    icon = painterResource(Res.drawable.ic_person),
                    contentDescription = stringResource(Res.string.profile_title),
                    onClick = onProfileClicked,
                    style = ESIconButtonDefaults.Style.STANDARD,
                    size = ESIconButtonDefaults.Size.MEDIUM,
                )
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            // The one block put forward: the code that opens a game, typed or scanned
            ESCard(
                modifier = Modifier.fillMaxWidth(),
                style = ESCardDefaults.Style.PRIMARY,
            ) {
                Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
                    ESText(
                        text = stringResource(Res.string.home_join_title),
                        style = ESTheme.typography.title,
                    )

                    Spacer(modifier = Modifier.height(ESTheme.spacing.xxs))

                    ESText(
                        text = stringResource(Res.string.home_join_code_help),
                        style = ESTheme.typography.bodySmall,
                    )

                    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

                    ESCodeField(
                        modifier = Modifier.fillMaxWidth(),
                        value = joinCode,
                        onValueChange = onJoinCodeChanged,
                        length = GameRules.JOIN_CODE_LENGTH,
                        label = stringResource(Res.string.field_join_code),
                        style = ESCodeFieldDefaults.Style.ON_PRIMARY,
                        isEnabled = !uiState.isJoining,
                        errorMessage = uiState.joinCodeError?.message(),
                        onImeAction = onJoinClicked,
                    )

                    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ESButton(
                            modifier = Modifier.weight(1f),
                            text = stringResource(Res.string.action_join),
                            onClick = onJoinClicked,
                            style = ESButtonDefaults.Style.ON_PRIMARY,
                            size = ESButtonDefaults.Size.MEDIUM,
                            isEnabled = isJoinCodeComplete || uiState.isJoining,
                            isLoading = uiState.isJoining,
                        )

                        Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

                        ESIconButton(
                            icon = painterResource(Res.drawable.ic_qr_code_scanner),
                            contentDescription = stringResource(Res.string.action_scan_qr_code),
                            onClick = onScanClicked,
                            style = ESIconButtonDefaults.Style.ON_PRIMARY,
                            size = ESIconButtonDefaults.Size.MEDIUM,
                            isEnabled = !uiState.isJoining,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_create_game),
                onClick = onCreateGameClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.MEDIUM,
                leadingIcon = painterResource(Res.drawable.ic_key),
                isEnabled = !uiState.isGameLimitReached,
            )

            if (uiState.isGameLimitReached) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                GameLimitReached(isPremium = uiState.isPremium, onPremiumClicked = onPremiumClicked)
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

            Row(verticalAlignment = Alignment.CenterVertically) {
                ESText(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.home_my_games),
                    style = ESTheme.typography.title,
                )

                // The finished games, kept a year (ADR-0008)
                ESIconButton(
                    icon = painterResource(Res.drawable.ic_history),
                    contentDescription = stringResource(Res.string.action_game_history),
                    onClick = onHistoryClicked,
                    style = ESIconButtonDefaults.Style.STANDARD,
                    size = ESIconButtonDefaults.Size.MEDIUM,
                )
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

            HomeGames(
                games = uiState.games,
                onGameClicked = onGameClicked,
                onRetryClicked = onGamesRetryClicked,
            )
        }
    }
}

/**
 * The unfinished games the user runs fill their limit, told under the creation of a game. A free user
 * reads it in a discreet card that opens the premium, the whole card one button; a premium user, who
 * has nothing more to get, reads it alone.
 */
@Composable
private fun GameLimitReached(isPremium: Boolean, onPremiumClicked: () -> Unit) {
    if (isPremium) {
        ESText(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.home_games_full_premium, GameLimits.PREMIUM.toString()),
            style = ESTheme.typography.bodySmall,
            color = ESTheme.colors.textSecondary,
        )
        return
    }

    ESCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ESTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onPremiumClicked),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Row(
            modifier = Modifier.padding(ESTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(PREMIUM_ICON_CONTAINER_SIZE)
                    .background(color = ESTheme.colors.surfaceHigh, shape = ESTheme.shapes.full),
                contentAlignment = Alignment.Center,
            ) {
                ESIcon(
                    painter = painterResource(Res.drawable.ic_workspace_premium),
                    contentDescription = null,
                    size = ESIconDefaults.Size.MEDIUM,
                    tint = ESTheme.colors.primary,
                )
            }

            Spacer(modifier = Modifier.width(ESTheme.spacing.s))

            Column(modifier = Modifier.weight(1f)) {
                ESText(
                    text = stringResource(Res.string.action_discover_premium),
                    style = ESTheme.typography.label,
                )

                Spacer(modifier = Modifier.height(ESTheme.spacing.xxs))

                ESText(
                    text = stringResource(Res.string.home_games_full_free, GameLimits.PREMIUM.toString()),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.width(ESTheme.spacing.s))

            ESIcon(
                painter = painterResource(Res.drawable.ic_arrow_forward),
                contentDescription = null,
                size = ESIconDefaults.Size.MEDIUM,
                tint = ESTheme.colors.primary,
            )
        }
    }
}

private val PREMIUM_ICON_CONTAINER_SIZE = 40.dp

/**
 * "Welcome, Player_ABC234!", discreet above the code of a game: the sentence secondary, the name in the
 * color of the texts.
 */
@Composable
private fun Welcome(username: String?) {
    val namePrimary = ESTheme.colors.textPrimary
    val text = if (username == null) {
        AnnotatedString(stringResource(Res.string.home_welcome_anonymous))
    } else {
        val sentence = stringResource(Res.string.home_welcome, username)
        val start = sentence.indexOf(username)
        buildAnnotatedString {
            append(sentence)
            if (start >= 0) {
                addStyle(style = SpanStyle(color = namePrimary), start = start, end = start + username.length)
            }
        }
    }
    ESText(
        modifier = Modifier.fillMaxWidth(),
        text = text,
        style = ESTheme.typography.subtitle,
        color = ESTheme.colors.textSecondary,
    )
}

/** The rings of the first version of the app, at the top left, faint behind the welcome. */
@Composable
private fun HomeBackground() {
    Image(
        modifier = Modifier.width(375.dp),
        painter = painterResource(Res.drawable.home_background),
        contentDescription = null,
        contentScale = ContentScale.FillWidth,
        // Drawn in black: tinted with a surface color, it shows on the dark background
        colorFilter = ColorFilter.tint(ESTheme.colors.surfaceHighest),
    )
}

@Composable
private fun HomeGames(
    games: HomeGames,
    onGameClicked: (gameId: String) -> Unit,
    onRetryClicked: () -> Unit,
) {
    when {
        games == HomeGames.Loading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ESTheme.spacing.l),
            contentAlignment = Alignment.Center,
        ) {
            ESProgressIndicator(
                style = ESProgressIndicatorDefaults.Style.PRIMARY,
                size = ESProgressIndicatorDefaults.Size.LARGE,
            )
        }

        // The games could not be read: saying there is none would make the user believe them lost
        games == HomeGames.Failed -> Column(modifier = Modifier.fillMaxWidth()) {
            ESText(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.home_games_failed),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESButton(
                modifier = Modifier.wrapContentWidth(),
                text = stringResource(Res.string.action_retry),
                onClick = onRetryClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.MEDIUM,
            )
        }

        games is HomeGames.Loaded && games.games.isEmpty() -> ESText(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.home_no_games),
            style = ESTheme.typography.body,
            color = ESTheme.colors.textSecondary,
        )

        games is HomeGames.Loaded -> Column(modifier = Modifier.fillMaxWidth()) {
            games.games.forEachIndexed { index, game ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(ESTheme.spacing.s))
                }

                GameCell(
                    game = game,
                    onClick = { onGameClicked(game.gameId) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewHomeScreen() {
    ESTheme {
        HomeScreen(
            joinCode = "ABC2",
            uiState = HomeUIState(
                username = "Player_ABC234",
                isPremium = true,
                games = HomeGames.Loaded(
                    games = listOf(
                        previewGame(id = "manor", title = "Le manoir", isMaster = true),
                        previewGame(id = "cellar", title = "La cave", isMaster = false, status = GameStatus.RUNNING),
                    ),
                ),
            ),
            snackbarState = rememberESSnackbarState(),
            onProfileClicked = {},
            onJoinCodeChanged = {},
            onJoinClicked = {},
            onScanClicked = {},
            onCreateGameClicked = {},
            onPremiumClicked = {},
            onScenariosClicked = {},
            onHistoryClicked = {},
            onGameClicked = {},
            onGamesRetryClicked = {},
        )
    }
}

@Preview
@Composable
private fun PreviewHomeScreenWithoutGames() {
    ESTheme {
        HomeScreen(
            joinCode = "",
            uiState = HomeUIState(games = HomeGames.Loaded(games = emptyList())),
            snackbarState = rememberESSnackbarState(),
            onProfileClicked = {},
            onJoinCodeChanged = {},
            onJoinClicked = {},
            onScanClicked = {},
            onCreateGameClicked = {},
            onPremiumClicked = {},
            onScenariosClicked = {},
            onHistoryClicked = {},
            onGameClicked = {},
            onGamesRetryClicked = {},
        )
    }
}

@Preview
@Composable
private fun PreviewHomeScreenWhenTheGamesFailed() {
    ESTheme {
        HomeScreen(
            joinCode = "",
            uiState = HomeUIState(games = HomeGames.Failed),
            snackbarState = rememberESSnackbarState(),
            onProfileClicked = {},
            onJoinCodeChanged = {},
            onJoinClicked = {},
            onScanClicked = {},
            onCreateGameClicked = {},
            onPremiumClicked = {},
            onScenariosClicked = {},
            onHistoryClicked = {},
            onGameClicked = {},
            onGamesRetryClicked = {},
        )
    }
}

private fun previewGame(id: String, title: String, isMaster: Boolean, status: GameStatus = GameStatus.WAITING): GameSummary =
    GameSummary(
        gameId = id,
        title = title,
        isMaster = isMaster,
        masterUsername = "Maître",
        masterAvatarId = 3,
        status = status,
        durationMinutes = 60,
        playerCount = 3,
    )
