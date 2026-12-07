package fr.skyle.escapy.ui.screen.premium.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel.PremiumEvent
import fr.skyle.escapy.ui.screen.premium.ui.component.premiumMessages
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PremiumRoute(
    navigateBack: () -> Unit,
    navigateToLinkAccount: () -> Unit,
    viewModel: PremiumViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarState = rememberESSnackbarState()
    val messages = premiumMessages()
    val uriHandler = LocalUriHandler.current

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            is PremiumEvent.ShowMessage -> snackbarState.show(message = messages.getValue(event.message))
        }
    }

    PremiumScreen(
        uiState = uiState,
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onLinkAccountClicked = navigateToLinkAccount,
        onBuyClicked = viewModel::onBuyClicked,
        onRetryClicked = viewModel::onRetryClicked,
        onRestoreClicked = viewModel::onRestoreClicked,
        onManageSubscriptionsClicked = { uiState.manageSubscriptionsUrl?.let(uriHandler::openUri) },
    )
}
