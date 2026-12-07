package fr.skyle.escapy.designsystem.core.tile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.resources.Res
import fr.skyle.escapy.designsystem.resources.ic_add
import fr.skyle.escapy.designsystem.theme.ESTheme
import org.jetbrains.compose.resources.painterResource

/**
 * A place the user goes to, side by side with another of the same rank: an icon above its name, in a
 * block as wide as its column. Disabled, it keeps its place and reads as such.
 */
@Composable
fun ESTile(
    text: String,
    icon: Painter,
    onClick: () -> Unit,
    style: ESTileDefaults.Style,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    Surface(
        modifier = modifier.heightIn(min = TILE_MIN_HEIGHT),
        onClick = onClick,
        enabled = isEnabled,
        shape = ESTheme.shapes.large,
        color = if (isEnabled) style.containerColor else ESTheme.colors.disabledContainer,
        contentColor = if (isEnabled) ESTheme.colors.textPrimary else ESTheme.colors.disabledContent,
        border = if (isEnabled) BorderStroke(width = 1.dp, color = ESTheme.colors.outlineVariant) else null,
    ) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            Icon(
                modifier = Modifier.size(24.dp),
                painter = icon,
                contentDescription = null,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESText(
                text = text,
                style = ESTheme.typography.subtitle,
            )
        }
    }
}

private val TILE_MIN_HEIGHT = 96.dp

object ESTileDefaults {

    enum class Style {
        STANDARD;

        val containerColor: Color
            @Composable
            get() = when (this) {
                STANDARD -> ESTheme.colors.surface
            }
    }
}

@Preview
@Composable
private fun PreviewESTile() {
    ESTheme {
        Row(modifier = Modifier.padding(ESTheme.spacing.m)) {
            ESTile(
                modifier = Modifier.weight(1f),
                text = "Create a game",
                icon = painterResource(Res.drawable.ic_add),
                onClick = {},
                style = ESTileDefaults.Style.STANDARD,
            )

            Spacer(modifier = Modifier.size(ESTheme.spacing.s))

            ESTile(
                modifier = Modifier.weight(1f),
                text = "My scenarios",
                icon = painterResource(Res.drawable.ic_add),
                onClick = {},
                style = ESTileDefaults.Style.STANDARD,
                isEnabled = false,
            )
        }
    }
}
