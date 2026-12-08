package fr.skyle.escapy.ui.screen.scanmission.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.core.game.LeaveWhenGameEnds
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.screen.scanmission.ui.ScanMissionRoute

fun EntryProviderScope<Route>.scanMissionRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.ScanMission> { route ->
        LeaveWhenGameEnds(
            gameId = route.gameId,
            leave = {
                backStack.navigateBackFrom(from = route)
            },
        )
        ScanMissionRoute(
            gameId = route.gameId,
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
        )
    }
}
