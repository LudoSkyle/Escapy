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
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.premium_guest_message
import fr.skyle.escapy.resources.profile_link_account
import org.jetbrains.compose.resources.stringResource

/** A guest links an account before buying: a purchase tied to a guest would be lost with the phone. */
@Composable
fun PremiumGuestCard(
    onLinkAccountClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ESCard(
        modifier = modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            ESText(
                text = stringResource(Res.string.premium_guest_message),
                style = ESTheme.typography.body,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.profile_link_account),
                onClick = onLinkAccountClicked,
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.MEDIUM,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewPremiumGuestCard() {
    ESTheme {
        PremiumGuestCard(
            modifier = Modifier.padding(ESTheme.spacing.m),
            onLinkAccountClicked = {},
        )
    }
}
