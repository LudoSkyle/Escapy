package fr.skyle.escapy.ui.screen.premium.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.PremiumOffer
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_retry
import fr.skyle.escapy.resources.premium_offers_failed
import fr.skyle.escapy.resources.premium_renewal_terms
import fr.skyle.escapy.resources.premium_unavailable
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel.OffersState
import org.jetbrains.compose.resources.stringResource

/** The offers of the store, with the terms of their renewal; or why there are none. */
@Composable
fun PremiumOffersSection(
    offers: OffersState,
    buyingPlan: PremiumPlan?,
    isBusy: Boolean,
    onBuyClicked: (PremiumPlan) -> Unit,
    onRetryClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (offers) {
            OffersState.Loading -> ESProgressIndicator(
                modifier = Modifier.padding(ESTheme.spacing.m),
                style = ESProgressIndicatorDefaults.Style.PRIMARY,
                size = ESProgressIndicatorDefaults.Size.LARGE,
            )
            is OffersState.Ready -> {
                offers.offers.forEach { offer ->
                    PremiumOfferCard(
                        offer = offer,
                        isBuying = buyingPlan == offer.plan,
                        isEnabled = !isBusy,
                        onBuyClicked = { onBuyClicked(offer.plan) },
                    )
                }

                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.premium_renewal_terms),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.textSecondary,
                )
            }
            OffersState.Unavailable -> ESText(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.premium_unavailable),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
            )
            OffersState.Failed -> {
                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.premium_offers_failed),
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                )

                ESButton(
                    text = stringResource(Res.string.action_retry),
                    onClick = onRetryClicked,
                    style = ESButtonDefaults.Style.SECONDARY,
                    size = ESButtonDefaults.Size.MEDIUM,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewPremiumOffersSection() {
    ESTheme {
        PremiumOffersSection(
            modifier = Modifier.padding(ESTheme.spacing.m),
            offers = OffersState.Ready(
                offers = listOf(
                    PremiumOffer(plan = PremiumPlan.EVENT_PASS, price = "0,99 €"),
                    PremiumOffer(plan = PremiumPlan.MONTHLY, price = "1,99 €"),
                    PremiumOffer(plan = PremiumPlan.YEARLY, price = "14,99 €"),
                ),
            ),
            buyingPlan = null,
            isBusy = false,
            onBuyClicked = {},
            onRetryClicked = {},
        )
    }
}

@Preview
@Composable
private fun PreviewPremiumOffersSection_Failed() {
    ESTheme {
        PremiumOffersSection(
            modifier = Modifier.padding(ESTheme.spacing.m),
            offers = OffersState.Failed,
            buyingPlan = null,
            isBusy = false,
            onBuyClicked = {},
            onRetryClicked = {},
        )
    }
}
