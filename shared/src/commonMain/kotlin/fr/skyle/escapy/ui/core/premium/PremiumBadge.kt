package fr.skyle.escapy.ui.core.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.premium_title
import org.jetbrains.compose.resources.stringResource

/** "Premium", in a pill of the accent color: the user is premium (ADR-0007). */
@Composable
fun PremiumBadge(modifier: Modifier = Modifier) {
    ESText(
        modifier = modifier
            .background(color = ESTheme.colors.primary, shape = ESTheme.shapes.full)
            .padding(horizontal = ESTheme.spacing.s, vertical = ESTheme.spacing.xxs),
        text = stringResource(Res.string.premium_title),
        style = ESTheme.typography.caption,
        color = ESTheme.colors.onPrimary,
    )
}

@Preview
@Composable
private fun PreviewPremiumBadge() {
    ESTheme {
        PremiumBadge()
    }
}
