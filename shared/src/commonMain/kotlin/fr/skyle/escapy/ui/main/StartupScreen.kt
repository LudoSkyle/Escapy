package fr.skyle.escapy.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.platform.launch.launchLogoSize
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.logo_keyhole
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/** How long the keyhole waits alone before a progress shows under it. */
private val PROGRESS_DELAY = 1.seconds

/**
 * The wait for the session and the profile: the keyhole of the launch screen, at its place, so that
 * the launch goes on without a jump. Brief from the local caches of Firebase; longer the first time a
 * profile is created, when a progress shows under the keyhole after a second.
 */
@Composable
internal fun StartupScreen() {
    var isProgressShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(PROGRESS_DELAY)
        isProgressShown = true
    }

    ESScreenStructure(style = ESScreenStructureDefaults.Style.STANDARD) {
        // Centered on the whole window, as the launch screen is, out of the insets
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            // A decoration: the progress below says the app is working
            Image(
                modifier = Modifier.size(launchLogoSize),
                painter = painterResource(Res.drawable.logo_keyhole),
                contentDescription = null,
            )

            if (isProgressShown) {
                // Under the keyhole, whose drawable keeps a margin of a sixth of its size around it
                ESProgressIndicator(
                    modifier = Modifier.offset(y = launchLogoSize / 3),
                    style = ESProgressIndicatorDefaults.Style.PRIMARY,
                    size = ESProgressIndicatorDefaults.Size.SMALL,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewStartupScreen() {
    ESTheme {
        StartupScreen()
    }
}
