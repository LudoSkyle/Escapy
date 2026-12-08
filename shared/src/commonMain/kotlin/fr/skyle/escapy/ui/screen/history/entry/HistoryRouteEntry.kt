package fr.skyle.escapy.ui.screen.history.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.main.navigation.navigateTo
import fr.skyle.escapy.ui.screen.history.ui.HistoryRoute

fun EntryProviderScope<Route>.historyRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.History> { route ->
        HistoryRoute(
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
            // A finished game opens on its recap, as from the home screen
            navigateToGame = { gameId ->
                backStack.navigateTo(route = Route.WaitingRoom(gameId = gameId))
            },
        )
    }
}
