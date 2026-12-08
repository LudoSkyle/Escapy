package fr.skyle.escapy.designsystem.core.codefield

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme

/**
 * A code of a few characters, one box each, typed on the keyboard in capitals (the code of a game).
 *
 * The value is the text typed, never rewritten: the boxes show it in capitals, without its spaces,
 * and the caller cleans it when sending. An invisible text field over the boxes takes the touch and
 * the keyboard; [label] is what a screen reader says of it. The keyboard action calls [onImeAction].
 */
@Composable
fun ESCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    length: Int,
    label: String,
    style: ESCodeFieldDefaults.Style,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    errorMessage: String? = null,
    onImeAction: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val characters = value.filterNot { character -> character.isWhitespace() }.uppercase()

    Column(modifier = modifier) {
        // Nothing of the typed text shows but in the boxes, its selection included
        CompositionLocalProvider(
            LocalTextSelectionColors provides TextSelectionColors(handleColor = Color.Transparent, backgroundColor = Color.Transparent),
        ) {
            BasicTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = label
                        if (errorMessage != null) {
                            error(errorMessage)
                        }
                    },
                value = value,
                onValueChange = onValueChange,
                enabled = isEnabled,
                singleLine = true,
                textStyle = TextStyle(color = Color.Transparent),
                cursorBrush = SolidColor(Color.Transparent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onAny = { onImeAction() }),
                interactionSource = interactionSource,
                decorationBox = { innerTextField ->
                    Box {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.xs),
                        ) {
                            repeat(length) { index ->
                                CodeBox(
                                    modifier = Modifier.weight(1f),
                                    character = characters.getOrNull(index),
                                    // Where the next character goes, once the field has the focus
                                    hasCaret = isFocused && index == characters.length,
                                    isError = errorMessage != null,
                                    style = style,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0f),
                        ) {
                            innerTextField()
                        }
                    }
                },
            )
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

            ESText(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = style.errorContainerColor, shape = ESTheme.shapes.small)
                    .padding(horizontal = style.errorPadding, vertical = style.errorPadding / 2),
                text = errorMessage,
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.error,
            )
        }
    }
}

@Composable
private fun CodeBox(
    character: Char?,
    hasCaret: Boolean,
    isError: Boolean,
    style: ESCodeFieldDefaults.Style,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = CODE_BOX_MIN_HEIGHT)
            .background(color = style.boxColor, shape = ESTheme.shapes.small)
            .then(
                when {
                    isError -> Modifier.border(width = 2.dp, color = ESTheme.colors.error, shape = ESTheme.shapes.small)
                    style.boxBorderColor != Color.Transparent ->
                        Modifier.border(width = 1.dp, color = style.boxBorderColor, shape = ESTheme.shapes.small)
                    else -> Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (character != null) {
            ESText(
                text = character.toString(),
                style = ESTheme.typography.title,
                color = style.characterColor,
                textAlign = TextAlign.Center,
            )
        } else if (hasCaret) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(24.dp)
                    .background(color = style.characterColor),
            )
        } else {
            // An empty box shows a dash, for the code to read as boxes to fill
            ESText(
                text = CODE_BOX_PLACEHOLDER,
                style = ESTheme.typography.title,
                color = style.characterColor.copy(alpha = PLACEHOLDER_ALPHA),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val CODE_BOX_MIN_HEIGHT = 52.dp
private const val CODE_BOX_PLACEHOLDER = "-"
private const val PLACEHOLDER_ALPHA = 0.35f

object ESCodeFieldDefaults {

    enum class Style {
        // On the background or a card
        STANDARD,
        // On a block drawn in the accent (an ESCard PRIMARY): light boxes, dark characters
        ON_PRIMARY,
        // Put forward on the background or a card (the code of a game, on the home): light boxes,
        // dark characters
        LIGHT;

        val boxColor: Color
            @Composable
            get() = when (this) {
                STANDARD -> ESTheme.colors.surfaceHigh
                ON_PRIMARY, LIGHT -> ESTheme.colors.primaryContainer
            }

        // The boundary of a box, where its color alone is too close to what surrounds it
        val boxBorderColor: Color
            @Composable
            get() = when (this) {
                STANDARD -> ESTheme.colors.outline
                // The light box alone is too close to the amber
                ON_PRIMARY, LIGHT -> ESTheme.colors.onPrimary
            }

        val characterColor: Color
            @Composable
            get() = when (this) {
                STANDARD -> ESTheme.colors.textPrimary
                ON_PRIMARY, LIGHT -> ESTheme.colors.onPrimary
            }

        // The error is drawn in its color on a dark strip: on the amber, it could not be read
        val errorContainerColor: Color
            @Composable
            get() = when (this) {
                STANDARD, LIGHT -> Color.Transparent
                ON_PRIMARY -> ESTheme.colors.onPrimary
            }

        val errorPadding: Dp
            @Composable
            get() = when (this) {
                STANDARD, LIGHT -> 0.dp
                ON_PRIMARY -> ESTheme.spacing.s
            }
    }
}

@Preview
@Composable
private fun PreviewESCodeField() {
    ESTheme {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            ESCodeField(
                value = "abc2",
                onValueChange = {},
                length = 6,
                label = "Code of the game",
                style = ESCodeFieldDefaults.Style.STANDARD,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            Box(
                modifier = Modifier
                    .background(color = ESTheme.colors.primary, shape = ESTheme.shapes.large)
                    .padding(ESTheme.spacing.m),
            ) {
                ESCodeField(
                    value = "abc234",
                    onValueChange = {},
                    length = 6,
                    label = "Code of the game",
                    style = ESCodeFieldDefaults.Style.ON_PRIMARY,
                    errorMessage = "No game has this code.",
                )
            }
        }
    }
}
