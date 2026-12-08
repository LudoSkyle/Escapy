package fr.skyle.escapy.ui.screen.editmission.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.core.game.LeaveWhenGameEnds
import fr.skyle.escapy.ui.main.navigation.MissionTarget
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.screen.editmission.ui.EditMissionRoute

fun EntryProviderScope<Route>.editMissionRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.EditMission> { route ->
        // A mission of a game being written: the end of the game makes it pointless
        (route.target as? MissionTarget.Game)?.let { target ->
            LeaveWhenGameEnds(
                gameId = target.gameId,
                leave = {
                    backStack.navigateBackFrom(from = route)
                },
            )
        }
        EditMissionRoute(
            target = route.target,
            missionId = route.missionId,
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
        )
    }
}
