package fr.skyle.escapy.ui.screen.premium.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.premium_active_until
import fr.skyle.escapy.ui.core.premium.numericDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** The premium of the user, until when the server says it lasts. */
@Composable
fun PremiumStatusCard(
    premiumUntil: Instant,
    modifier: Modifier = Modifier,
) {
    ESCard(
        modifier = modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        ESText(
            modifier = Modifier.padding(ESTheme.spacing.m),
            text = stringResource(Res.string.premium_active_until, numericDate(instant = premiumUntil)),
            style = ESTheme.typography.subtitle,
        )
    }
}

@Preview
@Composable
private fun PreviewPremiumStatusCard() {
    ESTheme {
        PremiumStatusCard(
            modifier = Modifier.padding(ESTheme.spacing.m),
            premiumUntil = Instant.parse("2027-01-14T10:00:00Z"),
        )
    }
}
