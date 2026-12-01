package fr.skyle.escapy.platform.screen

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

// The screens that keep the screen on, counted: two of them overlap during a transition
private var keepers = 0

/** The view of the app keeps the screen on while one screen at least asks for it. */
@Composable
actual fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        keepers += 1
        view.update()
        onDispose {
            keepers -= 1
            view.update()
        }
    }
}

private fun View.update() {
    keepScreenOn = keepers > 0
}
