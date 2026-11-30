package fr.skyle.escapy.platform.window

import androidx.compose.ui.window.DialogProperties

/**
 * The properties of a dialog over the whole screen, under the system bars too: its content keeps
 * itself out of them (safeDrawingPadding). The common properties cannot say it, each platform has
 * its own flag; without it, a band of the scrim stays under the status bar.
 */
internal expect fun fullScreenDialogProperties(): DialogProperties
