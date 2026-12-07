package fr.skyle.escapy.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The colors of Escapy, dark only and warm, around a single bright accent: the amber, on surfaces
 * of a warm near-black, with cream texts. Every pair a component
 * draws is checked against WCAG AA by ESColorsContrastTest: 4.5:1 for a text, 3:1 for the boundary
 * of a control.
 */
@Immutable
data class ESColors(
    // Surfaces, from the furthest to the nearest: the screen, a card on it, a control on a card,
    // a control pressed or selected
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    // The boundary of a control (a field), and a decorative line (a divider, the edge of a card)
    val outline: Color,
    val outlineVariant: Color,
    // Texts: primary everywhere, secondary for what explains, tertiary for a hint or a placeholder,
    // never on surfaceHighest
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    // The accent, and what is drawn on it
    val primary: Color,
    val onPrimary: Color,
    // A light block on the accent (a box of a code, on an amber card), drawn on in onPrimary
    val primaryContainer: Color,
    val error: Color,
    val onError: Color,
    val success: Color,
    // A control that cannot be used: exempt from the contrast ratios, still readable
    val disabledContainer: Color,
    val disabledContent: Color,
    // Behind a dialog or a sheet
    val scrim: Color,
)

internal val escapyColors = ESColors(
    background = Color(0xFF17130F),
    surface = Color(0xFF221C16),
    surfaceHigh = Color(0xFF2E261E),
    surfaceHighest = Color(0xFF3A3026),
    outline = Color(0xFF8C8072),
    outlineVariant = Color(0xFF43382C),
    textPrimary = Color(0xFFF6EEDF),
    textSecondary = Color(0xFFC9BCA6),
    textTertiary = Color(0xFFA99B86),
    primary = Color(0xFFF5B856),
    onPrimary = Color(0xFF1E1407),
    primaryContainer = Color(0xFFFFF4DF),
    error = Color(0xFFFF8576),
    onError = Color(0xFF1E1407),
    success = Color(0xFF5CCB8F),
    disabledContainer = Color(0xFF2E261E),
    disabledContent = Color(0xFF776B5C),
    scrim = Color(0x99000000),
)

internal val LocalColors = staticCompositionLocalOf {
    ESColors(
        background = Color.Unspecified,
        surface = Color.Unspecified,
        surfaceHigh = Color.Unspecified,
        surfaceHighest = Color.Unspecified,
        outline = Color.Unspecified,
        outlineVariant = Color.Unspecified,
        textPrimary = Color.Unspecified,
        textSecondary = Color.Unspecified,
        textTertiary = Color.Unspecified,
        primary = Color.Unspecified,
        onPrimary = Color.Unspecified,
        primaryContainer = Color.Unspecified,
        error = Color.Unspecified,
        onError = Color.Unspecified,
        success = Color.Unspecified,
        disabledContainer = Color.Unspecified,
        disabledContent = Color.Unspecified,
        scrim = Color.Unspecified,
    )
}
