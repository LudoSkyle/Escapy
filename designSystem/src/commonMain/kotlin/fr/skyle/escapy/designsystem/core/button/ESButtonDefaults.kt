package fr.skyle.escapy.designsystem.core.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.theme.ESTheme

object ESButtonDefaults {

    enum class Style {
        // The main action of a screen, once per screen
        PRIMARY,
        // Another action, outlined
        SECONDARY,
        // A light action, a text only (in a dialog, under a form)
        TEXT,
        // An action that deletes or loses something
        DESTRUCTIVE,
        // The same, a text only, out of the way of the frequent actions (the end of a game, at the
        // bottom of its screen)
        DESTRUCTIVE_TEXT,
        // The action of a block drawn in the accent (an ESCard PRIMARY): dark on the amber
        ON_PRIMARY;

        val containerColor: Color
            @Composable
            get() = when (this) {
                PRIMARY -> ESTheme.colors.primary
                SECONDARY, TEXT, DESTRUCTIVE_TEXT -> Color.Transparent
                DESTRUCTIVE -> ESTheme.colors.error
                ON_PRIMARY -> ESTheme.colors.onPrimary
            }

        val contentColor: Color
            @Composable
            get() = when (this) {
                PRIMARY -> ESTheme.colors.onPrimary
                SECONDARY -> ESTheme.colors.textPrimary
                TEXT -> ESTheme.colors.primary
                DESTRUCTIVE -> ESTheme.colors.onError
                DESTRUCTIVE_TEXT -> ESTheme.colors.error
                ON_PRIMARY -> ESTheme.colors.primary
            }

        val disabledContainerColor: Color
            @Composable
            get() = when (this) {
                PRIMARY, DESTRUCTIVE -> ESTheme.colors.disabledContainer
                SECONDARY, TEXT, DESTRUCTIVE_TEXT -> Color.Transparent
                // Still dark on the amber: a disabled container would vanish into it
                ON_PRIMARY -> ESTheme.colors.onPrimary
            }

        val border: BorderStroke?
            @Composable
            get() = when (this) {
                SECONDARY -> BorderStroke(width = 1.dp, color = ESTheme.colors.outline)
                PRIMARY, TEXT, DESTRUCTIVE, DESTRUCTIVE_TEXT, ON_PRIMARY -> null
            }
    }

    enum class Size {
        MEDIUM,
        LARGE;

        // A minimum: the button grows with a larger font
        val minHeight: Dp
            get() = when (this) {
                MEDIUM -> 52.dp
                LARGE -> 56.dp
            }

        val contentPadding: PaddingValues
            get() = when (this) {
                MEDIUM -> PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                LARGE -> PaddingValues(horizontal = 24.dp, vertical = 14.dp)
            }
    }
}
