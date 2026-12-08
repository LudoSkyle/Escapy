package fr.skyle.escapy.ui.screen.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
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
import fr.skyle.escapy.resources.action_enter_game
import fr.skyle.escapy.resources.action_game_history
import fr.skyle.escapy.resources.action_join
import fr.skyle.escapy.resources.action_my_scenarios
import fr.skyle.escapy.resources.action_retry
import fr.skyle.escapy.resources.action_scan_qr_code
import fr.skyle.escapy.resources.field_join_code
import fr.skyle.escapy.resources.home_games_failed
import fr.skyle.escapy.resources.home_games_full_free
import fr.skyle.escapy.resources.home_games_full_premium
import fr.skyle.escapy.resources.home_join_code_help
import fr.skyle.escapy.resources.home_join_title
import fr.skyle.escapy.resources.home_mastering_help
import fr.skyle.escapy.resources.home_my_games
import fr.skyle.escapy.resources.home_playing_help
import fr.skyle.escapy.resources.home_playing_title
import fr.skyle.escapy.resources.ic_arrow_forward
import fr.skyle.escapy.resources.ic_history
import fr.skyle.escapy.resources.ic_menu_book
import fr.skyle.escapy.resources.ic_person
import fr.skyle.escapy.resources.ic_qr_code_scanner
import fr.skyle.escapy.resources.ic_workspace_premium
import fr.skyle.escapy.resources.logo_keyhole
import fr.skyle.escapy.resources.profile_title
import fr.skyle.escapy.ui.core.avatar.AvatarImage
import fr.skyle.escapy.ui.core.error.message
import fr.skyle.escapy.ui.core.game.GameCell
import fr.skyle.escapy.ui.core.premium.PremiumBadge
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeGames
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeUIState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The home changes with what the user may do (one game played at a time, never while running one): a
 * user in no game joins one by its code or creates one; a player is shown their game, to go back into
 * it; a game master is shown the games they run, and creates more up to their limit.
 */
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
    // The card put forward, in window coordinates, for the maze behind to center on it: read while
    // drawing only
    val featuredBounds = remember { mutableStateOf<Rect?>(null) }

    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        background = { MazeBackground(featuredBounds = { featuredBounds.value }) },
        // No bar: the profile and the scenarios sit at the top corners
        snackbarState = snackbarState,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            HomeTopRow(
                avatarId = uiState.avatarId,
                isPremium = uiState.isPremium,
                onProfileClicked = onProfileClicked,
                onHistoryClicked = onHistoryClicked,
                onScenariosClicked = onScenariosClicked,
            )

            // The content centered in what is left, scrolled once taller
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(all = ESTheme.spacing.l),
                    verticalArrangement = Arrangement.Center,
                ) {
                    HomeContent(
                        onFeaturedBoundsChanged = { bounds -> featuredBounds.value = bounds },
                        joinCode = joinCode,
                        uiState = uiState,
                        onJoinCodeChanged = onJoinCodeChanged,
                        onJoinClicked = onJoinClicked,
                        onScanClicked = onScanClicked,
                        onCreateGameClicked = onCreateGameClicked,
                        onPremiumClicked = onPremiumClicked,
                        onGameClicked = onGameClicked,
                        onGamesRetryClicked = onGamesRetryClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.HomeContent(
    onFeaturedBoundsChanged: (Rect?) -> Unit,
    joinCode: String,
    uiState: HomeUIState,
    onJoinCodeChanged: (String) -> Unit,
    onJoinClicked: () -> Unit,
    onScanClicked: () -> Unit,
    onCreateGameClicked: () -> Unit,
    onPremiumClicked: () -> Unit,
    onGameClicked: (gameId: String) -> Unit,
    onGamesRetryClicked: () -> Unit,
) {
    when (uiState.games) {
        HomeGames.Loading -> ESProgressIndicator(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = ESProgressIndicatorDefaults.Style.PRIMARY,
            size = ESProgressIndicatorDefaults.Size.LARGE,
        )

        // The games could not be read: offering to join or create would hide the games of the user
        HomeGames.Failed -> GamesFailed(onRetryClicked = onGamesRetryClicked)

        is HomeGames.Loaded -> {
            when {
                uiState.isPlaying -> {
                    uiState.playedGames.forEachIndexed { index, game ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.height(ESTheme.spacing.xl))
                        }

                        PlayedGame(game = game, onGameClicked = onGameClicked, onBoundsChanged = onFeaturedBoundsChanged)
                    }

                    // A game run besides one played, from before the rule: still reached from here
                    if (uiState.masteredGames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

                        MasteredGames(games = uiState.masteredGames, onGameClicked = onGameClicked)
                    }
                }

                uiState.masteredGames.isNotEmpty() -> {
                    MasteredGames(games = uiState.masteredGames, onGameClicked = onGameClicked)

                    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

                    CreateGameButton(onClick = onCreateGameClicked)

                    if (uiState.isGameLimitReached) {
                        Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                        GameLimitReached(isPremium = uiState.isPremium, onPremiumClicked = onPremiumClicked)
                    }
                }

                else -> {
                    JoinGame(
                        joinCode = joinCode,
                        uiState = uiState,
                        onJoinCodeChanged = onJoinCodeChanged,
                        onJoinClicked = onJoinClicked,
                        onScanClicked = onScanClicked,
                        onBoundsChanged = onFeaturedBoundsChanged,
                    )

                    Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

                    CreateGameButton(onClick = onCreateGameClicked)
                }
            }

        }
    }
}

