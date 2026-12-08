package fr.skyle.escapy.platform.screen

import androidx.compose.runtime.Composable

/**
 * Keeps the screen of the phone on while this is composed: a game is played with the phone on the
 * table, and a locked phone would no longer hear its hints nor its sounds. Lets it sleep again once
 * left.
 */
@Composable
expect fun KeepScreenOn()
