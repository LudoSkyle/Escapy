package fr.skyle.escapy.ui.screen.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.row.ESRow
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.snackbar.ESSnackbarState
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.textfield.ESTextField
import fr.skyle.escapy.designsystem.core.textfield.ESTextFieldDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameLimits
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameSummary
import fr.skyle.escapy.domain.validation.GameRules
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_create_game
import fr.skyle.escapy.resources.action_discover_premium
import fr.skyle.escapy.resources.action_join
import fr.skyle.escapy.resources.action_my_scenarios
import fr.skyle.escapy.resources.action_retry
import fr.skyle.escapy.resources.action_scan_qr_code
import fr.skyle.escapy.resources.field_join_code
import fr.skyle.escapy.resources.game_players
import fr.skyle.escapy.resources.game_summary_master
import fr.skyle.escapy.resources.game_summary_player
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
import fr.skyle.escapy.resources.ic_person
import fr.skyle.escapy.resources.ic_qr_code_scanner
import fr.skyle.escapy.resources.profile_title
import fr.skyle.escapy.ui.core.avatar.AvatarImage
import fr.skyle.escapy.ui.core.error.message
import fr.skyle.escapy.ui.core.game.GameStatusChip
import fr.skyle.escapy.ui.core.game.durationText
import fr.skyle.escapy.ui.core.premium.PremiumBadge
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeGames
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeUIState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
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
                    icon = painterResource(Res.drawable.ic_person),
                    contentDescription = stringResource(Res.string.profile_title),
                    onClick = onProfileClicked,
                    style = ESIconButtonDefaults.Style.STANDARD,
                    size = ESIconButtonDefaults.Size.MEDIUM,
                )
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            ESCard(
                modifier = Modifier.fillMaxWidth(),
                style = ESCardDefaults.Style.STANDARD,
            ) {
                Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
                    ESText(
                        text = stringResource(Res.string.home_join_title),
                        style = ESTheme.typography.subtitle,
                    )

                    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                    Row(verticalAlignment = Alignment.Top) {
                        ESTextField(
                            modifier = Modifier.weight(1f),
                            value = joinCode,
                            onValueChange = onJoinCodeChanged,
                            label = stringResource(Res.string.field_join_code),
                            kind = ESTextFieldDefaults.Kind.CODE,
                            style = ESTextFieldDefaults.Style.STANDARD,
                            isEnabled = !uiState.isJoining,
                            supportingText = stringResource(Res.string.home_join_code_help),
                            errorMessage = uiState.joinCodeError?.message(),
                            imeAction = ImeAction.Go,
                            onImeAction = onJoinClicked,
                        )

                        Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

                        ESIconButton(
                            // Level with the box of the field, under the room of its label
                            modifier = Modifier.padding(top = 12.dp),
                            icon = painterResource(Res.drawable.ic_qr_code_scanner),
                            contentDescription = stringResource(Res.string.action_scan_qr_code),
                            onClick = onScanClicked,
                            style = ESIconButtonDefaults.Style.FILLED,
                            size = ESIconButtonDefaults.Size.MEDIUM,
                            isEnabled = !uiState.isJoining,
                        )
                    }

                    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                    ESButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(Res.string.action_join),
                        onClick = onJoinClicked,
                        style = ESButtonDefaults.Style.SECONDARY,
                        size = ESButtonDefaults.Size.MEDIUM,
                        isEnabled = isJoinCodeComplete || uiState.isJoining,
                        isLoading = uiState.isJoining,
                    )
                }
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            if (uiState.isGameLimitReached) {
                GameLimitReached(isPremium = uiState.isPremium, onPremiumClicked = onPremiumClicked)

                Spacer(modifier = Modifier.height(ESTheme.spacing.s))
            }

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_create_game),
                onClick = onCreateGameClicked,
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.LARGE,
                isEnabled = !uiState.isGameLimitReached,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_my_scenarios),
                onClick = onScenariosClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.LARGE,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

            ESText(
                text = stringResource(Res.string.home_my_games),
                style = ESTheme.typography.subtitle,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            HomeGames(
                games = uiState.games,
                onGameClicked = onGameClicked,
                onRetryClicked = onGamesRetryClicked,
            )
        }
    }
}

/**
 * The unfinished games the user runs fill their limit, told before the form: a free user may go
 * premium to run more.
 */
@Composable
private fun GameLimitReached(isPremium: Boolean, onPremiumClicked: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        ESText(
            text = if (isPremium) {
                stringResource(Res.string.home_games_full_premium, GameLimits.PREMIUM.toString())
            } else {
                stringResource(Res.string.home_games_full_free, GameLimits.PREMIUM.toString())
            },
            style = ESTheme.typography.body,
            color = ESTheme.colors.textSecondary,
        )

        if (!isPremium) {
            ESButton(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                text = stringResource(Res.string.action_discover_premium),
                onClick = onPremiumClicked,
                style = ESButtonDefaults.Style.TEXT,
                size = ESButtonDefaults.Size.MEDIUM,
            )
        }
    }
}

/** "Welcome, Player_ABC234!", the name in the accent color, as the first version of the app said it. */
@Composable
private fun Welcome(username: String?) {
    val primary = ESTheme.colors.primary
    val text = if (username == null) {
        AnnotatedString(stringResource(Res.string.home_welcome_anonymous))
    } else {
        val sentence = stringResource(Res.string.home_welcome, username)
        val start = sentence.indexOf(username)
        buildAnnotatedString {
            append(sentence)
            if (start >= 0) {
                addStyle(style = SpanStyle(color = primary), start = start, end = start + username.length)
            }
        }
    }
    ESText(
        modifier = Modifier.fillMaxWidth(),
        text = text,
        style = ESTheme.typography.headline,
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

/**
 * A game of the user: who leads it, its title and where it is at a glance, then the user's role, its
 * duration and its players. The whole card opens the game, and reads as one button.
 */
@Composable
private fun GameCell(game: GameSummary, onClick: () -> Unit) {
    ESCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ESTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ESTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The name under the title tells who leads it
            AvatarImage(
                avatarId = game.masterAvatarId,
                size = GAME_CELL_AVATAR_SIZE,
                contentDescription = null,
            )

            Spacer(modifier = Modifier.width(ESTheme.spacing.s))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ESText(
                        modifier = Modifier.weight(1f),
                        text = game.title,
                        style = ESTheme.typography.subtitle,
                    )

                    Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

                    GameStatusChip(status = game.status)
                }

                Spacer(modifier = Modifier.height(ESTheme.spacing.xxs))

                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = if (game.isMaster) {
                        stringResource(Res.string.game_summary_master)
                    } else {
                        stringResource(Res.string.game_summary_player, game.masterUsername)
                    },
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.textSecondary,
                )

                // Unknown for a game listed before the home screen showed them
                val details = listOfNotNull(
                    game.durationMinutes?.let { minutes -> durationText(minutes = minutes) },
                    game.playerCount?.let { count -> pluralStringResource(Res.plurals.game_players, count, count) },
                )
                if (details.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(ESTheme.spacing.xxs))

                    ESText(
                        modifier = Modifier.fillMaxWidth(),
                        text = details.joinToString(" · "),
                        style = ESTheme.typography.caption,
                        color = ESTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

private val GAME_CELL_AVATAR_SIZE = 48.dp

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
