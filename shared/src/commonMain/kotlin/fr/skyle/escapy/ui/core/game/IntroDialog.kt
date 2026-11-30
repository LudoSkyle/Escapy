package fr.skyle.escapy.ui.core.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.platform.window.fullScreenDialogProperties
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_start_game_intro
import fr.skyle.escapy.resources.logo_keyhole
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The intro of a game, over the whole screen: shown to every member as the game starts, and read
 * again from the game screen. The timer already runs behind it. The keyhole opens it, as the story
 * opens the game.
 */
@Composable
fun IntroDialog(title: String, intro: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = fullScreenDialogProperties(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ESTheme.colors.background)
                .safeDrawingPadding()
                .padding(ESTheme.spacing.l),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

                // A decoration: the title follows
                Image(
                    modifier = Modifier.size(INTRO_KEYHOLE_SIZE),
                    painter = painterResource(Res.drawable.logo_keyhole),
                    contentDescription = null,
                )

                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = title,
                    style = ESTheme.typography.headline,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(ESTheme.spacing.l))

                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = intro,
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_start_game_intro),
                onClick = onDismiss,
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.LARGE,
            )
        }
    }
}

// The keyhole of the welcome screen, smaller: the story is what is read here
private val INTRO_KEYHOLE_SIZE = 120.dp
