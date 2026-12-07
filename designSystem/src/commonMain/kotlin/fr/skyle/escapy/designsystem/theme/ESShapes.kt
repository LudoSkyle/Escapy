package fr.skyle.escapy.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** The shapes of Escapy: generous radii, each used by the components listed. */
@Immutable
data class ESShapes(
    // A snackbar
    val small: Shape,
    // A field
    val medium: Shape,
    // A card, a dialog
    val large: Shape,
    // A sheet from the bottom of the screen: the radius of large, at the top only
    val largeTop: Shape,
    // A button, an icon button, a chip: a pill or a circle
    val full: Shape,
)

internal val escapyShapes = ESShapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    largeTop = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    full = CircleShape,
)

internal val LocalShapes = staticCompositionLocalOf {
    ESShapes(
        small = RectangleShape,
        medium = RectangleShape,
        large = RectangleShape,
        largeTop = RectangleShape,
        full = RectangleShape,
    )
}
