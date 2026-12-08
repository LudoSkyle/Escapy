package fr.skyle.escapy.ui.screen.chat.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.preset_message_01
import fr.skyle.escapy.resources.preset_message_02
import fr.skyle.escapy.resources.preset_message_03
import fr.skyle.escapy.resources.preset_message_04
import fr.skyle.escapy.resources.preset_message_05
import fr.skyle.escapy.resources.preset_message_06
import fr.skyle.escapy.resources.preset_message_07
import fr.skyle.escapy.resources.preset_message_08
import fr.skyle.escapy.resources.preset_message_09
import fr.skyle.escapy.resources.preset_message_10
import fr.skyle.escapy.resources.preset_messages_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The messages the app offers the game master, the same in every game, in the language of their app. */
val PRESET_MESSAGES: List<StringResource> = listOf(
    Res.string.preset_message_01,
    Res.string.preset_message_02,
    Res.string.preset_message_03,
    Res.string.preset_message_04,
    Res.string.preset_message_05,
    Res.string.preset_message_06,
    Res.string.preset_message_07,
    Res.string.preset_message_08,
    Res.string.preset_message_09,
    Res.string.preset_message_10,
)

/**
 * The ready-made messages of the game master, above their field: one tap sends one to the chat, as
 * they would write it ([onPresetClicked], with its text).
 */
@Composable
fun PresetMessages(
    onPresetClicked: (text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ESText(
            modifier = Modifier.padding(horizontal = ESTheme.spacing.m),
            text = stringResource(Res.string.preset_messages_title),
            style = ESTheme.typography.caption,
            color = ESTheme.colors.textSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = ESTheme.spacing.m, vertical = ESTheme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.xs),
        ) {
            PRESET_MESSAGES.forEach { preset ->
                val text = stringResource(preset)
                ESButton(
                    text = text,
                    onClick = { onPresetClicked(text) },
                    style = ESButtonDefaults.Style.SECONDARY,
                    size = ESButtonDefaults.Size.MEDIUM,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewPresetMessages() {
    ESTheme {
        PresetMessages(onPresetClicked = {})
    }
}
