package fr.skyle.escapy.ui.screen.scenario.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.main.navigation.MissionTarget
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.main.navigation.navigateTo
import fr.skyle.escapy.ui.main.navigation.replace
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioRoute

fun EntryProviderScope<Route>.scenarioRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.Scenario> { route ->
        ScenarioRoute(
            scenarioId = route.scenarioId,
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
            navigateToCreatedScenario = { scenarioId ->
                backStack.replace(from = route, to = Route.Scenario(scenarioId = scenarioId))
            },
            navigateToEditMission = { missionId ->
                route.scenarioId?.let { scenarioId ->
                    backStack.navigateTo(route = Route.EditMission(target = MissionTarget.Scenario(scenarioId = scenarioId), missionId = missionId))
                }
            },
            navigateToCreateGame = {
                backStack.navigateTo(route = Route.CreateGame(scenarioId = route.scenarioId))
            },
        )
    }
}