/**
 * The avatar of the user at the top left, which opens their profile; at the right, the history of
 * their games and their scenarios.
 */
@Composable
private fun HomeTopRow(
    avatarId: Int?,
    isPremium: Boolean,
    onProfileClicked: () -> Unit,
    onHistoryClicked: () -> Unit,
    onScenariosClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ESTheme.spacing.l, top = ESTheme.spacing.s, end = ESTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val profileDescription = stringResource(Res.string.profile_title)
        Box(
            modifier = Modifier
                .size(TOP_BUTTON_SIZE)
                .clip(ESTheme.shapes.full)
                .background(color = ESTheme.colors.surfaceHigh)
                .clickable(role = Role.Button, onClickLabel = profileDescription, onClick = onProfileClicked),
            contentAlignment = Alignment.Center,
        ) {
            // The icon of a person until the profile is read
            if (avatarId == null) {
                ESIcon(
                    painter = painterResource(Res.drawable.ic_person),
                    contentDescription = profileDescription,
                    size = ESIconDefaults.Size.MEDIUM,
                    tint = ESTheme.colors.textPrimary,
                )
            } else {
                AvatarImage(
                    avatarId = avatarId,
                    size = TOP_BUTTON_SIZE,
                    contentDescription = profileDescription,
                )
            }
        }

        if (isPremium) {
            Spacer(modifier = Modifier.width(ESTheme.spacing.s))

            PremiumBadge()
        }

        Spacer(modifier = Modifier.weight(1f))

        // The finished games, kept a year (ADR-0008)
        ESIconButton(
            icon = painterResource(Res.drawable.ic_history),
            contentDescription = stringResource(Res.string.action_game_history),
            onClick = onHistoryClicked,
            style = ESIconButtonDefaults.Style.FILLED,
            size = ESIconButtonDefaults.Size.MEDIUM,
        )

        Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

        ESIconButton(
            icon = painterResource(Res.drawable.ic_menu_book),
            contentDescription = stringResource(Res.string.action_my_scenarios),
            onClick = onScenariosClicked,
            style = ESIconButtonDefaults.Style.FILLED,
            size = ESIconButtonDefaults.Size.MEDIUM,
        )
    }
}

private val TOP_BUTTON_SIZE = 48.dp

/**
 * The card a state of the home puts forward, the logo of the app astride its top edge, its words
 * centered under a banner.
 */
