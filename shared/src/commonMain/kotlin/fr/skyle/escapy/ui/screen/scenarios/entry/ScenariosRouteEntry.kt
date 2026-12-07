package fr.skyle.escapy.ui.screen.scenarios.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.main.navigation.navigateTo
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosRoute

fun EntryProviderScope<Route>.scenariosRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.Scenarios> { route ->
        ScenariosRoute(
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
            navigateToScenario = { scenarioId ->
                backStack.navigateTo(route = Route.Scenario(scenarioId = scenarioId))
            },
            navigateToPremium = {
                backStack.navigateTo(route = Route.Premium)
            },
        )
    }
}
