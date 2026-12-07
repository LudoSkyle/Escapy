package fr.skyle.escapy.ui.screen.premium.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.PremiumOffer
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.premium_buy
import fr.skyle.escapy.resources.premium_plan_event_pass
import fr.skyle.escapy.resources.premium_plan_event_pass_description
import fr.skyle.escapy.resources.premium_plan_monthly
import fr.skyle.escapy.resources.premium_plan_monthly_description
import fr.skyle.escapy.resources.premium_plan_yearly
import fr.skyle.escapy.resources.premium_plan_yearly_description
import org.jetbrains.compose.resources.stringResource

/**
 * An offer of the premium: its name, how long it lasts and whether it renews, which the stores ask to
 * read before buying, and its price as the store writes it.
 */
@Composable
fun PremiumOfferCard(
    offer: PremiumOffer,
    isBuying: Boolean,
    isEnabled: Boolean,
    onBuyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ESCard(
        modifier = modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            ESText(
                text = stringResource(
                    when (offer.plan) {
                        PremiumPlan.EVENT_PASS -> Res.string.premium_plan_event_pass
                        PremiumPlan.MONTHLY -> Res.string.premium_plan_monthly
                        PremiumPlan.YEARLY -> Res.string.premium_plan_yearly
                    },
                ),
                style = ESTheme.typography.subtitle,
            )

            ESText(
                text = stringResource(
                    when (offer.plan) {
                        PremiumPlan.EVENT_PASS -> Res.string.premium_plan_event_pass_description
                        PremiumPlan.MONTHLY -> Res.string.premium_plan_monthly_description
                        PremiumPlan.YEARLY -> Res.string.premium_plan_yearly_description
                    },
                ),
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.textSecondary,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.premium_buy, offer.price),
                onClick = onBuyClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.MEDIUM,
                isEnabled = isEnabled,
                isLoading = isBuying,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewPremiumOfferCard() {
    ESTheme {
        PremiumOfferCard(
            modifier = Modifier.padding(ESTheme.spacing.m),
            offer = PremiumOffer(plan = PremiumPlan.MONTHLY, price = "1,99 €"),
            isBuying = false,
            isEnabled = true,
            onBuyClicked = {},
        )
    }
}

@Preview
@Composable
private fun PreviewPremiumOfferCard_Buying() {
    ESTheme {
        PremiumOfferCard(
            modifier = Modifier.padding(ESTheme.spacing.m),
            offer = PremiumOffer(plan = PremiumPlan.EVENT_PASS, price = "0,99 €"),
            isBuying = true,
            isEnabled = false,
            onBuyClicked = {},
        )
    }
}
