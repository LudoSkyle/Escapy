package fr.skyle.escapy.platform.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication

// The screens that keep the screen on, counted: two of them overlap during a transition
private var keepers = 0

/** The idle timer of iOS stops while one screen at least asks for it. */
@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        keepers += 1
        update()
        onDispose {
            keepers -= 1
            update()
        }
    }
}

private fun update() {
    UIApplication.sharedApplication.idleTimerDisabled = keepers > 0
}
