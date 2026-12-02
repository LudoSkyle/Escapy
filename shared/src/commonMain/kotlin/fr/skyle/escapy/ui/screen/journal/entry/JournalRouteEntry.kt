package fr.skyle.escapy.ui.screen.journal.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.core.game.LeaveWhenGameEnds
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.screen.journal.ui.JournalRoute

fun EntryProviderScope<Route>.journalRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.Journal> { route ->
        LeaveWhenGameEnds(
            gameId = route.gameId,
            leave = {
                backStack.navigateBackFrom(from = route)
            },
        )
        JournalRoute(
            gameId = route.gameId,
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
        )
    }
}
