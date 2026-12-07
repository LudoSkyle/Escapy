package fr.skyle.escapy.ui.screen.premium.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameLimits
import fr.skyle.escapy.domain.model.ScenarioLimits
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.premium_benefit_games
import fr.skyle.escapy.resources.premium_benefit_players
import fr.skyle.escapy.resources.premium_benefit_scenarios
import org.jetbrains.compose.resources.stringResource

/** What the premium gives the game master, and what it never asks of a player. */
@Composable
fun PremiumBenefits(
    modifier: Modifier = Modifier,
) {
    ESCard(
        modifier = modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(
            modifier = Modifier.padding(ESTheme.spacing.m),
            verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s),
        ) {
            Benefit(text = stringResource(Res.string.premium_benefit_scenarios, ScenarioLimits.PREMIUM.toString()))
            Benefit(text = stringResource(Res.string.premium_benefit_games, GameLimits.PREMIUM.toString()))
            Benefit(text = stringResource(Res.string.premium_benefit_players))
        }
    }
}

@Composable
private fun Benefit(text: String) {
    Row {
        // A dot, centered on the first line of the text
        Box(
            modifier = Modifier
                .padding(top = BULLET_TOP)
                .size(BULLET_SIZE)
                .background(color = ESTheme.colors.primary, shape = CircleShape),
        )

        ESText(
            modifier = Modifier.padding(start = ESTheme.spacing.s),
            text = text,
            style = ESTheme.typography.body,
        )
    }
}

private val BULLET_SIZE = 6.dp
private val BULLET_TOP = 9.dp

@Preview
@Composable
private fun PreviewPremiumBenefits() {
    ESTheme {
        PremiumBenefits(modifier = Modifier.padding(ESTheme.spacing.m))
    }
}
