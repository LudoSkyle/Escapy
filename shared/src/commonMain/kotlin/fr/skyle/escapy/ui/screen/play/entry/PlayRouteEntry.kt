package fr.skyle.escapy.ui.screen.play.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.main.navigation.MissionTarget
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.main.navigation.navigateHomeFrom
import fr.skyle.escapy.ui.main.navigation.navigateTo
import fr.skyle.escapy.ui.screen.play.ui.PlayRoute

fun EntryProviderScope<Route>.playRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.Play> { route ->
        PlayRoute(
            gameId = route.gameId,
            isLaunch = route.isLaunch,
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
            navigateHome = {
                backStack.navigateHomeFrom(from = route)
            },
            navigateToChat = {
                backStack.navigateTo(route = Route.Chat(gameId = route.gameId))
            },
            navigateToJournal = {
                backStack.navigateTo(route = Route.Journal(gameId = route.gameId))
            },
            navigateToScan = {
                backStack.navigateTo(route = Route.ScanMission(gameId = route.gameId))
            },
            navigateToEditMission = { missionId ->
                backStack.navigateTo(route = Route.EditMission(target = MissionTarget.Game(gameId = route.gameId), missionId = missionId))
            },
        )
    }
}