@Composable
private fun FeaturedCard(
    title: String,
    tagline: String,
    onBoundsChanged: (Rect?) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Gone with the card: the maze behind no longer centers on it
    DisposableEffect(Unit) {
        onDispose { onBoundsChanged(null) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates -> onBoundsChanged(coordinates.boundsInWindow()) },
    ) {
        ESCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = FEATURED_LOGO_SIZE / 2),
            style = ESCardDefaults.Style.STANDARD,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = ESTheme.spacing.m,
                    top = FEATURED_LOGO_SIZE / 2 + ESTheme.spacing.s,
                    end = ESTheme.spacing.m,
                    bottom = ESTheme.spacing.m,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Banner(title = title, tagline = tagline)

                Spacer(modifier = Modifier.height(ESTheme.spacing.m))

                content()
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(FEATURED_LOGO_SIZE)
                .clip(ESTheme.shapes.full)
                .background(color = ESTheme.colors.surfaceHigh)
                .border(width = 1.dp, color = ESTheme.colors.outlineVariant, shape = ESTheme.shapes.full),
            contentAlignment = Alignment.Center,
        ) {
            // A decoration: the banner says what the card is for. The logo is drawn with the margins
            // of a launcher icon, cut by the circle
            Image(
                modifier = Modifier.requiredSize(FEATURED_LOGO_SIZE * FEATURED_LOGO_SCALE),
                painter = painterResource(Res.drawable.logo_keyhole),
                contentDescription = null,
            )
        }
    }
}

private val FEATURED_LOGO_SIZE = 84.dp
private const val FEATURED_LOGO_SCALE = 1.6f

/** A call in capitals, and the words that explain it. */
@Composable
private fun Banner(title: String, tagline: String) {
    ESText(
        modifier = Modifier.fillMaxWidth(),
        text = title,
        style = ESTheme.typography.banner,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.xxs))

    ESText(
        modifier = Modifier.fillMaxWidth(),
        text = tagline,
        style = ESTheme.typography.tagline,
        color = ESTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
    )
}

/** The code that opens a game, typed or scanned. */
@Composable
private fun JoinGame(
    joinCode: String,
    uiState: HomeUIState,
    onJoinCodeChanged: (String) -> Unit,
    onJoinClicked: () -> Unit,
    onScanClicked: () -> Unit,
    onBoundsChanged: (Rect?) -> Unit,
) {
    FeaturedCard(
        title = stringResource(Res.string.home_join_title),
        tagline = stringResource(Res.string.home_join_code_help),
        onBoundsChanged = onBoundsChanged,
    ) {
        ESCodeField(
            modifier = Modifier.fillMaxWidth(),
            value = joinCode,
            onValueChange = onJoinCodeChanged,
            length = GameRules.JOIN_CODE_LENGTH,
            label = stringResource(Res.string.field_join_code),
            style = ESCodeFieldDefaults.Style.LIGHT,
            isEnabled = !uiState.isJoining,
            errorMessage = uiState.joinCodeError?.message(),
            onImeAction = onJoinClicked,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.m))

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Never disabled by an incomplete code: a click tells what is missing
            ESButton(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.action_join),
                onClick = onJoinClicked,
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.MEDIUM,
                isLoading = uiState.isJoining,
            )

            Spacer(modifier = Modifier.width(ESTheme.spacing.s))

            ESIconButton(
                icon = painterResource(Res.drawable.ic_qr_code_scanner),
                contentDescription = stringResource(Res.string.action_scan_qr_code),
                onClick = onScanClicked,
                style = ESIconButtonDefaults.Style.FILLED,
                size = ESIconButtonDefaults.Size.MEDIUM,
                isEnabled = !uiState.isJoining,
            )
        }
    }
}

