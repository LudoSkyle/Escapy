package fr.skyle.escapy

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.catalog.ESCatalog
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.ui.main.MainViewModel
import fr.skyle.escapy.ui.main.MainViewModel.MainUIState
import fr.skyle.escapy.ui.main.ProfileUnavailableScreen
import fr.skyle.escapy.ui.main.StartupScreen
import fr.skyle.escapy.ui.main.navigation.RootNavDisplay
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EscapyApp() {
    val viewModel = koinViewModel<MainViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSessionExpired by viewModel.isSessionExpired.collectAsStateWithLifecycle()
    val hasOpenedGameLink by viewModel.hasOpenedGameLink.collectAsStateWithLifecycle()

    ESTheme {
        // The launch, the screens and an unavailable profile fade into each other. Signed in or out,
        // the screens stay one display, which fades from one side of the session to the other
        Crossfade(
            targetState = uiState.screen,
            animationSpec = tween(),
        ) { screen ->
            when (screen) {
                AppScreen.STARTUP -> StartupScreen()
                AppScreen.NAVIGATION -> RootNavDisplay(
                    isSignedIn = uiState == MainUIState.SignedIn,
                    isSessionExpired = isSessionExpired,
                    onSessionExpiredShown = viewModel::onSessionExpiredShown,
                    hasOpenedGameLink = hasOpenedGameLink,
                )
                AppScreen.PROFILE_UNAVAILABLE -> ProfileUnavailableScreen(
                    onRetryClicked = viewModel::onRetryClicked,
                    onSignOutClicked = viewModel::onSignOutClicked,
                )
            }
        }
    }
}

private enum class AppScreen { STARTUP, NAVIGATION, PROFILE_UNAVAILABLE }

private val MainUIState.screen: AppScreen
    get() = when (this) {
        MainUIState.Loading -> AppScreen.STARTUP
        MainUIState.SignedOut, MainUIState.SignedIn -> AppScreen.NAVIGATION
        MainUIState.ProfileUnavailable -> AppScreen.PROFILE_UNAVAILABLE
    }

/**
 * The catalog of the design system, instead of the app: opened by a debug build only, on demand
 * (see docs/UI/03_DESIGN_SYSTEM.md).
 */
@Composable
fun EscapyDesignSystemCatalog() {
    ESTheme {
        ESCatalog()
    }
}
