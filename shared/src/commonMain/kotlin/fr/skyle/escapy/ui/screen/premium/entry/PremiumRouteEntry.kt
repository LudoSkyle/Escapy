package fr.skyle.escapy.ui.screen.premium.entry

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import fr.skyle.escapy.ui.main.navigation.Route
import fr.skyle.escapy.ui.main.navigation.navigateBackFrom
import fr.skyle.escapy.ui.main.navigation.navigateTo
import fr.skyle.escapy.ui.screen.premium.ui.PremiumRoute

fun EntryProviderScope<Route>.premiumRouteEntry(
    backStack: NavBackStack<Route>,
) {
    entry<Route.Premium> { route ->
        PremiumRoute(
            navigateBack = {
                backStack.navigateBackFrom(from = route)
            },
            navigateToLinkAccount = {
                backStack.navigateTo(route = Route.LinkAccount)
            },
        )
    }
}