/** The game the user plays, put forward to go back into it. */
@Composable
private fun PlayedGame(game: GameSummary, onGameClicked: (gameId: String) -> Unit, onBoundsChanged: (Rect?) -> Unit) {
    FeaturedCard(
        title = stringResource(Res.string.home_playing_title),
        tagline = stringResource(Res.string.home_playing_help),
        onBoundsChanged = onBoundsChanged,
    ) {
        GameCell(game = game, onClick = { onGameClicked(game.gameId) })

        Spacer(modifier = Modifier.height(ESTheme.spacing.m))

        ESButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.action_enter_game),
            onClick = { onGameClicked(game.gameId) },
            style = ESButtonDefaults.Style.PRIMARY,
            size = ESButtonDefaults.Size.MEDIUM,
            icon = painterResource(Res.drawable.ic_arrow_forward),
        )
    }
}

/** The games the user runs, each a card that opens it. */
@Composable
private fun MasteredGames(games: List<GameSummary>, onGameClicked: (gameId: String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Banner(
            title = stringResource(Res.string.home_my_games),
            tagline = stringResource(Res.string.home_mastering_help),
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.m))

        games.forEachIndexed { index, game ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.s))
            }

            GameCell(game = game, onClick = { onGameClicked(game.gameId) })
        }
    }
}

// Never disabled at the limit: a click opens the premium or tells the limit
@Composable
private fun CreateGameButton(onClick: () -> Unit) {
    ESButton(
        modifier = Modifier
            .fillMaxWidth()
            // Filled with the background, for the maze not to show through its outline
            .background(color = ESTheme.colors.background, shape = ESTheme.shapes.full),
        text = stringResource(Res.string.action_create_game),
        onClick = onClick,
        style = ESButtonDefaults.Style.SECONDARY,
        size = ESButtonDefaults.Size.MEDIUM,
        icon = painterResource(Res.drawable.ic_arrow_forward),
    )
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
            textAlign = TextAlign.Center,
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

@Composable
private fun ColumnScope.GamesFailed(onRetryClicked: () -> Unit) {
    ESText(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.home_games_failed),
        style = ESTheme.typography.body,
        color = ESTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

    ESButton(
        modifier = Modifier.align(Alignment.CenterHorizontally),
        text = stringResource(Res.string.action_retry),
        onClick = onRetryClicked,
        style = ESButtonDefaults.Style.SECONDARY,
        size = ESButtonDefaults.Size.MEDIUM,
    )
}

@Composable
private fun PreviewHome(uiState: HomeUIState, joinCode: String = "") {
    ESTheme {
        HomeScreen(
            joinCode = joinCode,
            uiState = uiState,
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
private fun PreviewHomeScreenInNoGame() {
    PreviewHome(uiState = HomeUIState(avatarId = 3, games = HomeGames.Loaded(games = emptyList())), joinCode = "ABC2")
}

@Preview
@Composable
private fun PreviewHomeScreenWhilePlaying() {
    PreviewHome(
        uiState = HomeUIState(
            avatarId = 3,
            games = HomeGames.Loaded(
                games = listOf(previewGame(id = "cellar", title = "La cave", isMaster = false, status = GameStatus.RUNNING)),
            ),
        ),
    )
}

@Preview
@Composable
private fun PreviewHomeScreenWhileRunningGames() {
    PreviewHome(
        uiState = HomeUIState(
            avatarId = 3,
            isPremium = true,
            games = HomeGames.Loaded(
                games = listOf(
                    previewGame(id = "manor", title = "Le manoir", isMaster = true),
                    previewGame(id = "attic", title = "Le grenier", isMaster = true, status = GameStatus.RUNNING),
                ),
            ),
        ),
    )
}

@Preview
@Composable
private fun PreviewHomeScreenAtTheFreeLimit() {
    PreviewHome(
        uiState = HomeUIState(
            avatarId = 3,
            games = HomeGames.Loaded(games = listOf(previewGame(id = "manor", title = "Le manoir", isMaster = true))),
        ),
    )
}

@Preview
@Composable
private fun PreviewHomeScreenWhenTheGamesFailed() {
    PreviewHome(uiState = HomeUIState(games = HomeGames.Failed))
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
