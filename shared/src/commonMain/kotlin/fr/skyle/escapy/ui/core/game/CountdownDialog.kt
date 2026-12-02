package fr.skyle.escapy.ui.core.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.platform.motion.isReduceMotionRequested
import fr.skyle.escapy.platform.window.fullScreenDialogProperties
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.play_countdown_title
import org.jetbrains.compose.resources.stringResource

/**
 * The count before a game, over the whole screen, at its launch: each second [second] (3 to 1)
 * strikes in, large, then the intro follows. Once per game: a moment of tension worth its three
 * seconds. Nothing to dismiss; with less motion asked, the numbers change in place.
 */
@Composable
fun CountdownDialog(second: Int) {
    Dialog(
        onDismissRequest = {},
        properties = fullScreenDialogProperties(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ESTheme.colors.background)
                .safeDrawingPadding(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ESText(
                text = stringResource(Res.string.play_countdown_title),
                style = ESTheme.typography.title,
                color = ESTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

            val isStill = isReduceMotionRequested()
            AnimatedContent(
                targetState = second,
                transitionSpec = {
                    if (isStill) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        // Struck in from large, the second before fades away
                        (scaleIn(initialScale = COUNTDOWN_START_SCALE, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) +
                            fadeIn(animationSpec = tween(COUNTDOWN_FADE_MS))) togetherWith fadeOut(animationSpec = tween(COUNTDOWN_FADE_MS))
                    }
                },
                label = "countdown",
            ) { shown ->
                ESText(
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Assertive }
                        // The largest text of the app, drawn larger: read from across the table
                        .graphicsLayer {
                            scaleX = COUNTDOWN_SCALE
                            scaleY = COUNTDOWN_SCALE
                        },
                    text = shown.toString(),
                    style = ESTheme.typography.display,
                    color = ESTheme.colors.primary,
                )
            }
        }
    }
}

private const val COUNTDOWN_SCALE = 3f
private const val COUNTDOWN_START_SCALE = 1.8f
private const val COUNTDOWN_FADE_MS = 200
