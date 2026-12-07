package fr.skyle.escapy.ui.screen.premium.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.snackbar.ESSnackbarState
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.topappbar.ESTopAppBar
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.PremiumOffer
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.premium_manage_subscriptions
import fr.skyle.escapy.resources.premium_pitch
import fr.skyle.escapy.resources.premium_restore
import fr.skyle.escapy.resources.premium_title
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel.OffersState
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel.PremiumUIState
import fr.skyle.escapy.ui.screen.premium.ui.component.PremiumBenefits
import fr.skyle.escapy.ui.screen.premium.ui.component.PremiumGuestCard
import fr.skyle.escapy.ui.screen.premium.ui.component.PremiumOffersSection
import fr.skyle.escapy.ui.screen.premium.ui.component.PremiumStatusCard
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun PremiumScreen(
    uiState: PremiumUIState,
    snackbarState: ESSnackbarState,
    onBackClicked: () -> Unit,
    onLinkAccountClicked: () -> Unit,
    onBuyClicked: (PremiumPlan) -> Unit,
    onRetryClicked: () -> Unit,
    onRestoreClicked: () -> Unit,
    onManageSubscriptionsClicked: () -> Unit,
) {
    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        topBar = {
            ESTopAppBar(
                title = stringResource(Res.string.premium_title),
                onBackClick = onBackClicked,
            )
        },
        snackbarState = snackbarState,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(ESTheme.spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ESText(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.premium_pitch),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            PremiumBenefits()

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            val premiumUntil = uiState.premiumUntil
            when {
                // Nothing until the session is read
                uiState.isGuest == null -> Unit
                uiState.isGuest -> PremiumGuestCard(onLinkAccountClicked = onLinkAccountClicked)
                // A premium already bought: another purchase waits for its end
                premiumUntil != null -> PremiumStatusCard(premiumUntil = premiumUntil)
                else -> PremiumOffersSection(
                    offers = uiState.offers,
                    buyingPlan = uiState.buyingPlan,
                    isBusy = uiState.isBusy,
                    onBuyClicked = onBuyClicked,
                    onRetryClicked = onRetryClicked,
                )
            }

            // A member of a store that sells: where to cancel, and the purchases of another phone
            if (uiState.isGuest == false && uiState.offers != OffersState.Unavailable) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.m))

                if (uiState.manageSubscriptionsUrl != null) {
                    ESButton(
                        text = stringResource(Res.string.premium_manage_subscriptions),
                        onClick = onManageSubscriptionsClicked,
                        style = ESButtonDefaults.Style.TEXT,
                        size = ESButtonDefaults.Size.MEDIUM,
                    )
                }

                ESButton(
                    text = stringResource(Res.string.premium_restore),
                    onClick = onRestoreClicked,
                    style = ESButtonDefaults.Style.TEXT,
                    size = ESButtonDefaults.Size.MEDIUM,
                    isEnabled = !uiState.isBusy,
                    isLoading = uiState.isRestoring,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewPremiumScreen() {
    ESTheme {
        PremiumScreen(
            uiState = PremiumUIState(
                isGuest = false,
                offers = OffersState.Ready(
                    offers = listOf(
                        PremiumOffer(plan = PremiumPlan.EVENT_PASS, price = "0,99 €"),
                        PremiumOffer(plan = PremiumPlan.MONTHLY, price = "1,99 €"),
                        PremiumOffer(plan = PremiumPlan.YEARLY, price = "14,99 €"),
                    ),
                ),
                manageSubscriptionsUrl = "https://play.google.com/store/account/subscriptions",
            ),
            snackbarState = rememberESSnackbarState(),
            onBackClicked = {},
            onLinkAccountClicked = {},
            onBuyClicked = {},
            onRetryClicked = {},
            onRestoreClicked = {},
            onManageSubscriptionsClicked = {},
        )
    }
}

@Preview
@Composable
private fun PreviewPremiumScreen_Premium() {
    ESTheme {
        PremiumScreen(
            uiState = PremiumUIState(
                isGuest = false,
                premiumUntil = Instant.parse("2027-01-14T10:00:00Z"),
                manageSubscriptionsUrl = "https://play.google.com/store/account/subscriptions",
            ),
            snackbarState = rememberESSnackbarState(),
            onBackClicked = {},
            onLinkAccountClicked = {},
            onBuyClicked = {},
            onRetryClicked = {},
            onRestoreClicked = {},
            onManageSubscriptionsClicked = {},
        )
    }
}

@Preview
@Composable
private fun PreviewPremiumScreen_Guest() {
    ESTheme {
        PremiumScreen(
            uiState = PremiumUIState(isGuest = true),
            snackbarState = rememberESSnackbarState(),
            onBackClicked = {},
            onLinkAccountClicked = {},
            onBuyClicked = {},
            onRetryClicked = {},
            onRestoreClicked = {},
            onManageSubscriptionsClicked = {},
        )
    }
}
